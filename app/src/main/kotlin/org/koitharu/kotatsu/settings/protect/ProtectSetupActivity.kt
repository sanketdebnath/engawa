package org.koitharu.kotatsu.settings.protect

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.ui.compose.ComposeActivity
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.PrimaryButton
import org.koitharu.kotatsu.core.ui.compose.SwitchRow
import org.koitharu.kotatsu.core.util.ext.observeEvent
import org.koitharu.kotatsu.settings.sources.catalog.SourceScreen

@AndroidEntryPoint
class ProtectSetupActivity : ComposeActivity() {

	private val viewModel by viewModels<ProtectSetupViewModel>()

	// Kept in memory only, so the password never reaches saved instance state
	private var password by mutableStateOf("")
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
		viewModel.onClearText.observeEvent(this) {
			password = ""
			errorMessage = null
		}
	}

	private fun onNext() {
		if (isPasswordLongEnough(password)) {
			viewModel.onNextClick(password)
		}
	}

	@Composable
	private fun SetupScreen() {
		val isSecondStep by viewModel.isSecondStep.collectAsStateWithLifecycle()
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
					Text(
						text = stringResource(R.string.protect_application_subtitle),
						style = MaterialTheme.typography.bodyLarge,
					)
					FormField(
						label = stringResource(R.string.password),
						value = password,
						onValueChange = {
							password = it.take(MAX_PASSWORD_LENGTH)
							errorMessage = null
						},
						support = if (isPasswordHintShown(password, isSecondStep)) {
							stringResource(
								if (isSecondStep) R.string.repeat_password else R.string.password_length_hint,
							)
						} else {
							null
						},
						error = errorMessage,
						isSecret = true,
						onImeAction = ::onNext,
					)
					if (isSecondStep && packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)) {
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
					title = stringResource(if (isSecondStep) R.string.confirm else R.string.next),
					onClick = ::onNext,
					modifier = Modifier
						.fillMaxWidth()
						.padding(horizontal = 16.dp, vertical = 12.dp),
					isEnabled = isPasswordLongEnough(password),
				)
			}
		}
	}
}
