package io.github.sanketdebnath.engawa.reader.ui

import android.app.Activity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.DialogAction
import io.github.sanketdebnath.engawa.core.ui.compose.DialogSwitch
import io.github.sanketdebnath.engawa.core.ui.compose.showDialog

/** Asks whether to keep this manga out of history. Without an answer the reader closes. */
internal fun Activity.askForIncognitoMode(onAnswer: (isIncognito: Boolean, dontAskAgain: Boolean) -> Unit) {
	var dontAskAgain by mutableStateOf(false)
	showDialog(
		title = getString(R.string.incognito_mode),
		message = getString(R.string.incognito_mode_hint_nsfw),
		actions = listOf(
			DialogAction(getString(android.R.string.cancel)) { finishAfterTransition() },
			DialogAction(getString(R.string.disable)) { onAnswer(false, dontAskAgain) },
			DialogAction(getString(R.string.incognito), isPrimary = true) { onAnswer(true, dontAskAgain) },
		),
		onCancel = { finishAfterTransition() },
	) {
		DialogSwitch(getString(R.string.dont_ask_again), dontAskAgain) { dontAskAgain = it }
	}
}

/** Whether a foldable device is open, flat or partly. */
internal fun Activity.observeUnfolded(): Flow<Boolean> = WindowInfoTracker.getOrCreate(this)
	.windowLayoutInfo(this)
	.map { info ->
		when (info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull()?.state) {
			FoldingFeature.State.HALF_OPENED, FoldingFeature.State.FLAT -> true
			else -> false
		}
	}.distinctUntilChanged()
