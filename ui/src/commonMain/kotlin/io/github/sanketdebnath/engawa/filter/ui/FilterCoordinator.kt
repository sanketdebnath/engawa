package io.github.sanketdebnath.engawa.filter.ui

import io.github.sanketdebnath.engawa.core.parser.MangaRepository
import io.github.sanketdebnath.engawa.core.util.LocaleComparator
import io.github.sanketdebnath.engawa.core.util.ext.asFlow
import io.github.sanketdebnath.engawa.core.util.ext.sortedByOrdinal
import io.github.sanketdebnath.engawa.core.util.ext.sortedWithSafe
import io.github.sanketdebnath.engawa.filter.data.PersistableFilter
import io.github.sanketdebnath.engawa.filter.data.SavedFiltersRepository
import io.github.sanketdebnath.engawa.filter.ui.model.FilterProperty
import io.github.sanketdebnath.engawa.filter.ui.tags.TagTitleComparator
import io.github.sanketdebnath.engawa.search.domain.MangaSearchRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koitharu.kotatsu.parsers.model.ContentRating
import org.koitharu.kotatsu.parsers.model.ContentType
import org.koitharu.kotatsu.parsers.model.Demographic
import org.koitharu.kotatsu.parsers.model.MangaListFilter
import org.koitharu.kotatsu.parsers.model.MangaListFilterOptions
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.model.MangaState
import org.koitharu.kotatsu.parsers.model.MangaTag
import org.koitharu.kotatsu.parsers.model.ParserMangaSource
import org.koitharu.kotatsu.parsers.model.SortOrder
import org.koitharu.kotatsu.parsers.model.YEAR_MIN
import org.koitharu.kotatsu.parsers.util.ifZero
import org.koitharu.kotatsu.parsers.util.nullIfEmpty
import org.koitharu.kotatsu.parsers.util.suspendlazy.suspendLazy
import java.util.Calendar
import java.util.Locale

private const val TAGS_LIMIT = 12
private val MAX_YEAR = Calendar.getInstance()[Calendar.YEAR] + 1

/**
 * The order and the filter of one source, and what can be chosen for them.
 *
 * @param coroutineScope lives as long as the list of the source, off the main thread
 */
