package org.koitharu.kotatsu.settings.discord

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.prefs.AppSettings
import org.koitharu.kotatsu.core.ui.compose.ActionRow
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.DISABLED_ALPHA
import org.koitharu.kotatsu.core.ui.compose.SwitchRow
import org.koitharu.kotatsu.scrobbling.discord.ui.DiscordAuthActivity
import org.koitharu.kotatsu.settings.compose.SettingsGroup
import org.koitharu.kotatsu.settings.compose.SettingsPageFragment
import org.koitharu.kotatsu.settings.compose.setting

@AndroidEntryPoint
class DiscordSettingsFragment : SettingsPageFragment(R.string.discord) {

	private val viewModel by viewModels<DiscordSettingsViewModel>()

	@Composable
	override fun ColumnScope.Page() {
		val isEnabled = settingOf(AppSettings.KEY_DISCORD_RPC) { isDiscordRpcEnabled }
		val isSkipNsfw = settingOf(AppSettings.KEY_DISCORD_RPC_SKIP_NSFW) { isDiscordRpcSkipNsfw }
		val tokenState by viewModel.tokenState.collectAsStateWithLifecycle()
		SettingsGroup(null) {
			row { corners ->
				SwitchRow(
					title = stringResource(R.string.discord_rpc),
					isChecked = isEnabled,
					corners = corners,
					onChange = { prefs.edit().putBoolean(AppSettings.KEY_DISCORD_RPC, it).apply() },
					modifier = Modifier.setting(AppSettings.KEY_DISCORD_RPC),
					color = MaterialTheme.colorScheme.surfaceContainerLow,
				)
			}
			row { corners -> TokenRow(tokenState.first, isEnabled, corners) }
			row { corners ->
				SwitchRow(
					title = stringResource(R.string.disable_nsfw),
					isChecked = isSkipNsfw,
					corners = corners,
					onChange = { prefs.edit().putBoolean(AppSettings.KEY_DISCORD_RPC_SKIP_NSFW, it).apply() },
					modifier = Modifier.setting(AppSettings.KEY_DISCORD_RPC_SKIP_NSFW),
					support = stringResource(R.string.rpc_skip_nsfw_summary),
					isEnabled = isEnabled,
					color = MaterialTheme.colorScheme.surfaceContainerLow,
				)
			}
		}
	}

	@Composable
	private fun TokenRow(state: TokenState, isEnabled: Boolean, corners: Corners) {
		var isOpen by rememberSaveable { mutableStateOf(false) }
		val notice = discordTokenNotice(state)
		ActionRow(
			title = stringResource(R.string.discord_token),
			corners = corners,
			onClick = { if (isEnabled) isOpen = true },
			modifier = Modifier
				.setting(AppSettings.KEY_DISCORD_TOKEN)
				.alpha(if (isEnabled) 1f else DISABLED_ALPHA)
				.semantics { if (!isEnabled) disabled() },
			// Only invalid_token has a placeholder, and it gets the mask, never the token
			support = stringResource(notice.textId, stringResource(R.string.discord_token_mask)),
			color = MaterialTheme.colorScheme.surfaceContainerLow,
			leading = if (notice.isWarning) {
				{ Icon(painterResource(R.drawable.ic_alert_outline), contentDescription = null) }
			} else {
				null
			},
		)
		if (isOpen && isEnabled) {
			TokenDialog(onDismiss = { isOpen = false })
		}
	}

	@Composable
	private fun TokenDialog(onDismiss: () -> Unit) {
		// Not saveable on purpose: the token must not reach the saved state
		var token by remember { mutableStateOf(settings.discordToken.orEmpty()) }
		AlertDialog(
			onDismissRequest = onDismiss,
			title = { Text(stringResource(R.string.discord_token)) },
			text = {
				Column(
					modifier = Modifier.verticalScroll(rememberScrollState()),
					verticalArrangement = Arrangement.spacedBy(12.dp),
				) {
					Text(stringResource(R.string.discord_token_description, stringResource(R.string.sign_in)))
					TextField(
						value = token,
						onValueChange = { token = it },
						placeholder = { Text(stringResource(R.string.discord_token_hint)) },
						singleLine = true,
						keyboardOptions = KeyboardOptions(
							keyboardType = KeyboardType.Password,
							autoCorrectEnabled = false,
						),
						visualTransformation = PasswordVisualTransformation(),
					)
				}
			},
			confirmButton = {
				TextButton(
					onClick = {
						settings.discordToken = token.trim()
						onDismiss()
					},
				) { Text(stringResource(android.R.string.ok)) }
			},
			dismissButton = {
				Row {
					TextButton(
						onClick = {
							onDismiss()
							startActivity(Intent(requireContext(), DiscordAuthActivity::class.java))
						},
					) { Text(stringResource(R.string.sign_in)) }
					TextButton(onDismiss) { Text(stringResource(android.R.string.cancel)) }
				}
			},
		)
	}
}
