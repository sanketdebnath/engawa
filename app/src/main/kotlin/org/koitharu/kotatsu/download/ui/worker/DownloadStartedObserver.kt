package org.koitharu.kotatsu.download.ui.worker

import android.view.View
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.flow.FlowCollector
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.nav.AppRouter
import org.koitharu.kotatsu.core.util.ext.findActivity
import org.koitharu.kotatsu.main.ui.owners.BottomNavOwner
import org.koitharu.kotatsu.main.ui.owners.BottomSheetOwner

class DownloadStartedObserver(
	private val snackbarHost: View,
) : FlowCollector<Unit> {

	override suspend fun emit(value: Unit) {
		val snackbar = Snackbar.make(snackbarHost, R.string.download_started, Snackbar.LENGTH_LONG)
		snackbar.anchorAboveBar(snackbarHost)
		val router = AppRouter.from(snackbarHost)
		if (router != null) {
			snackbar.setAction(R.string.details) { router.openDownloads() }
		}
		snackbar.show()
	}
}

/** Keeps a snackbar above the floating bar of the screen. */
fun Snackbar.anchorAboveBar(host: View) {
	val bar = when (val activity = host.context.findActivity()) {
		is BottomNavOwner -> activity.bottomNav
		is BottomSheetOwner -> activity.bottomSheet
		else -> null
	}
	// A sheet has a window of its own, where a view of the screen below cannot be an anchor
	if (bar != null && bar.rootView === host.rootView) {
		anchorView = bar
	}
}
