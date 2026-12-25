package io.github.sanketdebnath.engawa.settings.reader

import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.core.exceptions.resolve.SnackbarErrorObserver
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeActivity
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent

@AndroidEntryPoint
class ReaderTapGridConfigActivity : ComposeActivity() {

	private val viewModel: ReaderTapGridConfigViewModel by viewModels()
	private val previewViewModel: ReaderPreviewViewModel by viewModels()

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setScreen {
			val lastRead by previewViewModel.lastRead.collectAsStateWithLifecycle()
			TapGridScreen(viewModel, lastRead, onBack = onBackPressedDispatcher::onBackPressed)
		}
		viewModel.onError.observeEvent(this, SnackbarErrorObserver(snackbarHost, null))
	}
}
