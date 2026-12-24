package org.koitharu.kotatsu.reader.ui.colorfilter

import androidx.activity.OnBackPressedCallback
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.ui.compose.DialogAction
import org.koitharu.kotatsu.core.ui.compose.showDialog
import org.koitharu.kotatsu.core.util.ext.call

class ColorFilterConfigBackPressedDispatcher(
	private val activity: ColorFilterConfigActivity,
	private val viewModel: ColorFilterConfigViewModel,
) : OnBackPressedCallback(true) {

	override fun handleOnBackPressed() {
		if (viewModel.isChanged) {
			showConfirmation()
		} else {
			viewModel.onDismiss.call(Unit)
		}
	}

	private fun showConfirmation() {
		activity.showDialog(
			title = activity.getString(R.string.color_correction),
			message = activity.getString(R.string.text_unsaved_changes_prompt),
			actions = listOf(
				DialogAction(activity.getString(android.R.string.cancel)),
				DialogAction(activity.getString(R.string.discard)) { viewModel.onDismiss.call(Unit) },
				DialogAction(activity.getString(R.string.save), isPrimary = true) { activity.showSaveConfirmation() },
			),
		)
	}
}
