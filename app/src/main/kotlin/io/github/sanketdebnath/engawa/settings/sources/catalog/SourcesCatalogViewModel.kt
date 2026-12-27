package io.github.sanketdebnath.engawa.settings.sources.catalog

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.plus
import io.github.sanketdebnath.engawa.core.model.isNsfw
import io.github.sanketdebnath.engawa.core.parser.builtInParsers
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.observeAsFlow
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.core.ui.util.ReversibleAction
import io.github.sanketdebnath.engawa.core.util.LocaleComparator
import io.github.sanketdebnath.engawa.core.util.ext.MutableEventFlow
import io.github.sanketdebnath.engawa.core.util.ext.call
import io.github.sanketdebnath.engawa.core.util.ext.mapSortedByCount
import io.github.sanketdebnath.engawa.core.util.ext.toLocale
import io.github.sanketdebnath.engawa.explore.data.MangaSourcesRepository
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.source_disabled
import io.github.sanketdebnath.engawa.ui.resources.source_enabled
import org.koitharu.kotatsu.parsers.model.ContentType
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.model.ParserMangaSource
import org.koitharu.kotatsu.parsers.util.mapToSet
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class SourcesCatalogViewModel @Inject constructor(
	private val repository: MangaSourcesRepository,
	private val settings: AppSettings,
) : BaseViewModel() {

	val onActionDone = MutableEventFlow<ReversibleAction>()

	private val searchQuery = MutableStateFlow("")
	private val locales = repository.allMangaSources.mapToSet { it.locale }
	val appliedFilter = MutableStateFlow(
		SourcesCatalogFilter(
			types = emptySet(),
			// Locale.language still gives the old codes for Hebrew and Indonesian on some versions
			locale = Locale.getDefault().toLanguageTag().substringBefore('-').takeIf { it in locales },
			isNewOnly = false,
			isBrokenShown = false,
		),
	)

	private val isNsfwDisabled = settings.observeAsFlow(AppSettings.KEY_DISABLE_NSFW) { isNsfwContentDisabled }

	val hasNewSources = repository.observeHasNewSources()
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.Lazily, false)

	val contentTypes: StateFlow<List<ContentType>> = isNsfwDisabled.map { skipNsfw ->
		repository.allMangaSources.mapSortedByCount { it.contentType }
			.filterNot { skipNsfw && it == ContentType.HENTAI }
	}.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.Lazily, emptyList())

	val languages: StateFlow<List<CatalogLanguage>> = isNsfwDisabled.map { buildLanguages(it) }.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.Lazily, emptyList())

	/** Null while loading. */
	val content: StateFlow<CatalogState?> = combine(
		searchQuery,
		appliedFilter,
		repository.observeAll(),
		isNsfwDisabled,
	) { query, filter, sources, skipNsfw ->
		val added = sources.mapNotNullTo(HashSet<String>()) { (source, isEnabled) -> source.name.takeIf { isEnabled } }
		buildState(query, filter, added, skipNsfw)
	}.withErrorHandling()
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.Eagerly, null)

	init {
		repository.clearNewSourcesBadge()
	}

	fun performSearch(query: String) {
		searchQuery.value = query.trim()
	}

	fun setLocale(value: String?) = appliedFilter.update { it.copy(locale = value) }

	fun setNewOnly(value: Boolean) = appliedFilter.update { it.copy(isNewOnly = value) }

	fun setBrokenShown(value: Boolean) = appliedFilter.update { it.copy(isBrokenShown = value) }

	fun toggleContentType(value: ContentType) = appliedFilter.update {
		it.copy(types = if (value in it.types) it.types - value else it.types + value)
	}

	fun setAdded(source: MangaSource, isAdded: Boolean) {
		launchJob(Dispatchers.Default) {
			val rollback = repository.setSourcesEnabled(setOf(source), isAdded)
			val message = if (isAdded) Res.string.source_enabled else Res.string.source_disabled
			onActionDone.call(ReversibleAction(message, rollback))
		}
	}

	private suspend fun buildState(
		query: String,
		filter: SourcesCatalogFilter,
		added: Set<String>,
		skipNsfw: Boolean,
	): CatalogState {
		val isAllEnabled = settings.isAllSourcesEnabled
		val working = repository.queryParserSources(
			isDisabledOnly = false,
			isNewOnly = filter.isNewOnly,
			excludeBroken = true,
			types = filter.types,
			query = query,
			locale = null,
			sortOrder = null,
		).map { CatalogSource(it, isAdded = isAllEnabled || it.name in added) }
			.toSites(filter.locale)
		val broken = if (filter.isNewOnly) {
			emptyList()
		} else {
			findBroken(query, filter.types, skipNsfw).toSites(filter.locale)
		}
		val byKind = working.groupBy { site ->
			when {
				site.hasManyLanguages -> CatalogSectionKind.MANY_LANGUAGES
				site.versions.size > 1 -> CatalogSectionKind.SEVERAL_VERSIONS
				else -> CatalogSectionKind.SINGLE
			}
		} + (CatalogSectionKind.BROKEN to broken.takeIf { filter.isBrokenShown }.orEmpty())
		return CatalogState(
			sections = CatalogSectionKind.entries.mapNotNull { kind ->
				byKind[kind]?.takeIf { it.isNotEmpty() }?.let { CatalogSection(kind, it) }
			},
			workingCount = working.size,
			brokenCount = broken.size,
			canChange = !isAllEnabled,
		)
	}

	/** The repository leaves these out, so they can be looked at but not added. */
	private fun findBroken(query: String, types: Set<ContentType>, skipNsfw: Boolean): List<CatalogSource> =
		builtInParsers.sources.filter {
			it.isBroken &&
				it.contentType != ContentType.NOVEL &&
				it.contentType != ContentType.BOOK &&
				!(skipNsfw && it.isNsfw()) &&
				(types.isEmpty() || it.contentType in types) &&
				(it.title.contains(query, ignoreCase = true) || it.name.contains(query, ignoreCase = true))
		}.map { CatalogSource(it, isAdded = false) }

	/** Only languages with something to add are offered. */
	private fun buildLanguages(skipNsfw: Boolean): List<CatalogLanguage> {
		val working = siteIdsByLocale(repository.allMangaSources, skipNsfw)
		val all = siteIdsByLocale(
			builtInParsers.sources.filter { it.contentType != ContentType.NOVEL && it.contentType != ContentType.BOOK },
			skipNsfw,
		)
		val byLocale = working.map { (locale, ids) ->
			CatalogLanguage(locale, total = all[locale]?.size ?: ids.size, working = ids.size)
		}.sortedWith(compareBy(LocaleComparator()) { it.locale.orEmpty().toLocale() })
		val everything = CatalogLanguage(
			locale = null,
			total = all.values.flatten().toSet().size,
			working = working.values.flatten().toSet().size,
		)
		return listOf(everything) + byLocale
	}

	private fun siteIdsByLocale(sources: Collection<ParserMangaSource>, skipNsfw: Boolean): Map<String, Set<SiteId>> =
		sources.filterNot { skipNsfw && it.isNsfw() }
			.groupBy({ it.locale }, { siteOf(it.name, it.title, it.locale) })
			.mapValues { it.value.toSet() }
}
