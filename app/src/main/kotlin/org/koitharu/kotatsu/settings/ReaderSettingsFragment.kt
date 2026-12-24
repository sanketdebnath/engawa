package org.koitharu.kotatsu.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.model.ZoomMode
import org.koitharu.kotatsu.core.prefs.AppSettings
import org.koitharu.kotatsu.core.prefs.ReaderAnimation
import org.koitharu.kotatsu.core.prefs.ReaderBackground
import org.koitharu.kotatsu.core.prefs.ReaderMode
import org.koitharu.kotatsu.core.ui.compose.SectionTitle
import org.koitharu.kotatsu.core.ui.compose.SegmentedRow
import org.koitharu.kotatsu.reader.ui.config.ReadModeRow
import org.koitharu.kotatsu.settings.appearance.SettingSwitch
import org.koitharu.kotatsu.settings.appearance.openSettingsSubPage
import org.koitharu.kotatsu.settings.compose.ChoiceRow
import org.koitharu.kotatsu.settings.compose.LinkRow
import org.koitharu.kotatsu.settings.compose.MultiChoiceRow
import org.koitharu.kotatsu.settings.compose.SettingsGroup
import org.koitharu.kotatsu.settings.compose.SettingsPageFragment
import org.koitharu.kotatsu.settings.compose.setting
import org.koitharu.kotatsu.settings.reader.ReaderControlsSettingsFragment
import org.koitharu.kotatsu.settings.reader.ReaderMoreSettingsFragment
import org.koitharu.kotatsu.settings.reader.ReaderScreenSettingsFragment

@AndroidEntryPoint
class ReaderSettingsFragment : SettingsPageFragment(R.string.reader_settings) {

	@Composable
	override fun ColumnScope.Page() {
		val mode = settingOf(AppSettings.KEY_READER_MODE) { defaultReaderMode }
		Column(Modifier.setting(AppSettings.KEY_READER_MODE), verticalArrangement = Arrangement.spacedBy(10.dp)) {
			SectionTitle(stringResource(R.string.default_mode))
			ReadModeRow(mode, onSelect = { prefs.edit { putString(AppSettings.KEY_READER_MODE, it.name) } })
		}
		PageSizeChoice()
		AnimationChoice()
		PageGroup(mode)
		SettingsGroup(stringResource(R.string.more)) {
			row { corners ->
				LinkRow(
					title = stringResource(R.string.settings_reader_controls),
					corners = corners,
					onClick = { openSettingsSubPage(ReaderControlsSettingsFragment::class.java) },
					support = stringResource(R.string.settings_reader_controls_text),
				)
			}
			row { corners ->
				LinkRow(
					title = stringResource(R.string.settings_reader_screen),
					corners = corners,
					onClick = { openSettingsSubPage(ReaderScreenSettingsFragment::class.java) },
					support = stringResource(R.string.settings_reader_screen_text),
				)
			}
			row { corners ->
				LinkRow(
					title = stringResource(R.string.settings_reader_more),
					corners = corners,
					onClick = { openSettingsSubPage(ReaderMoreSettingsFragment::class.java) },
					support = stringResource(R.string.settings_reader_more_text),
				)
			}
		}
	}

	@Composable
	private fun PageSizeChoice() {
		val zoomMode = settingOf(AppSettings.KEY_ZOOM_MODE) { zoomMode }
		val names = stringArrayResource(R.array.zoom_modes)
		Column(Modifier.setting(AppSettings.KEY_ZOOM_MODE), verticalArrangement = Arrangement.spacedBy(10.dp)) {
			SectionTitle(stringResource(R.string.scale_mode))
			SegmentedRow(
				items = ZoomMode.entries,
				isSelected = { it == zoomMode },
				nameOf = { names[it.ordinal] },
				onClick = { prefs.edit { putString(AppSettings.KEY_ZOOM_MODE, it.name) } },
			)
		}
	}

	@Composable
	private fun AnimationChoice() {
		val animation = settingOf(AppSettings.KEY_READER_ANIMATION) { readerAnimation }
		val names = stringArrayResource(R.array.reader_animation)
		Column(
			Modifier.setting(AppSettings.KEY_READER_ANIMATION),
			verticalArrangement = Arrangement.spacedBy(10.dp),
		) {
			SectionTitle(stringResource(R.string.pages_animation))
			SegmentedRow(
				items = ReaderAnimation.entries,
				isSelected = { it == animation },
				nameOf = { names[it.ordinal] },
				onClick = { prefs.edit { putString(AppSettings.KEY_READER_ANIMATION, it.name) } },
			)
		}
	}

	@Composable
	private fun PageGroup(mode: ReaderMode) {
		val isDetected = settingOf(AppSettings.KEY_READER_MODE_DETECT) { isReaderModeDetectionEnabled }
		val background = settingOf(AppSettings.KEY_READER_BACKGROUND) { readerBackground }
		val isScreenOn = settingOf(AppSettings.KEY_READER_SCREEN_ON) { isReaderKeepScreenOn }
		val crop = settingOf(AppSettings.KEY_READER_CROP) {
			val stored = this@ReaderSettingsFragment.prefs.getStringSet(AppSettings.KEY_READER_CROP, null)
			// The set that the preferences hand out must not be kept or changed
			stored?.toSet().orEmpty()
		}
		val backgroundNames = stringArrayResource(R.array.reader_backgrounds)
		val cropNames = stringArrayResource(R.array.reader_crop)
		val cropValues = resources.getStringArray(R.array.values_reader_crop).toList()
		SettingsGroup(title = null) {
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_READER_MODE_DETECT,
					title = stringResource(R.string.detect_reader_mode),
					isChecked = isDetected,
					corners = corners,
					onChange = { prefs.edit { putBoolean(AppSettings.KEY_READER_MODE_DETECT, it) } },
					support = stringResource(R.string.detect_reader_mode_summary),
					isEnabled = mode != ReaderMode.WEBTOON,
				)
			}
			row { corners ->
				ChoiceRow(
					title = stringResource(R.string.background),
					items = ReaderBackground.entries,
					selected = background,
					nameOf = { backgroundNames[it.ordinal] },
					corners = corners,
					onSelect = { prefs.edit { putString(AppSettings.KEY_READER_BACKGROUND, it.name) } },
					modifier = Modifier.setting(AppSettings.KEY_READER_BACKGROUND),
				)
			}
			row { corners ->
				val disabled = stringResource(R.string.disabled)
				MultiChoiceRow(
					title = stringResource(R.string.crop_pages),
					items = cropValues,
					selected = crop,
					nameOf = { cropNames[cropValues.indexOf(it)] },
					corners = corners,
					onChange = { prefs.edit { putStringSet(AppSettings.KEY_READER_CROP, it) } },
					modifier = Modifier.setting(AppSettings.KEY_READER_CROP),
					support = if (crop.isEmpty()) disabled else null,
				)
			}
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_READER_SCREEN_ON,
					title = stringResource(R.string.keep_screen_on),
					isChecked = isScreenOn,
					corners = corners,
					onChange = { prefs.edit { putBoolean(AppSettings.KEY_READER_SCREEN_ON, it) } },
					support = stringResource(R.string.keep_screen_on_summary),
				)
			}
		}
	}
}
