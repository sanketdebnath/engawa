package org.koitharu.kotatsu.core.ui.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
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
fun Modifier.hidesMainBar(): Modifier {
	val onHide = LocalMainBarHider.current ?: return this
	DisposableEffect(onHide) {
		onDispose { onHide(false) }
	}
	return nestedScroll(remember(onHide) { MainBarScroll(onHide) })
}

private class MainBarScroll(private val onHide: (Boolean) -> Unit) : NestedScrollConnection {

	override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
		if (consumed.y != 0f) {
			onHide(consumed.y < 0f)
		}
		return Offset.Zero
	}
}
