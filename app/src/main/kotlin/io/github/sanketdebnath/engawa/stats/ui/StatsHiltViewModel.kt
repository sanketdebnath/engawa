package io.github.sanketdebnath.engawa.stats.ui

import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.favourites.domain.FavouritesRepository
import io.github.sanketdebnath.engawa.stats.data.StatsRepository
import javax.inject.Inject

/** Hilt exists on Android only, so the shared view model gets its dependencies here. */
@HiltViewModel
class StatsHiltViewModel @Inject constructor(
	repository: StatsRepository,
	settings: AppSettings,
	favouritesRepository: FavouritesRepository,
) : StatsViewModel(repository, settings, favouritesRepository)