class FilterCoordinator(
	private val repository: MangaRepository,
	private val searchRepository: MangaSearchRepository,
	private val savedFiltersRepository: SavedFiltersRepository,
	private val coroutineScope: CoroutineScope,
) {

	private val sourceLocale = (repository.source as? ParserMangaSource)?.locale

	private val currentListFilter = MutableStateFlow(MangaListFilter.EMPTY)
	private val currentSortOrder = MutableStateFlow(repository.defaultSortOrder)

	private val availableSortOrders = repository.sortOrders
	private val filterOptions = suspendLazy { repository.getFilterOptions() }

	val capabilities = repository.filterCapabilities

	val mangaSource: MangaSource
		get() = repository.source

	val isFilterApplied: Boolean
		get() = currentListFilter.value.isNotEmpty()

	val query: StateFlow<String?> = currentListFilter.map { it.query }
		.stateIn(coroutineScope, SharingStarted.Eagerly, null)

	val sortOrder: StateFlow<FilterProperty<SortOrder>> = currentSortOrder.map { selected ->
		FilterProperty(
			availableItems = availableSortOrders.sortedByOrdinal(),
			selectedItem = selected,
		)
	}.stateIn(coroutineScope, SharingStarted.Lazily, FilterProperty.LOADING)

	val tags: StateFlow<FilterProperty<MangaTag>> = propertyOf(
		available = getTags { searchRepository.getTopTags(repository.source, TAGS_LIMIT) },
		selected = { it.tags },
		select = { tags, selected -> tags.addFirstDistinct(selected) },
	)

	val tagsExcluded: StateFlow<FilterProperty<MangaTag>> = ifSupported(capabilities.isTagsExclusionSupported) {
		propertyOf(
			available = getTags { searchRepository.getRareTags(repository.source, TAGS_LIMIT) },
			selected = { it.tagsExclude },
			select = { tags, selected -> tags.addFirstDistinct(selected) },
		)
	}

	val authors: StateFlow<FilterProperty<String>> = ifSupported(capabilities.isAuthorSearchSupported) {
		combine(
			flow { emit(searchRepository.getAuthors(repository.source, TAGS_LIMIT)) },
			currentListFilter.distinctUntilChangedBy { it.author },
		) { available, selected ->
			FilterProperty(
				availableItems = available,
				selectedItems = setOfNotNull(selected.author),
			)
		}.stateIn(coroutineScope, SharingStarted.Lazily, FilterProperty.LOADING)
	}

	val states: StateFlow<FilterProperty<MangaState>> =
		optionsOf({ it.states }) { it.availableStates.sortedByOrdinal() }

	val contentRating: StateFlow<FilterProperty<ContentRating>> =
		optionsOf({ it.contentRating }) { it.availableContentRating.sortedByOrdinal() }

	val contentTypes: StateFlow<FilterProperty<ContentType>> =
		optionsOf({ it.types }) { it.availableContentTypes.sortedByOrdinal() }

	val demographics: StateFlow<FilterProperty<Demographic>> =
		optionsOf({ it.demographics }) { it.availableDemographics.sortedByOrdinal() }

	val locale: StateFlow<FilterProperty<Locale?>> = optionsOf({ setOfNotNull(it.locale) }, ::languagesOf)

	val originalLocale: StateFlow<FilterProperty<Locale?>> = ifSupported(capabilities.isOriginalLocaleSupported) {
		optionsOf({ setOfNotNull(it.originalLocale) }, ::languagesOf)
	}

	val year: StateFlow<FilterProperty<Int>> = ifSupported(capabilities.isYearSupported) {
		currentListFilter.distinctUntilChangedBy { it.year }.map { selected ->
			FilterProperty(
				availableItems = listOf(YEAR_MIN, MAX_YEAR),
				selectedItems = setOf(selected.year),
			)
		}.stateIn(coroutineScope, SharingStarted.Lazily, FilterProperty.LOADING)
	}

	val yearRange: StateFlow<FilterProperty<Int>> = ifSupported(capabilities.isYearRangeSupported) {
		currentListFilter.distinctUntilChanged { old, new ->
			old.yearTo == new.yearTo && old.yearFrom == new.yearFrom
		}.map { selected ->
			FilterProperty(
				availableItems = listOf(YEAR_MIN, MAX_YEAR),
				selectedItems = setOf(selected.yearFrom.ifZero { YEAR_MIN }, selected.yearTo.ifZero { MAX_YEAR }),
			)
		}.stateIn(coroutineScope, SharingStarted.Lazily, FilterProperty.LOADING)
	}

	val savedFilters: StateFlow<FilterProperty<PersistableFilter>> = combine(
		savedFiltersRepository.observeAll(repository.source),
		currentListFilter,
	) { available, applied ->
		FilterProperty(
			availableItems = available,
			selectedItems = setOfNotNull(available.find { it.filter == applied }),
		)
	}.stateIn(coroutineScope, SharingStarted.Lazily, FilterProperty.EMPTY)

	fun reset() {
		currentListFilter.value = MangaListFilter.EMPTY
	}

	fun snapshot() = Snapshot(
		sortOrder = currentSortOrder.value,
		listFilter = currentListFilter.value,
	)

	fun observe(): Flow<Snapshot> = combine(currentSortOrder, currentListFilter, ::Snapshot)

	fun setSortOrder(newSortOrder: SortOrder) {
		currentSortOrder.value = newSortOrder
		repository.defaultSortOrder = newSortOrder
	}

	fun set(value: MangaListFilter) {
		currentListFilter.value = value
	}

	fun setAdjusted(value: MangaListFilter) {
		var newFilter = value
		if (!newFilter.author.isNullOrEmpty() && !capabilities.isAuthorSearchSupported) {
			newFilter = newFilter.copy(
				query = newFilter.author,
				author = null,
			)
		}
		if (!newFilter.query.isNullOrEmpty() && !newFilter.hasNonSearchOptions() && !capabilities.isSearchWithFiltersSupported) {
			newFilter = MangaListFilter(query = newFilter.query)
		}
		set(newFilter)
	}

	fun saveCurrentFilter(name: String) = coroutineScope.launch {
		savedFiltersRepository.save(repository.source, name, currentListFilter.value)
	}

	fun renameSavedFilter(id: Int, newName: String) = coroutineScope.launch {
		savedFiltersRepository.rename(repository.source, id, newName)
	}

	fun deleteSavedFilter(id: Int) = coroutineScope.launch {
		savedFiltersRepository.delete(repository.source, id)
	}

	fun setQuery(value: String?) {
		val newQuery = value?.trim()?.nullIfEmpty()
		currentListFilter.update { oldValue ->
			if (capabilities.isSearchWithFiltersSupported || newQuery == null) {
				oldValue.copy(query = newQuery)
			} else {
				MangaListFilter(query = newQuery)
			}
		}
	}

	fun setLocale(value: Locale?) = change { it.copy(locale = value) }

	fun setAuthor(value: String?) = change { it.copy(author = value) }

	fun setOriginalLocale(value: Locale?) = change { it.copy(originalLocale = value) }

	fun setYear(value: Int) = change { it.copy(year = value) }

	fun setYearRange(valueFrom: Int, valueTo: Int) = change { it.copy(yearFrom = valueFrom, yearTo = valueTo) }

	fun toggleState(value: MangaState, isSelected: Boolean) =
		change { it.copy(states = it.states.with(value, isSelected)) }

	fun toggleContentRating(value: ContentRating, isSelected: Boolean) =
		change { it.copy(contentRating = it.contentRating.with(value, isSelected)) }

	fun toggleDemographic(value: Demographic, isSelected: Boolean) =
		change { it.copy(demographics = it.demographics.with(value, isSelected)) }

	fun toggleContentType(value: ContentType, isSelected: Boolean) =
		change { it.copy(types = it.types.with(value, isSelected)) }

	fun toggleTag(value: MangaTag, isSelected: Boolean) = change {
		val newTags = it.tags.withTag(value, isSelected)
		it.copy(tags = newTags, tagsExclude = it.tagsExclude - newTags)
	}

	fun toggleTagExclude(value: MangaTag, isSelected: Boolean) = change {
		val newTagsExclude = it.tagsExclude.withTag(value, isSelected)
		it.copy(tags = it.tags - newTagsExclude, tagsExclude = newTagsExclude)
	}

	fun getAllTags(): Flow<Result<List<MangaTag>>> = filterOptions.asFlow().map {
		it.map { x -> x.availableTags.sortedWithSafe(TagTitleComparator(sourceLocale)) }
	}

	/** Drops the search text where the source cannot combine it with the other options. */
	private inline fun change(block: (MangaListFilter) -> MangaListFilter) = currentListFilter.update { oldValue ->
		block(oldValue).copy(query = oldValue.takeQueryIfSupported())
	}

	private fun MangaListFilter.takeQueryIfSupported() = when {
		capabilities.isSearchWithFiltersSupported -> query
		query.isNullOrEmpty() -> query
		hasNonSearchOptions() -> null
		else -> query
	}

	private fun <T> Set<T>.with(value: T, isSelected: Boolean): Set<T> = if (isSelected) this + value else this - value

	private fun Set<MangaTag>.withTag(value: MangaTag, isSelected: Boolean): Set<MangaTag> = when {
		capabilities.isMultipleTagsSupported -> with(value, isSelected)
		isSelected -> setOf(value)
		else -> emptySet()
	}

	private fun languagesOf(options: MangaListFilterOptions): List<Locale?> {
		val locales: List<Locale?> = options.availableLocales.sortedWithSafe(LocaleComparator())
		return locales.addFirstDistinct(listOf(null))
	}

	private fun <T> optionsOf(
		selected: (MangaListFilter) -> Set<T>,
		available: (MangaListFilterOptions) -> List<T>,
	): StateFlow<FilterProperty<T>> = propertyOf(
		available = filterOptions.asFlow().map { options -> options.map(available) },
		selected = selected,
		select = { items, _ -> items },
	)

	private fun <T> propertyOf(
		available: Flow<Result<List<T>>>,
		selected: (MangaListFilter) -> Set<T>,
		select: (List<T>, Set<T>) -> List<T>,
	): StateFlow<FilterProperty<T>> = combine(
		available,
		currentListFilter.map(selected).distinctUntilChanged(),
	) { items, selectedItems ->
		items.fold(
			onSuccess = {
				FilterProperty(availableItems = select(it, selectedItems), selectedItems = selectedItems)
			},
			onFailure = { FilterProperty.error(it) },
		)
	}.stateIn(coroutineScope, SharingStarted.Lazily, FilterProperty.LOADING)

	private fun <T> ifSupported(
		isSupported: Boolean,
		create: () -> StateFlow<FilterProperty<T>>,
	): StateFlow<FilterProperty<T>> = if (isSupported) create() else MutableStateFlow(FilterProperty.EMPTY)

	/** What the database knows, filled up with random genres of the source. */
	private fun getTags(findKnown: suspend () -> List<MangaTag>): Flow<Result<List<MangaTag>>> = combine(
		flow { emit(findKnown()) },
		filterOptions.asFlow(),
	) { known, options ->
		val result = ArrayList<MangaTag>(TAGS_LIMIT)
		result.addAll(known.take(TAGS_LIMIT))
		if (result.size < TAGS_LIMIT) {
			val all = options.getOrNull()?.availableTags.orEmpty()
			result.addAll(all.shuffled().take(TAGS_LIMIT - result.size))
		}
		if (result.isNotEmpty()) {
			Result.success(result)
		} else {
			options.map { result }
		}
	}.catch {
		emit(Result.failure(it))
	}

	private fun <T> List<T>.addFirstDistinct(other: Collection<T>): List<T> {
		val result = ArrayDeque<T>(this.size + other.size)
		result.addAll(this)
		for (item in other) {
			if (item !in result) {
				result.addFirst(item)
			}
		}
		return result
	}

	data class Snapshot(
		val sortOrder: SortOrder,
		val listFilter: MangaListFilter,
	)

	interface Owner {

		val filterCoordinator: FilterCoordinator
	}
}
