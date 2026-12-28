package io.github.sanketdebnath.engawa.local.ui

import androidx.lifecycle.SavedStateHandle
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sanketdebnath.engawa.core.model.LocalMangaSource
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.parser.MangaRepository
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.util.ext.toFileOrNull
import io.github.sanketdebnath.engawa.core.util.ext.toUriOrNull
import io.github.sanketdebnath.engawa.explore.data.MangaSourcesRepository
import io.github.sanketdebnath.engawa.explore.domain.ExploreRepository
import io.github.sanketdebnath.engawa.filter.ui.FilterCoordinator
import io.github.sanketdebnath.engawa.list.domain.MangaListMapper
import io.github.sanketdebnath.engawa.local.data.LocalStorageChanges
import io.github.sanketdebnath.engawa.local.data.LocalStorageManager
import io.github.sanketdebnath.engawa.local.domain.DeleteLocalMangaUseCase
import io.github.sanketdebnath.engawa.local.domain.model.LocalManga
import kotlinx.coroutines.flow.SharedFlow
import org.koitharu.kotatsu.parsers.model.Manga
import javax.inject.Inject

@HiltViewModel
class LocalListHiltViewModel @Inject constructor(
	savedStateHandle: SavedStateHandle,
	mangaRepositoryFactory: MangaRepository.Factory,
	filterCoordinator: FilterCoordinator,
	settings: AppSettings,
	mangaListMapper: MangaListMapper,
	deleteLocalMangaUseCase: DeleteLocalMangaUseCase,
	exploreRepository: ExploreRepository,
	@LocalStorageChanges localStorageChanges: SharedFlow<LocalManga?>,
	localStorageManager: LocalStorageManager,
	sourcesRepository: MangaSourcesRepository,
	mangaDataRepository: MangaDataRepository,
) : LocalListViewModel(
	repository = mangaRepositoryFactory.create(LocalMangaSource),
	filterCoordinator = filterCoordinator,
	settings = settings,
	mangaListMapper = mangaListMapper,
	deleteLocalMangaUseCase = deleteLocalMangaUseCase,
	exploreRepository = exploreRepository,
	localStorageChanges = localStorageChanges,
	sourcesRepository = sourcesRepository,
	mangaDataRepository = mangaDataRepository,
	showInlineFilter = savedStateHandle[AppRouter.KEY_IS_BOTTOMTAB] ?: false,
	isPermissionMissing = localStorageManager::isPermissionMissing,
)

/** The memory card can only be read with a permission that the reader has to give in the system settings. */
private suspend fun LocalStorageManager.isPermissionMissing(manga: List<Manga>): Boolean =
	!hasExternalStoragePermission(isReadOnly = true) && manga.any {
		val file = it.url.toUriOrNull()?.toFileOrNull()
		file != null && isOnExternalStorage(file)
	}
