package org.koitharu.kotatsu.reader.ui

import android.app.Activity
import android.content.DialogInterface
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.ui.dialog.buildAlertDialog
import org.koitharu.kotatsu.core.ui.dialog.setCheckbox

/** Asks whether to keep this manga out of history. Without an answer the reader closes. */
internal fun Activity.askForIncognitoMode(onAnswer: (isIncognito: Boolean, dontAskAgain: Boolean) -> Unit) {
	buildAlertDialog(this, isCentered = true) {
		var dontAskAgain = false
		val listener = DialogInterface.OnClickListener { _, which ->
			if (which == DialogInterface.BUTTON_NEUTRAL) {
				finishAfterTransition()
			} else {
				onAnswer(which == DialogInterface.BUTTON_POSITIVE, dontAskAgain)
			}
		}
		setCheckbox(R.string.dont_ask_again, dontAskAgain) { _, isChecked ->
			dontAskAgain = isChecked
		}
		setIcon(R.drawable.ic_incognito)
		setTitle(R.string.incognito_mode)
		setMessage(R.string.incognito_mode_hint_nsfw)
		setPositiveButton(R.string.incognito, listener)
		setNegativeButton(R.string.disable, listener)
		setNeutralButton(android.R.string.cancel, listener)
		setOnCancelListener { finishAfterTransition() }
		setCancelable(true)
	}.show()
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
