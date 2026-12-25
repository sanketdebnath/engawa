package io.github.sanketdebnath.engawa.download.ui.list

import androidx.work.WorkInfo
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.util.UUID

class DownloadsLogicTest {

	private fun item(state: WorkInfo.State, isPaused: Boolean = false, error: String? = null) = DownloadItemModel(
		id = UUID.randomUUID(),
		workState = state,
		isIndeterminate = false,
		isPaused = isPaused,
		manga = null,
		error = error,
		max = 10,
		progress = 5,
		eta = 0L,
		isStuck = false,
		timestamp = Instant.EPOCH,
		chaptersDownloaded = 0,
		isExpanded = false,
		chapters = MutableStateFlow(null),
	)

	@Test
	fun skipIsOfferedOnlyWhenAnErrorPausedTheDownload() {
		val failing = item(WorkInfo.State.RUNNING, isPaused = true, error = "404")
		assertEquals(DownloadButtons(resume = true, skip = true, cancel = true), downloadButtons(failing))
		val paused = item(WorkInfo.State.RUNNING, isPaused = true)
		assertEquals(DownloadButtons(resume = true, cancel = true), downloadButtons(paused))
		assertEquals(DownloadButtons(), downloadButtons(item(WorkInfo.State.FAILED)))
	}

	@Test
	fun anErrorStopsADownloadAndAPauseOnlyPutsItAside() {
		assertEquals(DownloadGroup.ACTIVE, item(WorkInfo.State.RUNNING).group)
		assertEquals(DownloadGroup.UP_NEXT, item(WorkInfo.State.RUNNING, isPaused = true).group)
		assertEquals(DownloadGroup.STOPPED, item(WorkInfo.State.RUNNING, isPaused = true, error = "404").group)
	}

	@Test
	fun positionIsReadBackFromTheProgressOfTheWorker() {
		// Chapter 2 of 3, page 11 of 19
		assertEquals(DownloadPosition(chapter = 1, page = 11, pages = 19), downloadPosition(57, 30, 3))
		assertEquals(DownloadPosition(chapter = 0, page = 19, pages = 19), downloadPosition(57, 19, 3))
		assertNull(downloadPosition(max = 57, progress = 30, chapters = 0))
		assertNull(downloadPosition(max = 58, progress = 30, chapters = 3))
	}

	@Test
	fun selectionOffersOnlyWhatAppliesToAll() {
		val running = item(WorkInfo.State.RUNNING)
		val done = item(WorkInfo.State.SUCCEEDED)
		assertEquals(DownloadButtons(pause = true, cancel = true), selectionButtons(listOf(running)))
		assertEquals(DownloadButtons(), selectionButtons(listOf(running, done)))
		assertFalse(canRemove(listOf(running, done)))
		assertTrue(canRemove(listOf(done)))
	}
}
