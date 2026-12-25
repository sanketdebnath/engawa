package io.github.sanketdebnath.engawa.settings.reader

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
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.ReaderControl
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.settings.appearance.SettingSwitch
import io.github.sanketdebnath.engawa.settings.compose.MultiChoiceRow
import io.github.sanketdebnath.engawa.settings.compose.SettingsGroup
import io.github.sanketdebnath.engawa.settings.compose.SettingsPageFragment
import io.github.sanketdebnath.engawa.settings.compose.setting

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
		TapZonesCard()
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

	@Composable
	private fun TapZonesCard() {
		val colors = MaterialTheme.colorScheme
		PressableSurface(
			onClick = { router.openReaderTapGridSettings() },
			corners = Corners(34.dp),
			color = colors.surfaceContainerLow,
			contentColor = colors.onSurface,
			modifier = Modifier
				.setting(AppSettings.KEY_READER_TAP_ACTIONS)
				.fillMaxWidth(),
		) {
			Row(
				modifier = Modifier.padding(16.dp),
				horizontalArrangement = Arrangement.spacedBy(18.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				// A small picture of a page cut into zones: back, menu, forward
				Row(
					modifier = Modifier.size(96.dp, 140.dp),
					horizontalArrangement = Arrangement.spacedBy(3.dp),
				) {
					listOf(colors.onSurfaceVariant, colors.secondaryContainer, colors.onSurface).forEach { zone ->
						Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
							repeat(3) {
								Box(
									Modifier
										.fillMaxWidth()
										.weight(1f)
										.background(zone, RoundedCornerShape(8.dp)),
								)
							}
						}
					}
				}
				Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
					Text(stringResource(R.string.reader_actions), style = MaterialTheme.typography.titleMedium)
					Text(
						text = stringResource(R.string.reader_actions_summary),
						style = MaterialTheme.typography.bodyMedium,
						color = colors.onSurfaceVariant,
					)
				}
				Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null)
			}
		}
	}
}
