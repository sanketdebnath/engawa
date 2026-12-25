package io.github.sanketdebnath.engawa.filter.ui.tags

import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.plus
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.favourites.domain.model.Cover
import io.github.sanketdebnath.engawa.filter.ui.FilterCoordinator
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import org.koitharu.kotatsu.parsers.model.MangaTag
import org.koitharu.kotatsu.parsers.model.ParserMangaSource

/** @param error set when the source did not answer. The genres are then those that are already known. */
data class TagsCatalog(
	val tags: List<MangaTag>,
	val isLoading: Boolean = false,
	val error: Throwable? = null,
)

@HiltViewModel(assistedFactory = TagsCatalogViewModel.Factory::class)
class TagsCatalogViewModel @AssistedInject constructor(
	@Assisted val filter: FilterCoordinator,
	private val mangaDataRepository: MangaDataRepository,
	historyRepository: HistoryRepository,
) : BaseViewModel() {

	val searchQuery = MutableStateFlow("")

	/** By genre name in lower case. */
	val covers: StateFlow<Map<String, List<Cover>>> = flow { emit(historyRepository.getGenreCovers()) }
		.withErrorHandling()
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.Lazily, emptyMap())

	private val allTags = combine(
		filter.getAllTags(),
		flow<Collection<MangaTag>> {
			emit(emptyList())
			emit(mangaDataRepository.findTags(filter.mangaSource))
		},
	) { available, cached ->
		TagsCatalog(
			tags = mergeTags(
				available = available.getOrNull().orEmpty(),
				cached = cached,
				comparator = TagTitleComparator((filter.mangaSource as? ParserMangaSource)?.locale),
			),
			error = available.exceptionOrNull(),
		)
	}

	val content: StateFlow<TagsCatalog> = combine(allTags, searchQuery) { catalog, query ->
		catalog.copy(tags = catalog.tags.filter { it.title.contains(query.trim(), ignoreCase = true) })
	}.stateIn(
		viewModelScope + Dispatchers.Default,
		SharingStarted.Eagerly,
		TagsCatalog(emptyList(), isLoading = true),
	)

	@AssistedFactory
	interface Factory {

		fun create(filter: FilterCoordinator): TagsCatalogViewModel
	}
}

/** Sources and the database can both know a genre. The one from the source wins, because it is what filters. */
internal fun mergeTags(
	available: Collection<MangaTag>,
	cached: Collection<MangaTag>,
	comparator: Comparator<MangaTag>,
): List<MangaTag> = (available + cached).distinctBy { it.title }.sortedWith(comparator)
