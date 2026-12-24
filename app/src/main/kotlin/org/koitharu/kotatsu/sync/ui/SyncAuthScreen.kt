package org.koitharu.kotatsu.sync.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.ui.compose.PrimaryButton
import org.koitharu.kotatsu.core.ui.compose.TonalButton
import org.koitharu.kotatsu.library.ui.LoadingMark
import org.koitharu.kotatsu.settings.protect.FormField
import org.koitharu.kotatsu.settings.protect.MAX_PASSWORD_LENGTH
import org.koitharu.kotatsu.settings.protect.SignInScreen
import org.koitharu.kotatsu.settings.protect.isPasswordLongEnough
import org.koitharu.kotatsu.settings.protect.isValidEmail

/** Asks for the email first and for the password in a second step. */
@Composable
fun SyncAuthScreen(
	isLoading: Boolean,
	onBack: () -> Unit,
	onChooseServer: () -> Unit,
	onSignIn: (email: String, password: String) -> Unit,
) {
	var email by rememberSaveable { mutableStateOf("") }
	// Not saveable: the password stays out of saved instance state
	var password by remember { mutableStateOf("") }
	var isPasswordStep by rememberSaveable { mutableStateOf(false) }
	var hasChangedStep by remember { mutableStateOf(false) }
	val focusRequester = remember { FocusRequester() }
	val canGoNext = !isLoading && isValidEmail(email.trim())
	val canSignIn = !isLoading && isPasswordLongEnough(password)

	fun showStep(isPassword: Boolean) {
		isPasswordStep = isPassword
		hasChangedStep = true
	}

	fun goNext() {
		if (canGoNext) {
			showStep(true)
		}
	}

	fun signIn() {
		if (canSignIn) {
			onSignIn(email.trim(), password)
		}
	}

	LaunchedEffect(isPasswordStep) {
		if (hasChangedStep) {
			focusRequester.requestFocus()
		}
	}
	// While loading, back leaves the screen and cancels the sign in
	BackHandler(enabled = isPasswordStep && !isLoading) { showStep(false) }
	SignInScreen(
		title = stringResource(R.string.sync),
		icon = R.drawable.ic_sync,
		headline = stringResource(R.string.sign_in_sync_headline),
		intro = stringResource(R.string.sync_auth_hint),
		brand = Color(0xFF1D6B4D),
		onBack = onBack,
		footer = {
			if (isPasswordStep) {
				TonalButton(title = stringResource(R.string.back), onClick = { showStep(false) })
				PrimaryButton(
					title = stringResource(R.string.done),
					onClick = ::signIn,
					modifier = Modifier.weight(1f),
					isEnabled = canSignIn,
				)
			} else {
				TonalButton(title = stringResource(R.string.sync_server), onClick = onChooseServer)
				PrimaryButton(
					title = stringResource(R.string.next),
					onClick = ::goNext,
					modifier = Modifier.weight(1f),
					isEnabled = canGoNext,
				)
			}
		},
	) {
		if (isPasswordStep) {
			FormField(
				label = stringResource(R.string.password),
				value = password,
				onValueChange = { password = it.take(MAX_PASSWORD_LENGTH) },
				modifier = Modifier
					.focusRequester(focusRequester)
					.semantics { contentType = ContentType.Password },
				isEnabled = !isLoading,
				isSecret = true,
				onImeAction = ::signIn,
			)
		} else {
			FormField(
				label = stringResource(R.string.email),
				value = email,
				onValueChange = { email = it },
				modifier = Modifier
					.focusRequester(focusRequester)
					.semantics { contentType = ContentType.Username },
				isEnabled = !isLoading,
				keyboardType = KeyboardType.Email,
				imeAction = ImeAction.Done,
				onImeAction = ::goNext,
			)
		}
		if (isLoading) {
			LoadingMark(Modifier.fillMaxWidth())
		}
	}
}
