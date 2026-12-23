package org.koitharu.kotatsu.settings

import android.media.RingtoneManager
import android.net.Uri
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.prefs.AppSettings
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.SwitchRow
import org.koitharu.kotatsu.settings.compose.DisabledRow
import org.koitharu.kotatsu.settings.compose.LinkRow
import org.koitharu.kotatsu.settings.compose.SettingsGroup
import org.koitharu.kotatsu.settings.compose.SettingsPageFragment
import org.koitharu.kotatsu.settings.compose.setting
import org.koitharu.kotatsu.settings.utils.RingtonePickContract

@AndroidEntryPoint
class NotificationSettingsLegacyFragment : SettingsPageFragment(R.string.notifications) {

	private val ringtonePickContract = registerForActivityResult(
		RingtonePickContract(R.string.notification_sound),
	) { uri: Uri? ->
		settings.notificationSound = uri ?: return@registerForActivityResult
	}

	@Composable
	override fun ColumnScope.Page() {
		val isEnabled = settingOf(AppSettings.KEY_TRACKER_NOTIFICATIONS) { isTrackerNotificationsEnabled }
		val sound = settingOf(AppSettings.KEY_NOTIFICATIONS_SOUND) { notificationSound }
		val isVibrate = settingOf(AppSettings.KEY_NOTIFICATIONS_VIBRATE) { notificationVibrate }
		val isLight = settingOf(AppSettings.KEY_NOTIFICATIONS_LIGHT) { notificationLight }
		val context = LocalContext.current
		val silent = stringResource(R.string.silent)
		val soundName = remember(sound) { RingtoneManager.getRingtone(context, sound)?.getTitle(context) ?: silent }
		SettingsGroup(null) {
			row { corners -> Toggle(R.string.notifications_enable, AppSettings.KEY_TRACKER_NOTIFICATIONS, isEnabled, corners) }
		}
		SettingsGroup(null) {
			row { corners ->
				val modifier = Modifier.setting(AppSettings.KEY_NOTIFICATIONS_SOUND)
				val title = stringResource(R.string.notification_sound)
				if (isEnabled) {
					LinkRow(
						title = title,
						corners = corners,
						onClick = { ringtonePickContract.launch(settings.notificationSound) },
						modifier = modifier,
						support = soundName,
					)
				} else {
					DisabledRow(title, soundName, corners, modifier)
				}
			}
			row { corners ->
				Toggle(R.string.vibration, AppSettings.KEY_NOTIFICATIONS_VIBRATE, isVibrate, corners, isEnabled)
			}
			row { corners ->
				Toggle(R.string.light_indicator, AppSettings.KEY_NOTIFICATIONS_LIGHT, isLight, corners, isEnabled)
			}
		}
		if (!isEnabled) {
			Text(
				text = stringResource(R.string.show_notification_new_chapters_off),
				modifier = Modifier.setting(AppSettings.KEY_NOTIFICATIONS_INFO),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
	}

	@Composable
	private fun Toggle(title: Int, key: String, isChecked: Boolean, corners: Corners, isEnabled: Boolean = true) =
		SwitchRow(
			title = stringResource(title),
			isChecked = isChecked,
			corners = corners,
			onChange = { prefs.edit { putBoolean(key, it) } },
			modifier = Modifier.setting(key),
			isEnabled = isEnabled,
			color = MaterialTheme.colorScheme.surfaceContainerLow,
		)
}
