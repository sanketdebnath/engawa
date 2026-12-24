package org.koitharu.kotatsu.settings.discord

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import org.koitharu.kotatsu.core.ui.compose.DialogButton
import org.koitharu.kotatsu.core.ui.compose.EngawaDialog
import org.koitharu.kotatsu.core.ui.compose.SwitchRow
import org.koitharu.kotatsu.library.ui.Cover
import org.koitharu.kotatsu.scrobbling.discord.ui.DiscordAuthActivity
import org.koitharu.kotatsu.settings.DiscordBrandColor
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
		val preview by viewModel.preview.collectAsStateWithLifecycle()
		preview?.let { PreviewCard(it) }
		SettingsGroup(null) {
			row { corners ->
				SwitchRow(
					title = stringResource(R.string.discord_show_reading),
					isChecked = isEnabled,
					corners = corners,
					onChange = { prefs.edit().putBoolean(AppSettings.KEY_DISCORD_RPC, it).apply() },
					modifier = Modifier.setting(AppSettings.KEY_DISCORD_RPC),
					color = MaterialTheme.colorScheme.surfaceContainerLow,
				)
			}
			row { corners ->
				SwitchRow(
					title = stringResource(R.string.discord_hide_adult),
					isChecked = isSkipNsfw,
					corners = corners,
					onChange = { prefs.edit().putBoolean(AppSettings.KEY_DISCORD_RPC_SKIP_NSFW, it).apply() },
					modifier = Modifier.setting(AppSettings.KEY_DISCORD_RPC_SKIP_NSFW),
					isEnabled = isEnabled,
					color = MaterialTheme.colorScheme.surfaceContainerLow,
				)
			}
			row { corners -> TokenRow(tokenState.first, isEnabled, corners) }
		}
	}

	@Composable
	private fun PreviewCard(preview: PresencePreview) {
		Surface(
			modifier = Modifier.fillMaxWidth(),
			shape = RoundedCornerShape(38.dp),
			color = DiscordBrandColor,
			contentColor = Color.White,
		) {
			Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
				Text(stringResource(R.string.discord_friends_see), style = MaterialTheme.typography.titleSmall)
				Row(
					horizontalArrangement = Arrangement.spacedBy(16.dp),
					verticalAlignment = Alignment.CenterVertically,
				) {
					Cover(
						manga = preview.manga,
						coverUrl = preview.manga.coverUrl,
						modifier = Modifier
							.size(72.dp, 104.dp)
							.clip(RoundedCornerShape(18.dp)),
					)
					Column(Modifier.weight(1f)) {
						Text(
							text = stringResource(R.string.discord_watching, stringResource(R.string.app_name)),
							style = MaterialTheme.typography.titleMedium,
						)
						Text(preview.manga.title, style = MaterialTheme.typography.bodyMedium)
						if (preview.chapter != null) {
							Text(
								text = stringResource(R.string.chapter_d_of_d, preview.chapter, preview.chaptersTotal),
								style = MaterialTheme.typography.bodyMedium,
							)
						}
					}
				}
			}
		}
	}

	@Composable
	private fun TokenRow(state: TokenState, isEnabled: Boolean, corners: Corners) {
		var isOpen by rememberSaveable { mutableStateOf(false) }
		val notice = discordTokenNotice(state)
		ActionRow(
			title = stringResource(R.string.discord_account),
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
		EngawaDialog(
			title = stringResource(R.string.discord_token),
			onDismiss = onDismiss,
			buttons = {
				DialogButton(
					title = stringResource(R.string.sign_in),
					onClick = {
						onDismiss()
						startActivity(Intent(requireContext(), DiscordAuthActivity::class.java))
					},
				)
				DialogButton(stringResource(android.R.string.cancel), onClick = onDismiss)
				DialogButton(
					title = stringResource(android.R.string.ok),
					onClick = {
						settings.discordToken = token.trim()
						onDismiss()
					},
					isPrimary = true,
				)
			},
		) {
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
		}
	}
}
