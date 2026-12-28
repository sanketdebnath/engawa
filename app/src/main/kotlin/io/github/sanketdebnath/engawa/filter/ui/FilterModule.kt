package io.github.sanketdebnath.engawa.filter.ui

import androidx.lifecycle.SavedStateHandle
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.ViewModelLifecycle
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped
import io.github.sanketdebnath.engawa.core.model.MangaSource
import io.github.sanketdebnath.engawa.core.parser.MangaRepository
import io.github.sanketdebnath.engawa.core.util.ext.lifecycleScope
import io.github.sanketdebnath.engawa.filter.data.SavedFiltersRepository
import io.github.sanketdebnath.engawa.remotelist.ui.RemoteListFragment
import io.github.sanketdebnath.engawa.search.domain.MangaSearchRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.plus

@Module
@InstallIn(ViewModelComponent::class)
object FilterModule {

	@Provides
	@ViewModelScoped
	fun provideFilterCoordinator(
		savedStateHandle: SavedStateHandle,
		mangaRepositoryFactory: MangaRepository.Factory,
		searchRepository: MangaSearchRepository,
		savedFiltersRepository: SavedFiltersRepository,
		lifecycle: ViewModelLifecycle,
	) = FilterCoordinator(
		repository = mangaRepositoryFactory.create(MangaSource(savedStateHandle[RemoteListFragment.ARG_SOURCE])),
		searchRepository = searchRepository,
		savedFiltersRepository = savedFiltersRepository,
		coroutineScope = lifecycle.lifecycleScope + Dispatchers.Default,
	)
}
