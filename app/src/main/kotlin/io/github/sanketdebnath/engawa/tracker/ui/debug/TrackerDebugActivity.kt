package io.github.sanketdebnath.engawa.tracker.ui.debug

import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.core.exceptions.resolve.SnackbarErrorObserver
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeActivity
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent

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
