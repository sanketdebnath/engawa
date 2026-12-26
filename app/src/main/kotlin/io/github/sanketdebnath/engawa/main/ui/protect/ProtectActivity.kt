package io.github.sanketdebnath.engawa.main.ui.protect

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.activity.viewModels
import androidx.biometric.AuthenticationRequest
import androidx.biometric.AuthenticationRequest.Biometric
import androidx.biometric.AuthenticationResult
import androidx.biometric.AuthenticationResultCallback
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS
import androidx.biometric.registerForAuthenticationResult
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withResumed
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.BACKDROP_ALPHA
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeActivity
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.ui.compose.backdropFilter
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayMessage
import io.github.sanketdebnath.engawa.core.util.ext.getParcelableExtraCompat
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.settings.protect.FormField
import io.github.sanketdebnath.engawa.settings.protect.MAX_PASSWORD_LENGTH

@AndroidEntryPoint
class ProtectActivity :
	ComposeActivity(),
	AuthenticationResultCallback {

	private val viewModel by viewModels<ProtectViewModel>()

	// Kept in memory only, so the password never reaches saved instance state
	private var password by mutableStateOf("")
	private var errorMessage by mutableStateOf<String?>(null)

	/** Null until it is known, so the keyboard does not open under the biometric prompt. */
	private var canUseBiometric by mutableStateOf<Boolean?>(null)

	private val biometricPrompt = registerForAuthenticationResult(resultCallback = this)

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
		setScreen { LockScreen() }
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
			viewBinding.composeView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
		}

		viewModel.onError.observeEvent(this) { errorMessage = it.getDisplayMessage(resources) }
		viewModel.onUnlockSuccess.observeEvent(this) {
			val intent = intent.getParcelableExtraCompat<Intent>(EXTRA_INTENT)
			startActivity(intent)
			finishAfterTransition()
		}
		lifecycleScope.launch {
			withResumed {
				canUseBiometric = useFingerprint()
			}
		}
	}

	override fun onAuthResult(result: AuthenticationResult) {
		if (result.isSuccess()) {
			viewModel.unlock()
		}
	}

	private fun tryUnlock() {
		if (password.isNotEmpty()) {
			viewModel.tryUnlock(password)
		}
	}

	private fun useFingerprint(): Boolean {
		if (!viewModel.isBiometricEnabled) {
			return false
		}
		if (BiometricManager.from(this).canAuthenticate(BIOMETRIC_WEAK) != BIOMETRIC_SUCCESS) {
			return false
		}
		val request = AuthenticationRequest.biometricRequest(
			title = getString(R.string.app_name),
			init = {
				setMinStrength(Biometric.Strength.Class2)
				setIsConfirmationRequired(false)
			},
		)
		biometricPrompt.launch(request)
		return true
	}

	@Composable
	private fun LockScreen() {
		val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
		val focusRequester = remember { FocusRequester() }
		LaunchedEffect(canUseBiometric) {
			if (canUseBiometric == false) {
				focusRequester.requestFocus()
			}
		}
		val backdrop by viewModel.backdrop.collectAsStateWithLifecycle()
		Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
			backdrop?.let {
				Image(
					bitmap = it.asImageBitmap(),
					contentDescription = null,
					modifier = Modifier
						.fillMaxSize()
						.alpha(BACKDROP_ALPHA)
						.blur(48.dp),
					contentScale = ContentScale.Crop,
					colorFilter = backdropFilter(),
				)
			}
			Column(
				modifier = Modifier
					.fillMaxSize()
					.safeDrawingPadding()
					.verticalScroll(rememberScrollState())
					.padding(24.dp),
				horizontalAlignment = Alignment.CenterHorizontally,
				verticalArrangement = Arrangement.Center,
			) {
				Column(
					modifier = Modifier.widthIn(max = 420.dp),
					verticalArrangement = Arrangement.spacedBy(22.dp),
				) {
					Text(
						text = stringResource(R.string.lock_title, stringResource(R.string.app_name)),
						modifier = Modifier.semantics { heading() },
						style = MaterialTheme.typography.headlineMedium,
					)
					FormField(
						label = stringResource(R.string.password),
						value = password,
						onValueChange = {
							password = it.take(MAX_PASSWORD_LENGTH)
							errorMessage = null
						},
						modifier = Modifier.focusRequester(focusRequester),
						error = errorMessage,
						isEnabled = !isLoading,
						isSecret = true,
						keyboardType = if (viewModel.isNumericPassword) {
							KeyboardType.NumberPassword
						} else {
							KeyboardType.Password
						},
						onImeAction = ::tryUnlock,
					)
					Row(
						horizontalArrangement = Arrangement.spacedBy(4.dp),
						verticalAlignment = Alignment.CenterVertically,
					) {
						PrimaryButton(
							title = stringResource(R.string.unlock),
							onClick = ::tryUnlock,
							modifier = Modifier.weight(1f),
							isEnabled = password.isNotEmpty() && !isLoading,
						)
						if (canUseBiometric == true) {
							FingerprintButton()
						}
					}
					TonalButton(
						title = stringResource(android.R.string.cancel),
						onClick = ::finish,
						modifier = Modifier.fillMaxWidth(),
					)
				}
			}
		}
	}

	@Composable
	private fun FingerprintButton() {
		PressableSurface(
			onClick = { useFingerprint() },
			corners = Corners(32.dp),
			color = MaterialTheme.colorScheme.secondaryContainer,
		) {
			Box(Modifier.size(width = 72.dp, height = 64.dp), contentAlignment = Alignment.Center) {
				Icon(
					painter = painterResource(R.drawable.ic_fingerprint),
					contentDescription = stringResource(androidx.biometric.R.string.use_biometric_label),
				)
			}
		}
	}

	companion object {

		private const val EXTRA_INTENT = "src_intent"

		fun newIntent(context: Context, sourceIntent: Intent): Intent {
			return Intent(context, ProtectActivity::class.java)
				.putExtra(EXTRA_INTENT, sourceIntent)
		}
	}
}
