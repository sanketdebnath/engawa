package io.github.sanketdebnath.engawa.settings.discord

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.DISABLED_ALPHA
import io.github.sanketdebnath.engawa.core.ui.compose.DialogButton
import io.github.sanketdebnath.engawa.core.ui.compose.EngawaDialog
import io.github.sanketdebnath.engawa.core.ui.compose.SwitchRow
import io.github.sanketdebnath.engawa.library.ui.Cover
import io.github.sanketdebnath.engawa.scrobbling.discord.ui.DiscordAuthActivity
import io.github.sanketdebnath.engawa.settings.DiscordBrandColor
import io.github.sanketdebnath.engawa.settings.compose.SettingsGroup
import io.github.sanketdebnath.engawa.settings.compose.SettingsPageFragment
import io.github.sanketdebnath.engawa.settings.compose.setting
import io.github.sanketdebnath.engawa.settings.protect.FormField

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
			row { corners -> AccountRow(tokenState.first, isEnabled, corners) }
			row { corners -> TokenRow(isEnabled, corners) }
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
	private fun AccountRow(state: TokenState, isEnabled: Boolean, corners: Corners) {
		val notice = discordTokenNotice(state)
		ActionRow(
			title = stringResource(R.string.discord_account),
			corners = corners,
			onClick = {
				if (isEnabled) {
					startActivity(Intent(requireContext(), DiscordAuthActivity::class.java))
				}
			},
			modifier = Modifier
				.setting(AppSettings.KEY_DISCORD_TOKEN)
				.enabledLook(isEnabled),
			// Only invalid_token has a placeholder, and it gets the mask, never the token
			support = stringResource(notice.textId, stringResource(R.string.discord_token_mask)),
			color = MaterialTheme.colorScheme.surfaceContainerLow,
			leading = if (notice.isWarning) {
				{ Icon(painterResource(R.drawable.ic_alert_outline), contentDescription = null) }
			} else {
				null
			},
		)
	}

	private fun Modifier.enabledLook(isEnabled: Boolean) = alpha(if (isEnabled) 1f else DISABLED_ALPHA)
		.semantics { if (!isEnabled) disabled() }

	/** For whoever has the key already, or cannot sign in through the page. */
	@Composable
	private fun TokenRow(isEnabled: Boolean, corners: Corners) {
		var isOpen by rememberSaveable { mutableStateOf(false) }
		ActionRow(
			title = stringResource(R.string.discord_enter_key),
			corners = corners,
			onClick = { if (isEnabled) isOpen = true },
			modifier = Modifier.enabledLook(isEnabled),
			color = MaterialTheme.colorScheme.surfaceContainerLow,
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
			title = stringResource(R.string.discord_enter_key),
			onDismiss = onDismiss,
			buttons = {
				DialogButton(stringResource(android.R.string.cancel), onClick = onDismiss)
				DialogButton(
					title = stringResource(R.string.save),
					onClick = {
						settings.discordToken = token.trim()
						onDismiss()
					},
					isPrimary = true,
				)
			},
		) {
			FormField(
				label = stringResource(R.string.discord_key),
				value = token,
				onValueChange = { token = it },
				support = stringResource(R.string.discord_key_hint),
				isSecret = true,
			)
		}
	}
}
