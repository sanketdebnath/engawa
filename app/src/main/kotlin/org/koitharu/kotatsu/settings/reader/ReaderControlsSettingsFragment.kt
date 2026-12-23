package org.koitharu.kotatsu.settings.reader

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.nav.router
import org.koitharu.kotatsu.core.prefs.AppSettings
import org.koitharu.kotatsu.core.prefs.ReaderControl
import org.koitharu.kotatsu.settings.appearance.SettingSwitch
import org.koitharu.kotatsu.settings.compose.LinkRow
import org.koitharu.kotatsu.settings.compose.MultiChoiceRow
import org.koitharu.kotatsu.settings.compose.SettingsGroup
import org.koitharu.kotatsu.settings.compose.SettingsPageFragment
import org.koitharu.kotatsu.settings.compose.setting

@AndroidEntryPoint
class ReaderControlsSettingsFragment : SettingsPageFragment(R.string.settings_reader_controls) {

	@Composable
	override fun ColumnScope.Page() {
		val controls = settingOf(AppSettings.KEY_READER_CONTROLS) { readerControls }
		val controlNames = stringArrayResource(R.array.reader_controls)
		val hasVolumeButtons = settingOf(AppSettings.KEY_READER_VOLUME_BUTTONS) { isReaderVolumeButtonsEnabled }
		val isInverted = settingOf(AppSettings.KEY_READER_NAVIGATION_INVERTED) { isReaderNavigationInverted }
		val isAlwaysLtr = settingOf(AppSettings.KEY_READER_CONTROL_LTR) { isReaderControlAlwaysLTR }
		val hasZoomButtons = settingOf(AppSettings.KEY_READER_ZOOM_BUTTONS) { isReaderZoomButtonsEnabled }
		SettingsGroup(title = null) {
			row { corners ->
				LinkRow(
					title = stringResource(R.string.reader_actions),
					corners = corners,
					onClick = { router.openReaderTapGridSettings() },
					modifier = Modifier.setting(AppSettings.KEY_READER_TAP_ACTIONS),
					support = stringResource(R.string.reader_actions_summary),
					icon = R.drawable.ic_tap,
				)
			}
		}
		SettingsGroup(title = null) {
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_READER_VOLUME_BUTTONS,
					title = stringResource(R.string.switch_pages_volume_buttons),
					isChecked = hasVolumeButtons,
					corners = corners,
					onChange = { prefs.edit { putBoolean(AppSettings.KEY_READER_VOLUME_BUTTONS, it) } },
					support = stringResource(R.string.switch_pages_volume_buttons_summary),
				)
			}
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_READER_NAVIGATION_INVERTED,
					title = stringResource(R.string.reader_navigation_inverted),
					isChecked = isInverted,
					corners = corners,
					onChange = { prefs.edit { putBoolean(AppSettings.KEY_READER_NAVIGATION_INVERTED, it) } },
					support = stringResource(R.string.reader_navigation_inverted_summary),
				)
			}
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_READER_CONTROL_LTR,
					title = stringResource(R.string.reader_control_ltr),
					isChecked = isAlwaysLtr,
					corners = corners,
					onChange = { prefs.edit { putBoolean(AppSettings.KEY_READER_CONTROL_LTR, it) } },
					support = stringResource(R.string.reader_control_ltr_summary),
				)
			}
			row { corners ->
				MultiChoiceRow(
					title = stringResource(R.string.reader_controls_in_bottom_bar),
					items = ReaderControl.entries,
					selected = controls,
					nameOf = { controlNames[it.ordinal] },
					corners = corners,
					onChange = { chosen ->
						val values = chosen.mapTo(HashSet()) { it.name }
						prefs.edit { putStringSet(AppSettings.KEY_READER_CONTROLS, values) }
					},
					modifier = Modifier.setting(AppSettings.KEY_READER_CONTROLS),
				)
			}
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_READER_ZOOM_BUTTONS,
					title = stringResource(R.string.reader_zoom_buttons),
					isChecked = hasZoomButtons,
					corners = corners,
					onChange = { prefs.edit { putBoolean(AppSettings.KEY_READER_ZOOM_BUTTONS, it) } },
					support = stringResource(R.string.reader_zoom_buttons_summary),
				)
			}
		}
	}
}
