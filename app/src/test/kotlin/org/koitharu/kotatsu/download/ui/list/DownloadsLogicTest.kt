package org.koitharu.kotatsu.download.ui.list

import androidx.work.WorkInfo
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
	fun selectionOffersOnlyWhatAppliesToAll() {
		val running = item(WorkInfo.State.RUNNING)
		val done = item(WorkInfo.State.SUCCEEDED)
		assertEquals(DownloadButtons(pause = true, cancel = true), selectionButtons(listOf(running)))
		assertEquals(DownloadButtons(), selectionButtons(listOf(running, done)))
		assertFalse(canRemove(listOf(running, done)))
		assertTrue(canRemove(listOf(done)))
	}
}
