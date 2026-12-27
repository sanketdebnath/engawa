package io.github.sanketdebnath.engawa.explore.ui

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.plus
import okhttp3.Headers
import io.github.sanketdebnath.engawa.core.exceptions.CloudFlareProtectedException
import io.github.sanketdebnath.engawa.core.exceptions.resolve.CaptchaHandler
import io.github.sanketdebnath.engawa.core.os.AppShortcutManager
import io.github.sanketdebnath.engawa.core.parser.MangaRepository
import io.github.sanketdebnath.engawa.core.parser.ParserMangaRepository
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.observeAsFlow
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.core.ui.util.ReversibleAction
import io.github.sanketdebnath.engawa.core.util.ext.MutableEventFlow
import io.github.sanketdebnath.engawa.core.util.ext.call
import io.github.sanketdebnath.engawa.explore.data.MangaSourcesRepository
import io.github.sanketdebnath.engawa.explore.data.SourceCard
import io.github.sanketdebnath.engawa.explore.domain.ExploreRepository
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import io.github.sanketdebnath.engawa.suggestions.domain.SuggestionRepository
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.source_disabled
import io.github.sanketdebnath.engawa.ui.resources.source_pinned
import io.github.sanketdebnath.engawa.ui.resources.source_unpinned
import io.github.sanketdebnath.engawa.ui.resources.sources_disabled
import io.github.sanketdebnath.engawa.ui.resources.sources_pinned
import io.github.sanketdebnath.engawa.ui.resources.sources_unpinned
import javax.inject.Inject

sealed interface SourceDeckItem {

	val key: String

	data class Source(val card: SourceCard) : SourceDeckItem {
		override val key: String
			get() = card.source.name
	}

	/** The last card, which leads to the catalogue. */
	data class Add(val availableCount: Int, val hasNewSources: Boolean) : SourceDeckItem {
		override val key: String
			get() = "add"
	}
}

@HiltViewModel
class SourceDeckViewModel @Inject constructor(
	private val sourcesRepository: MangaSourcesRepository,
	private val exploreRepository: ExploreRepository,
	private val mangaRepositoryFactory: MangaRepository.Factory,
	private val shortcutManager: AppShortcutManager,
	private val settings: AppSettings,
	private val suggestionRepository: SuggestionRepository,
	private val captchaHandler: CaptchaHandler,
) : BaseViewModel() {

	val onOpenManga = MutableEventFlow<Manga>()
	val onActionDone = MutableEventFlow<ReversibleAction>()
	private var randomJob: Job? = null

	/** Null while loading. */
	val items: StateFlow<List<SourceDeckItem>?> = combine(
		sourcesRepository.observeCards(),
		sourcesRepository.observeAvailableSourcesCount(),
		sourcesRepository.observeHasNewSourcesForBadge(),
		settings.observeAsFlow(AppSettings.KEY_SOURCES_ENABLED_ALL) { isAllSourcesEnabled },
	) { cards, availableCount, hasNewSources, isAllEnabled ->
		// With every source turned on there is nothing to add, so nothing to point at
		cards.map { SourceDeckItem.Source(it) } +
			SourceDeckItem.Add(availableCount, hasNewSources && !isAllEnabled)
	}.withErrorHandling()
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.WhileSubscribed(5000), null)

	/** Null when there is neither a tip nor a suggestion to show. */
	val promo: StateFlow<ExplorePromo?> = combine(
		settings.observeAsFlow(AppSettings.KEY_SUGGESTIONS) { isSuggestionsEnabled }.mapLatest { isEnabled ->
			val suggestions = if (isEnabled) {
				runCatchingCancellable {
					suggestionRepository.getRandomList(SUGGESTIONS_COUNT)
				}.getOrDefault(emptyList())
			} else {
				emptyList()
			}
			isEnabled to suggestions
		},
		settings.observeAsFlow(AppSettings.KEY_TIPS_CLOSED) { isTipEnabled(TIP_SUGGESTIONS) },
	) { (isEnabled, suggestions), isTipOpen ->
		explorePromo(isEnabled, isTipOpen, suggestions)
	}.withErrorHandling()
		// Stays subscribed, or coming back would shuffle the suggestions
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.Lazily, null)

	fun respondSuggestionTip(isAccepted: Boolean) {
		settings.isSuggestionsEnabled = isAccepted
		settings.closeTip(TIP_SUGGESTIONS)
	}

	fun setPinned(sources: Collection<MangaSource>, isPinned: Boolean) {
		launchJob(Dispatchers.Default) {
			sourcesRepository.setIsPinned(sources, isPinned)
			val message = if (sources.size == 1) {
				if (isPinned) Res.string.source_pinned else Res.string.source_unpinned
			} else {
				if (isPinned) Res.string.sources_pinned else Res.string.sources_unpinned
			}
			onActionDone.call(ReversibleAction(message, null))
		}
	}

	fun disable(sources: Collection<MangaSource>) {
		launchJob(Dispatchers.Default) {
			val rollback = sourcesRepository.setSourcesEnabled(sources, isEnabled = false)
			val message = if (sources.size == 1) Res.string.source_disabled else Res.string.sources_disabled
			onActionDone.call(ReversibleAction(message, rollback))
		}
	}

	fun requestShortcut(source: MangaSource) {
		launchLoadingJob(Dispatchers.Default) {
			shortcutManager.requestPinShortcut(source)
		}
	}

	/** @param source null looks in all sources */
	fun openRandom(source: MangaSource?) {
		if (randomJob?.isActive == true) {
			return
		}
		randomJob = launchLoadingJob(Dispatchers.Default) {
			val manga = if (source == null) {
				exploreRepository.findRandomManga(tagsLimit = 8)
			} else {
				exploreRepository.findRandomManga(source, tagsLimit = 16)
			}
			onOpenManga.call(manga)
		}
	}

	fun websiteOf(source: MangaSource): String? =
		(mangaRepositoryFactory.create(source) as? ParserMangaRepository)?.let { "https://${it.domain}" }

	/** The address to check is forgotten when the app closes, and then the front page has to do. */
	suspend fun checkOf(source: MangaSource): CloudFlareProtectedException? = captchaHandler.findPending(source)
		?: websiteOf(source)?.let { CloudFlareProtectedException(it, source, Headers.headersOf()) }

	suspend fun libraryMangaOf(source: MangaSource): List<Long> = sourcesRepository.getLibraryMangaIds(source)

	private companion object {

		// Kotatsu's name for it, so a tip closed there stays closed after a restore
		const val TIP_SUGGESTIONS = "suggestions"
		const val SUGGESTIONS_COUNT = 8
	}
}
