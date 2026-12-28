package io.github.sanketdebnath.engawa.details.ui.related

import androidx.lifecycle.SavedStateHandle
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sanketdebnath.engawa.core.model.parcelable.ParcelableManga
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.parser.MangaRepository
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.util.ext.require
import io.github.sanketdebnath.engawa.list.domain.MangaListMapper
import io.github.sanketdebnath.engawa.local.data.LocalStorageChanges
import io.github.sanketdebnath.engawa.local.domain.model.LocalManga
import kotlinx.coroutines.flow.SharedFlow
import org.koitharu.kotatsu.parsers.model.Manga
import javax.inject.Inject

@HiltViewModel
class RelatedListHiltViewModel @Inject constructor(
	savedStateHandle: SavedStateHandle,
	mangaRepositoryFactory: MangaRepository.Factory,
	settings: AppSettings,
	mangaListMapper: MangaListMapper,
	mangaDataRepository: MangaDataRepository,
	@LocalStorageChanges localStorageChanges: SharedFlow<LocalManga?>,
) : RelatedListViewModel(
	seed = savedStateHandle.seed,
	repository = mangaRepositoryFactory.create(savedStateHandle.seed.source),
	settings = settings,
	mangaListMapper = mangaListMapper,
	mangaDataRepository = mangaDataRepository,
	localStorageChanges = localStorageChanges,
)

private val SavedStateHandle.seed: Manga
	get() = require<ParcelableManga>(AppRouter.KEY_MANGA).manga
