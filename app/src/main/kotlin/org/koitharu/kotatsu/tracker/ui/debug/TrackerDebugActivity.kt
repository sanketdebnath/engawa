package org.koitharu.kotatsu.tracker.ui.debug

import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.core.exceptions.resolve.SnackbarErrorObserver
import org.koitharu.kotatsu.core.nav.router
import org.koitharu.kotatsu.core.ui.compose.ComposeActivity
import org.koitharu.kotatsu.core.util.ext.observeEvent

@AndroidEntryPoint
class TrackerDebugActivity : ComposeActivity() {

	private val viewModel by viewModels<TrackerDebugViewModel>()

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setScreen {
			val items by viewModel.content.collectAsStateWithLifecycle()
			val retrying by viewModel.retrying.collectAsStateWithLifecycle()
			TrackerDebugScreen(
				items = items,
				retrying = retrying,
				onBack = { onBackPressedDispatcher.onBackPressed() },
				onRetry = { viewModel.retry(it.manga) },
				onClick = { router.openDetails(it.manga) },
			)
		}
		viewModel.onError.observeEvent(this, SnackbarErrorObserver(snackbarHost, null))
	}
}
