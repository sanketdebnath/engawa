package io.github.sanketdebnath.engawa.reader.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.toSize

/** Where the floating bars are, so that a tap on one does not also turn the page below it. */
class FloatingBars {

	private val bounds = HashMap<Any, Rect>()

	fun isAt(rawX: Int, rawY: Int): Boolean {
		val point = Offset(rawX.toFloat(), rawY.toFloat())
		return bounds.values.any { point in it }
	}

	@Composable
	fun Modifier.floatingBar(): Modifier {
		val key = remember { Any() }
		DisposableEffect(key) {
			onDispose { bounds.remove(key) }
		}
		return onGloballyPositioned { bounds[key] = Rect(it.positionOnScreen(), it.size.toSize()) }
	}
}
