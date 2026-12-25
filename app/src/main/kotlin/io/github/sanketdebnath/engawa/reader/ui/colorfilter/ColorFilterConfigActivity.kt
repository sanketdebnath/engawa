package io.github.sanketdebnath.engawa.reader.ui.colorfilter

import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeActivity
import io.github.sanketdebnath.engawa.core.ui.compose.DialogAction
import io.github.sanketdebnath.engawa.core.ui.compose.showDialog
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent

@AndroidEntryPoint
class ColorFilterConfigActivity : ComposeActivity() {

	private val viewModel: ColorFilterConfigViewModel by viewModels()

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setScreen {
			val colorFilter by viewModel.colorFilter.collectAsStateWithLifecycle()
			val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
			ColorFilterScreen(
				page = viewModel.preview,
				filter = colorFilter,
				isEnabled = !isLoading,
				viewModel = viewModel,
				onBack = onBackPressedDispatcher::onBackPressed,
				onDone = ::showSaveConfirmation,
			)
		}
		onBackPressedDispatcher.addCallback(ColorFilterConfigBackPressedDispatcher(this, viewModel))
		viewModel.onDismiss.observeEvent(this) {
			finishAfterTransition()
		}
	}

	fun showSaveConfirmation() {
		showDialog(
			title = getString(R.string.apply),
			message = getString(R.string.color_correction_apply_text),
			actions = listOf(
				DialogAction(getString(android.R.string.cancel)),
				DialogAction(getString(R.string.globally)) { viewModel.saveGlobally() },
				DialogAction(getString(R.string.this_manga), isPrimary = true) { viewModel.save() },
			),
		)
	}
}
