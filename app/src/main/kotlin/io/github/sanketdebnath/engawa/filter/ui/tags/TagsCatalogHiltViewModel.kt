package io.github.sanketdebnath.engawa.filter.ui.tags

import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.filter.ui.FilterCoordinator
import io.github.sanketdebnath.engawa.history.data.HistoryRepository

@HiltViewModel(assistedFactory = TagsCatalogHiltViewModel.Factory::class)
class TagsCatalogHiltViewModel @AssistedInject constructor(
	@Assisted filter: FilterCoordinator,
	mangaDataRepository: MangaDataRepository,
	historyRepository: HistoryRepository,
) : TagsCatalogViewModel(filter, mangaDataRepository, historyRepository) {

	@AssistedFactory
	interface Factory {

		fun create(filter: FilterCoordinator): TagsCatalogHiltViewModel
	}
}
