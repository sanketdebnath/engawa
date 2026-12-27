package io.github.sanketdebnath.engawa.core.ui.compose

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll

/** Takes whether the main bar should make room for the list. Null where no main bar floats over the screen. */
val LocalMainBarHider = staticCompositionLocalOf<((Boolean) -> Unit)?> { null }

/** Hides the main bar while this list is scrolled down, and brings it back on the way up. */
@Composable
fun Modifier.hidesMainBar(listState: ScrollableState): Modifier {
	val onHide = LocalMainBarHider.current ?: return this
	DisposableEffect(onHide) {
		onDispose { onHide(false) }
	}
	// A list that has shrunk to fit the screen reports no scroll that could bring the bar back
	LaunchedEffect(onHide, listState) {
		snapshotFlow { !listState.canScrollForward && !listState.canScrollBackward }
			.collect { isStill -> if (isStill) onHide(false) }
	}
	return nestedScroll(remember(onHide) { MainBarScroll(onHide) })
}

private class MainBarScroll(private val onHide: (Boolean) -> Unit) : NestedScrollConnection {

	override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
		// Pulling down at the top consumes nothing, and still asks for the bar
		if (consumed.y < 0f) {
			onHide(true)
		} else if (consumed.y > 0f || available.y > 0f) {
			onHide(false)
		}
		return Offset.Zero
	}
}
