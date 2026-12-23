package org.koitharu.kotatsu.settings.appearance

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.prefs.AppSettings
import org.koitharu.kotatsu.core.prefs.ScreenshotsPolicy
import org.koitharu.kotatsu.core.ui.compose.PrimaryButton
import org.koitharu.kotatsu.core.ui.compose.TonalButton
import org.koitharu.kotatsu.settings.compose.ChoiceRow
import org.koitharu.kotatsu.settings.compose.LinkRow
import org.koitharu.kotatsu.settings.compose.SettingsGroup
import org.koitharu.kotatsu.settings.compose.SettingsPageFragment
import org.koitharu.kotatsu.settings.compose.setting
import org.koitharu.kotatsu.settings.protect.ProtectSetupActivity
import org.koitharu.kotatsu.settings.sources.SourcesSettingsFragment
import org.koitharu.kotatsu.settings.userdata.storage.DataCleanupSettingsFragment

@AndroidEntryPoint
class PrivacySettingsFragment : SettingsPageFragment(R.string.privacy) {

	@Composable
	override fun ColumnScope.Page() {
		AppLockCard()
		val policy = settingOf(AppSettings.KEY_SCREENSHOTS_POLICY) { screenshotsPolicy }
		val policyNames = stringArrayResource(R.array.screenshots_policy)
		SettingsGroup(title = null) {
			row { corners ->
				ChoiceRow(
					title = stringResource(R.string.screenshots_policy),
					items = ScreenshotsPolicy.entries,
					selected = policy,
					nameOf = { policyNames[it.ordinal] },
					corners = corners,
					onSelect = { prefs.edit { putString(AppSettings.KEY_SCREENSHOTS_POLICY, it.name) } },
					modifier = Modifier.setting(AppSettings.KEY_SCREENSHOTS_POLICY),
				)
			}
		}
		SettingsGroup(stringResource(R.string.settings_also_private)) {
			row { corners ->
				LinkRow(
					title = stringResource(R.string.incognito_for_nsfw),
					corners = corners,
					onClick = { openSettingsSubPage(SourcesSettingsFragment::class.java) },
				)
			}
			row { corners ->
				LinkRow(
					title = stringResource(R.string.clear_search_history),
					corners = corners,
					onClick = { openSettingsSubPage(DataCleanupSettingsFragment::class.java) },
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
			Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
				Row(
					horizontalArrangement = Arrangement.spacedBy(14.dp),
					verticalAlignment = Alignment.CenterVertically,
				) {
					Icon(painterResource(R.drawable.ic_lock), contentDescription = null)
					Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
						Text(
							text = stringResource(
								if (isLocked) R.string.settings_lock_on else R.string.settings_lock_off,
							),
							style = MaterialTheme.typography.titleSmall,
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
					PrimaryButton(
						title = stringResource(R.string.settings_set_password),
						onClick = { startActivity(Intent(requireContext(), ProtectSetupActivity::class.java)) },
						modifier = Modifier.fillMaxWidth(),
					)
				}
			}
		}
	}
}
