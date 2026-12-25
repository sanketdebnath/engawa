package io.github.sanketdebnath.engawa.details.ui.scrobbling

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.scrobbling.common.domain.Scrobbler
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.ScrobblerService
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.ScrobblingInfo
import javax.inject.Inject

/** Several taps in a row should reach the website as one change. */
private const val SEND_DELAY_MILLIS = 700L

/** Belongs to the screen, so a change is still sent when the sheet is closed right away. */
@HiltViewModel
class TrackingChapterViewModel @Inject constructor(
	private val scrobblers: Set<@JvmSuppressWildcards Scrobbler>,
) : BaseViewModel() {

	private val jobs = HashMap<ScrobblerService, Job>()
	private val mutablePending = MutableStateFlow(emptyMap<ScrobblerService, PendingChapter>())

	/** What was chosen and has not been answered yet, so that other updates cannot put the old number back. */
	val pending = mutablePending.asStateFlow()

	fun setChapter(info: ScrobblingInfo, chapter: Int) {
		val scrobbler = scrobblers.firstOrNull { it.scrobblerService == info.scrobbler } ?: return
		val change = PendingChapter(chapter)
		mutablePending.update { it + (info.scrobbler to change) }
		jobs[info.scrobbler]?.cancel()
		jobs[info.scrobbler] = launchJob(Dispatchers.Default) {
			delay(SEND_DELAY_MILLIS)
			withContext(NonCancellable) {
				try {
					scrobbler.setChapter(info.mangaId, chapter)
				} finally {
					// A later tap may be waiting by now, and its number stays
					mutablePending.update { if (it[info.scrobbler] === change) it - info.scrobbler else it }
				}
			}
		}
	}
}

/** Told apart by identity, because two taps can choose the same number. */
class PendingChapter(val chapter: Int)
