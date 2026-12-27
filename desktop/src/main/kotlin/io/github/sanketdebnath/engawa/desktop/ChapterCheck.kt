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

/** Looks for new chapters of everything that is read or kept, while the window is open. */
class ChapterCheck(
	private val scope: CoroutineScope,
	private val getTracks: GetTracksUseCase,
	private val check: CheckNewChaptersUseCase,
) {

	private val running = MutableStateFlow(false)
	val isRunning: StateFlow<Boolean> = running

	fun start() {
		if (!running.compareAndSet(expect = false, update = true)) {
			return
		}
		scope.launch {
			try {
				val requests = Semaphore(MAX_PARALLELISM)
				supervisorScope {
					for (track in getTracks(Int.MAX_VALUE)) {
						// A website that fails is noted with its manga and does not stop the others
						launch { requests.withPermit { check(track) } }
					}
				}
			} finally {
				running.value = false
			}
		}
	}
}
