package org.koitharu.kotatsu.settings.reader

import android.os.Bundle
import androidx.activity.viewModels
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.core.exceptions.resolve.SnackbarErrorObserver
import org.koitharu.kotatsu.core.ui.compose.ComposeActivity
import org.koitharu.kotatsu.core.util.ext.observeEvent

@AndroidEntryPoint
class ReaderTapGridConfigActivity : ComposeActivity() {

	private val viewModel: ReaderTapGridConfigViewModel by viewModels()

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setScreen {
			TapGridScreen(viewModel, onBack = onBackPressedDispatcher::onBackPressed)
		}
		viewModel.onError.observeEvent(this, SnackbarErrorObserver(snackbarHost, null))
	}
}
