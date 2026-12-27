package io.github.sanketdebnath.engawa.core.ui.util

import android.view.View
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.flow.FlowCollector
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.util.ext.findActivity
import io.github.sanketdebnath.engawa.main.ui.owners.BottomNavOwner
import io.github.sanketdebnath.engawa.main.ui.owners.BottomSheetOwner
import org.jetbrains.compose.resources.getString

class ReversibleActionObserver(
	private val snackbarHost: View,
) : FlowCollector<ReversibleAction> {

	override suspend fun emit(value: ReversibleAction) {
		val handle = value.handle
		val length = if (handle == null) Snackbar.LENGTH_SHORT else Snackbar.LENGTH_LONG
		val snackbar = Snackbar.make(snackbarHost, getString(value.text), length)
		when (val activity = snackbarHost.context.findActivity()) {
			is BottomNavOwner -> snackbar.anchorView = activity.bottomNav
			is BottomSheetOwner -> snackbar.anchorView = activity.bottomSheet
		}
		if (handle != null) {
			snackbar.setAction(R.string.undo) { handle.reverseAsync() }
		}
		snackbar.show()
	}
}
