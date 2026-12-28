package io.github.sanketdebnath.engawa.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.ui.compose.stayAtTop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

private const val BEST_MATCH = 0

class StayAtTopTest {

	private var rows by mutableStateOf((1..50).toList())

	@Test
	fun showsWhatArrivesAboveTheFirstRow() = assertEquals(0, firstRowAfterBestMatch(LazyListState()))

	@Test
	fun leavesAScrolledListAlone() = assertEquals(11, firstRowAfterBestMatch(LazyListState(10)))

	private fun firstRowAfterBestMatch(list: LazyListState): Int = runBlocking(Dispatchers.Main) {
		val scene = ImageComposeScene(100, 200, coroutineContext = Dispatchers.Main) {
			// Read here, because the list has to be asked again whenever its content changes
			val shown = rows
			list.stayAtTop()
			LazyColumn(state = list) {
				items(shown, key = { it }) { Box(Modifier.height(20.dp)) }
			}
		}
		try {
			scene.render(0).close()
			rows = listOf(BEST_MATCH) + rows
			for (frame in 1..3) {
				scene.render(frame * FRAME_NANOS).close()
			}
			list.firstVisibleItemIndex
		} finally {
			scene.close()
		}
	}
}
