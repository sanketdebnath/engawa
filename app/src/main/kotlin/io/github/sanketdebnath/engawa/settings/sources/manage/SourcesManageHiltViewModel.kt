package io.github.sanketdebnath.engawa.settings.sources.manage

import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.explore.data.MangaSourcesRepository
import javax.inject.Inject

@HiltViewModel
class SourcesManageHiltViewModel @Inject constructor(
	settings: AppSettings,
	repository: MangaSourcesRepository,
) : SourcesManageViewModel(settings, repository)
