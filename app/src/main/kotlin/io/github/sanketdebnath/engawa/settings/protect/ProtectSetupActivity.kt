package io.github.sanketdebnath.engawa.settings.protect

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeActivity
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.SwitchRow
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.settings.sources.catalog.SourceScreen

@AndroidEntryPoint
class ProtectSetupActivity : ComposeActivity() {

	private val viewModel by viewModels<ProtectSetupViewModel>()

	// Kept in memory only, so the passwords never reach saved instance state
	private var password by mutableStateOf("")
	private var repeated by mutableStateOf("")
	private var errorMessage by mutableStateOf<String?>(null)
	private var isBiometricChecked by mutableStateOf(false)

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
		isBiometricChecked = viewModel.isBiometricEnabled
		setScreen { SetupScreen() }
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
			viewBinding.composeView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
		}

		viewModel.onPasswordSet.observeEvent(this) {
			finishAfterTransition()
		}
		viewModel.onPasswordMismatch.observeEvent(this) {
			errorMessage = getString(R.string.passwords_mismatch)
		}
	}

	private fun canSubmit() = isPasswordLongEnough(password) && repeated.isNotEmpty()

	private fun submit() {
		if (canSubmit()) {
			viewModel.setPassword(password, repeated)
		}
	}

	@Composable
	private fun SetupScreen() {
		val passwordFocus = remember { FocusRequester() }
		val repeatFocus = remember { FocusRequester() }
		LaunchedEffect(passwordFocus) { passwordFocus.requestFocus() }
		SourceScreen(title = stringResource(R.string.protect_application), onBack = ::finish) {
			Column(
				modifier = Modifier
					.align(Alignment.CenterHorizontally)
					.widthIn(max = 480.dp)
					.navigationBarsPadding()
					.imePadding(),
			) {
				Column(
					modifier = Modifier
						.weight(1f, fill = false)
						.verticalScroll(rememberScrollState())
						.padding(horizontal = 16.dp, vertical = 12.dp),
					verticalArrangement = Arrangement.spacedBy(14.dp),
				) {
					FormField(
						label = stringResource(R.string.lock_new_password),
						value = password,
						onValueChange = {
							password = it.take(MAX_PASSWORD_LENGTH)
							errorMessage = null
						},
						modifier = Modifier.focusRequester(passwordFocus),
						support = stringResource(R.string.lock_length_hint),
						isSecret = true,
						imeAction = ImeAction.Next,
						onImeAction = { repeatFocus.requestFocus() },
					)
					FormField(
						label = stringResource(R.string.lock_repeat_password),
						value = repeated,
						onValueChange = {
							repeated = it.take(MAX_PASSWORD_LENGTH)
							errorMessage = null
						},
						modifier = Modifier.focusRequester(repeatFocus),
						error = errorMessage,
						isSecret = true,
						onImeAction = ::submit,
					)
					if (packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)) {
						SwitchRow(
							title = stringResource(R.string.use_fingerprint),
							isChecked = isBiometricChecked,
							corners = Corners(26.dp),
							onChange = {
								isBiometricChecked = it
								viewModel.setBiometricEnabled(it)
							},
						)
					}
				}
				PrimaryButton(
					title = stringResource(R.string.lock_turn_on),
					onClick = ::submit,
					modifier = Modifier
						.fillMaxWidth()
						.padding(horizontal = 16.dp, vertical = 12.dp),
					isEnabled = canSubmit(),
				)
			}
		}
	}
}
