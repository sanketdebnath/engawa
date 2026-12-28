package io.github.sanketdebnath.engawa.alternatives.ui

import androidx.lifecycle.SavedStateHandle
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sanketdebnath.engawa.alternatives.domain.AlternativesUseCase
import io.github.sanketdebnath.engawa.alternatives.domain.MigrateUseCase
import io.github.sanketdebnath.engawa.core.model.parcelable.ParcelableManga
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.parser.MangaRepository
import io.github.sanketdebnath.engawa.core.util.ext.require
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import io.github.sanketdebnath.engawa.list.domain.MangaListMapper
import javax.inject.Inject

@HiltViewModel
class AlternativesHiltViewModel @Inject constructor(
	savedStateHandle: SavedStateHandle,
	mangaRepositoryFactory: MangaRepository.Factory,
	alternativesUseCase: AlternativesUseCase,
	migrateUseCase: MigrateUseCase,
	mangaListMapper: MangaListMapper,
	historyRepository: HistoryRepository,
) : AlternativesViewModel(
	manga = savedStateHandle.require<ParcelableManga>(AppRouter.KEY_MANGA).manga,
	fetchDetails = { mangaRepositoryFactory.create(it.source).getDetails(it) },
	alternativesUseCase = alternativesUseCase,
	migrateUseCase = migrateUseCase,
	mangaListMapper = mangaListMapper,
	historyRepository = historyRepository,
)
