package org.koitharu.kotatsu.settings.tracker

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.plus
import org.koitharu.kotatsu.core.ui.BaseViewModel
import org.koitharu.kotatsu.favourites.domain.FavouritesRepository
import org.koitharu.kotatsu.tracker.domain.ObserveLastCheckUseCase
import org.koitharu.kotatsu.tracker.work.TrackWorker
import javax.inject.Inject

@HiltViewModel
class TrackerSettingsViewModel @Inject constructor(
	observeLastCheckUseCase: ObserveLastCheckUseCase,
	favouritesRepository: FavouritesRepository,
	private val scheduler: TrackWorker.Scheduler,
) : BaseViewModel() {

	/** Null until it is read. */
	val lastCheck = observeLastCheckUseCase()
		.withErrorHandling()
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.WhileSubscribed(STOP_TIMEOUT), null)

	val isChecking = scheduler.observeIsRunning()
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.WhileSubscribed(STOP_TIMEOUT), false)

	/** Names of the categories that are checked. Null until they are read. */
	val categories = favouritesRepository.observeCategories()
		.map { list -> list.filter { it.isTrackingEnabled }.map { it.title } }
		.withErrorHandling()
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.WhileSubscribed(STOP_TIMEOUT), null)

	fun checkNow() = scheduler.startNow()

	private companion object {

		const val STOP_TIMEOUT = 5_000L
	}
}
