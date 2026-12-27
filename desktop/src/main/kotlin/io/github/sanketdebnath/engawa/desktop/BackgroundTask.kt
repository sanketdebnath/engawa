package io.github.sanketdebnath.engawa.desktop

import io.github.sanketdebnath.engawa.tracker.domain.CheckNewChaptersUseCase
import io.github.sanketdebnath.engawa.tracker.domain.GetTracksUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.supervisorScope

/** As many as the Android app asks at a time. */
private const val MAX_PARALLELISM = 6

/** Work that goes on when its screen is closed, once at a time. */
class BackgroundTask(private val scope: CoroutineScope, private val work: suspend () -> Unit) {

	private val running = MutableStateFlow(false)
	val isRunning: StateFlow<Boolean> = running

	fun start() {
		if (!running.compareAndSet(expect = false, update = true)) {
			return
		}
		scope.launch {
			try {
				work()
			} finally {
				running.value = false
			}
		}
	}
}

/** Looks for new chapters of everything that is read or kept. */
suspend fun checkAll(getTracks: GetTracksUseCase, check: CheckNewChaptersUseCase) {
	val requests = Semaphore(MAX_PARALLELISM)
	supervisorScope {
		for (track in getTracks(Int.MAX_VALUE)) {
			// A website that fails is noted with its manga and does not stop the others
			launch { requests.withPermit { check(track) } }
		}
	}
}
