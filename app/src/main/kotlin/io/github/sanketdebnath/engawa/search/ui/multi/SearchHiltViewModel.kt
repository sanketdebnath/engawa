package io.github.sanketdebnath.engawa.search.ui.multi

import androidx.lifecycle.SavedStateHandle
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.explore.data.MangaSourcesRepository
import io.github.sanketdebnath.engawa.favourites.domain.FavouritesRepository
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import io.github.sanketdebnath.engawa.list.domain.MangaListMapper
import io.github.sanketdebnath.engawa.search.domain.SearchKind
import io.github.sanketdebnath.engawa.search.domain.SearchV2Helper
import javax.inject.Inject

@HiltViewModel
class SearchHiltViewModel @Inject constructor(
	savedStateHandle: SavedStateHandle,
	mangaListMapper: MangaListMapper,
	searchHelper: SearchV2Helper,
	sourcesRepository: MangaSourcesRepository,
	historyRepository: HistoryRepository,
	favouritesRepository: FavouritesRepository,
	mangaDataRepository: MangaDataRepository,
) : SearchViewModel(
	query = savedStateHandle.get<String>(AppRouter.KEY_QUERY).orEmpty(),
	kind = savedStateHandle.get<SearchKind>(AppRouter.KEY_KIND) ?: SearchKind.SIMPLE,
	mangaListMapper = mangaListMapper,
	searchHelper = searchHelper,
	sourcesRepository = sourcesRepository,
	historyRepository = historyRepository,
	favouritesRepository = favouritesRepository,
	mangaDataRepository = mangaDataRepository,
)
