package io.github.sanketdebnath.engawa.core.ui.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf

/** What the open screens want to undo first when Escape is pressed. */
class BackActions {

	private val actions = ArrayList<() -> Unit>()

	/** @return whether there was something to undo */
	fun goBack(): Boolean {
		val action = actions.lastOrNull() ?: return false
		action()
		return true
	}

	internal fun add(action: () -> Unit) {
		actions += action
	}

	internal fun remove(action: () -> Unit) {
		actions -= action
	}
}

/** The window provides its own and asks it when Escape is pressed. */
val LocalBackActions = staticCompositionLocalOf { BackActions() }

@Composable
actual fun BackHandler(enabled: Boolean, onBack: () -> Unit) {
	val actions = LocalBackActions.current
	val currentOnBack by rememberUpdatedState(onBack)
	if (enabled) {
		DisposableEffect(actions) {
			val action = { currentOnBack() }
			actions.add(action)
			onDispose { actions.remove(action) }
		}
	}
}
