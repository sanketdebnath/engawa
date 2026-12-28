package io.github.sanketdebnath.engawa.settings.sources.catalog

import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.explore.data.MangaSourcesRepository
import javax.inject.Inject

@HiltViewModel
class SourcesCatalogHiltViewModel @Inject constructor(
	repository: MangaSourcesRepository,
	settings: AppSettings,
) : SourcesCatalogViewModel(repository, settings)
