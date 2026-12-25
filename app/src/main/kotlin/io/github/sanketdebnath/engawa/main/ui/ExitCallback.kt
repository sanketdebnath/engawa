package io.github.sanketdebnath.engawa.main.ui

import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.observeAsFlow

/** Asks for a second press before leaving, if the reader wants that. */
class ExitCallback(
	private val activity: MainActivity,
	private val snackbarHost: View,
) : OnBackPressedCallback(false) {

	private var job: Job? = null
	private val isDisabledByTimeout = MutableStateFlow(false)

	init {
		val isEnabledInSettings = activity.settings
			.observeAsFlow(AppSettings.KEY_EXIT_CONFIRM) { isExitConfirmationEnabled }
			.flowOn(Dispatchers.Default)
		activity.lifecycleScope.launch {
			combine(isEnabledInSettings, isDisabledByTimeout) { isWanted, isPaused -> isWanted && !isPaused }
				.collect { isEnabled = it }
		}
	}

	override fun handleOnBackPressed() {
		job?.cancel()
		job = activity.lifecycleScope.launch {
			isDisabledByTimeout.value = true
			val snackbar = Snackbar.make(snackbarHost, R.string.confirm_exit, Snackbar.LENGTH_INDEFINITE)
			snackbar.anchorView = activity.bottomNav
			snackbar.show()
			delay(2000)
			snackbar.dismiss()
			isDisabledByTimeout.value = false
		}
	}
}
