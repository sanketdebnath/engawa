package io.github.sanketdebnath.engawa.scrobbling.discord.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.SwitchRow
import io.github.sanketdebnath.engawa.settings.protect.SignInScreen

/** Says where the sign in happens before Discord's page is opened. */
@Composable
fun DiscordSignInIntro(
	isSkipNsfw: Boolean,
	isRpcEnabled: Boolean,
	onSkipNsfwChange: (Boolean) -> Unit,
	onBack: () -> Unit,
	onContinue: () -> Unit,
) {
	var isSkipChecked by remember { mutableStateOf(isSkipNsfw) }
	Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
		SignInScreen(
			icon = R.drawable.ic_discord,
			headline = stringResource(R.string.sign_in_discord_headline),
			intro = stringResource(R.string.discord_sign_in_intro),
			brand = Color(0xFF4A55B8),
			onBack = onBack,
			footer = {
				PrimaryButton(
					title = stringResource(R.string.discord_open),
					onClick = onContinue,
					modifier = Modifier.weight(1f),
				)
			},
		) {
			SwitchRow(
				title = stringResource(R.string.disable_nsfw),
				isChecked = isSkipChecked,
				corners = Corners(26.dp),
				onChange = {
					isSkipChecked = it
					onSkipNsfwChange(it)
				},
				support = stringResource(R.string.rpc_skip_nsfw_summary),
				isEnabled = isRpcEnabled,
			)
		}
	}
}
