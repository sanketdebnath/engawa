package io.github.sanketdebnath.engawa.scrobbling.kitsu.ui

import android.content.Intent
import android.os.Bundle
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.core.net.toUri
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeActivity
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import org.koitharu.kotatsu.parsers.util.urlEncoded
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.ScrobblerService
import io.github.sanketdebnath.engawa.scrobbling.common.ui.config.brandColor
import io.github.sanketdebnath.engawa.settings.protect.FormField
import io.github.sanketdebnath.engawa.settings.protect.SignInScreen
import io.github.sanketdebnath.engawa.settings.protect.canSignInToKitsu

private const val MAX_LENGTH = 512

@AndroidEntryPoint
class KitsuAuthActivity : ComposeActivity() {

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setScreen { KitsuScreen() }
	}

	@Composable
	private fun KitsuScreen() {
		var email by rememberSaveable { mutableStateOf("") }
		// Not saveable: the password stays out of saved instance state
		var password by remember { mutableStateOf("") }
		val passwordFocus = remember { FocusRequester() }
		val canContinue = canSignInToKitsu(email.trim(), password.trim())
		val onContinue = {
			if (canContinue) {
				continueAuth(email.trim(), password.trim())
			}
		}
		SignInScreen(
			icon = R.drawable.ic_kitsu,
			headline = stringResource(R.string.sign_in_kitsu_headline),
			intro = stringResource(R.string.email_password_enter_hint),
			brand = ScrobblerService.KITSU.brandColor,
			onBack = ::finish,
			footer = {
				PrimaryButton(
					title = stringResource(R.string.connect_account),
					onClick = onContinue,
					modifier = Modifier.weight(1f),
					isEnabled = canContinue,
				)
			},
		) {
			FormField(
				label = stringResource(R.string.email),
				value = email,
				onValueChange = { email = it.take(MAX_LENGTH) },
				modifier = Modifier.semantics { contentType = ContentType.Username },
				keyboardType = KeyboardType.Email,
				imeAction = ImeAction.Next,
				onImeAction = { passwordFocus.requestFocus() },
				placeholder = stringResource(R.string.sign_in_email_placeholder),
			)
			FormField(
				label = stringResource(R.string.password),
				value = password,
				onValueChange = { password = it.take(MAX_LENGTH) },
				modifier = Modifier
					.focusRequester(passwordFocus)
					.semantics { contentType = ContentType.Password },
				isSecret = true,
				onImeAction = onContinue,
			)
		}
	}

	private fun continueAuth(email: String, password: String) {
		val url = "kotatsu://kitsu-auth?code=" + "$email;$password".urlEncoded()
		// The address carries the password, so no other app may be offered it
		val intent = Intent(Intent.ACTION_VIEW, url.toUri()).setPackage(packageName)
		startActivity(intent)
		finishAfterTransition()
	}
}
