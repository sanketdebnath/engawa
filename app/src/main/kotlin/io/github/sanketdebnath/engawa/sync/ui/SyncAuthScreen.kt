package io.github.sanketdebnath.engawa.sync.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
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
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import io.github.sanketdebnath.engawa.settings.protect.FormField
import io.github.sanketdebnath.engawa.settings.protect.MAX_PASSWORD_LENGTH
import io.github.sanketdebnath.engawa.settings.protect.SignInScreen
import io.github.sanketdebnath.engawa.settings.protect.isPasswordLongEnough
import io.github.sanketdebnath.engawa.settings.protect.isValidEmail

/** One form for the email and the password. */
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
	val passwordFocus = remember { FocusRequester() }
	val canSignIn = !isLoading && isValidEmail(email.trim()) && isPasswordLongEnough(password)

	fun signIn() {
		if (canSignIn) {
			onSignIn(email.trim(), password)
		}
	}

	SignInScreen(
		icon = R.drawable.ic_sync,
		headline = stringResource(R.string.sign_in_sync_headline),
		intro = stringResource(R.string.sync_auth_hint),
		brand = Color(0xFF1D6B4D),
		onBack = onBack,
		footer = {
			TonalButton(title = stringResource(R.string.sync_server), onClick = onChooseServer)
			PrimaryButton(
				title = stringResource(R.string._continue),
				onClick = ::signIn,
				modifier = Modifier.weight(1f),
				isEnabled = canSignIn,
			)
		},
	) {
		FormField(
			label = stringResource(R.string.email),
			value = email,
			onValueChange = { email = it },
			modifier = Modifier.semantics { contentType = ContentType.Username },
			isEnabled = !isLoading,
			keyboardType = KeyboardType.Email,
			imeAction = ImeAction.Next,
			onImeAction = { passwordFocus.requestFocus() },
			placeholder = stringResource(R.string.sign_in_email_placeholder),
		)
		FormField(
			label = stringResource(R.string.password),
			value = password,
			onValueChange = { password = it.take(MAX_PASSWORD_LENGTH) },
			modifier = Modifier
				.focusRequester(passwordFocus)
				.semantics { contentType = ContentType.Password },
			isEnabled = !isLoading,
			isSecret = true,
			onImeAction = ::signIn,
		)
		if (isLoading) {
			LoadingMark(Modifier.fillMaxWidth())
		}
	}
}
