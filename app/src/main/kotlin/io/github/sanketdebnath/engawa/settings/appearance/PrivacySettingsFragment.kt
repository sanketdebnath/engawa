package io.github.sanketdebnath.engawa.settings.appearance

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.ScreenshotsPolicy
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.compose.SegmentedRow
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.settings.compose.LinkRow
import io.github.sanketdebnath.engawa.settings.compose.SettingsGroup
import io.github.sanketdebnath.engawa.settings.compose.SettingsPageFragment
import io.github.sanketdebnath.engawa.settings.compose.setting
import io.github.sanketdebnath.engawa.settings.protect.ProtectSetupActivity
import io.github.sanketdebnath.engawa.settings.sources.SourcesSettingsFragment
import io.github.sanketdebnath.engawa.settings.userdata.storage.DataCleanupSettingsFragment

@AndroidEntryPoint
class PrivacySettingsFragment : SettingsPageFragment(R.string.privacy) {

	private val viewModel by viewModels<PrivacyViewModel>()

	@Composable
	override fun ColumnScope.Page() {
		AppLockCard()
		ScreenshotsChoice()
		AlsoPrivateGroup()
	}

	@Composable
	private fun ScreenshotsChoice() {
		val policy = settingOf(AppSettings.KEY_SCREENSHOTS_POLICY) { screenshotsPolicy }
		val nameOf: @Composable (ScreenshotsPolicy) -> String = {
			stringResource(
				when (it) {
					ScreenshotsPolicy.ALLOW -> R.string.screenshots_allow
					ScreenshotsPolicy.BLOCK_NSFW -> R.string.privacy_screenshots_not_adult
					ScreenshotsPolicy.BLOCK_INCOGNITO -> R.string.privacy_screenshots_not_incognito
					ScreenshotsPolicy.BLOCK_ALL -> R.string.privacy_screenshots_never
				},
			)
		}
		val select: (ScreenshotsPolicy) -> Unit = {
			prefs.edit { putString(AppSettings.KEY_SCREENSHOTS_POLICY, it.name) }
		}
		Column(
			Modifier.setting(AppSettings.KEY_SCREENSHOTS_POLICY),
			verticalArrangement = Arrangement.spacedBy(10.dp),
		) {
			SectionTitle(stringResource(R.string.screenshots_policy))
			SegmentedRow(
				items = ScreenshotsPolicy.entries,
				isSelected = { it == policy },
				nameOf = nameOf,
				onClick = select,
			)
		}
	}

	@Composable
	private fun AlsoPrivateGroup() {
		val incognito = settingOf(AppSettings.KEY_INCOGNITO_NSFW) { incognitoModeForNsfw }
		val incognitoNames = stringArrayResource(R.array.incognito_nsfw_options)
		val searches by viewModel.searchCount.collectAsStateWithLifecycle()
		SettingsGroup(stringResource(R.string.settings_also_private)) {
			row { corners ->
				LinkRow(
					title = stringResource(R.string.privacy_incognito_nsfw),
					corners = corners,
					onClick = { openSettingsSubPage(SourcesSettingsFragment::class.java) },
					support = incognitoNames[incognito.ordinal],
				)
			}
			row { corners ->
				LinkRow(
					title = stringResource(R.string.clear_search_history),
					corners = corners,
					onClick = { openSettingsSubPage(DataCleanupSettingsFragment::class.java) },
					support = searches?.let { pluralStringResource(R.plurals.privacy_searches, it, it) },
				)
			}
		}
	}

	@Composable
	private fun AppLockCard() {
		val isLocked = settingOf(AppSettings.KEY_APP_PASSWORD) { !appPassword.isNullOrEmpty() }
		Surface(
			modifier = Modifier
				.setting(AppSettings.KEY_PROTECT_APP)
				.fillMaxWidth(),
			shape = RoundedCornerShape(32.dp),
			color = MaterialTheme.colorScheme.surfaceContainerLow,
		) {
			Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
				Row(
					horizontalArrangement = Arrangement.spacedBy(16.dp),
					verticalAlignment = Alignment.CenterVertically,
				) {
					Box(
						modifier = Modifier
							.size(72.dp)
							.background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(26.dp)),
						contentAlignment = Alignment.Center,
					) {
						val icon = if (isLocked) R.drawable.ic_lock else R.drawable.ic_lock_open
						Icon(painterResource(icon), contentDescription = null, Modifier.size(36.dp))
					}
					Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
						Text(
							text = stringResource(
								if (isLocked) R.string.settings_lock_on else R.string.settings_lock_off,
							),
							style = MaterialTheme.typography.titleMedium,
						)
						Text(
							text = stringResource(
								if (isLocked) R.string.settings_lock_on_text else R.string.settings_lock_off_text,
							),
							style = MaterialTheme.typography.bodyMedium,
							color = MaterialTheme.colorScheme.onSurfaceVariant,
						)
					}
				}
				if (isLocked) {
					TonalButton(
						title = stringResource(R.string.settings_turn_lock_off),
						onClick = { settings.appPassword = null },
						modifier = Modifier.fillMaxWidth(),
					)
				} else {
					TonalButton(
						title = stringResource(R.string.settings_set_password),
						onClick = { startActivity(Intent(requireContext(), ProtectSetupActivity::class.java)) },
						modifier = Modifier.fillMaxWidth(),
					)
				}
			}
		}
	}
}
