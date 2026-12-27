package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.sanketdebnath.engawa.desktop.WindowState

val LocalWindowState = staticCompositionLocalOf<WindowState?> { null }

/** The window sees every key first, so it has to be told what Escape should close before anything else. */
@Composable
fun CloseOnEscape(onClose: () -> Unit) {
	val state = LocalWindowState.current ?: return
	val latestClose by rememberUpdatedState(onClose)
	DisposableEffect(state) {
		val close = { latestClose() }
		state.overlays += close
		onDispose { state.overlays -= close }
	}
}
