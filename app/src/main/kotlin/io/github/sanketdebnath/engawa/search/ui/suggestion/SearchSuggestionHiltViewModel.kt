package io.github.sanketdebnath.engawa.search.ui.suggestion

import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.explore.data.MangaSourcesRepository
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import io.github.sanketdebnath.engawa.list.domain.MangaListMapper
import io.github.sanketdebnath.engawa.search.domain.MangaSearchRepository
import javax.inject.Inject

@HiltViewModel
class SearchSuggestionHiltViewModel @Inject constructor(
	repository: MangaSearchRepository,
	settings: AppSettings,
	sourcesRepository: MangaSourcesRepository,
	historyRepository: HistoryRepository,
	mangaListMapper: MangaListMapper,
) : SearchSuggestionViewModel(repository, settings, sourcesRepository, historyRepository, mangaListMapper)
