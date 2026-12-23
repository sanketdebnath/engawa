package org.koitharu.kotatsu.settings.reader

import android.content.pm.ActivityInfo
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.prefs.AppSettings
import org.koitharu.kotatsu.settings.appearance.SettingSwitch
import org.koitharu.kotatsu.settings.compose.ChoiceRow
import org.koitharu.kotatsu.settings.compose.SettingsGroup
import org.koitharu.kotatsu.settings.compose.SettingsPageFragment
import org.koitharu.kotatsu.settings.compose.setting

// In the order of R.array.screen_orientations
private val Orientations = listOf(
	ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
	ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR,
	ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT,
	ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE,
)

@AndroidEntryPoint
class ReaderScreenSettingsFragment : SettingsPageFragment(R.string.settings_reader_screen) {

	@Composable
	override fun ColumnScope.Page() {
		val isFullscreen = settingOf(AppSettings.KEY_READER_FULLSCREEN) { isReaderFullscreenEnabled }
		val orientation = settingOf(AppSettings.KEY_READER_ORIENTATION) { readerScreenOrientation }
		val isScreenOn = settingOf(AppSettings.KEY_READER_SCREEN_ON) { isReaderKeepScreenOn }
		val hasBar = settingOf(AppSettings.KEY_READER_BAR) { isReaderBarEnabled }
		val isBarTransparent = settingOf(AppSettings.KEY_READER_BAR_TRANSPARENT) { isReaderBarTransparent }
		val hasChapterToast = settingOf(AppSettings.KEY_READER_CHAPTER_TOAST) { isReaderChapterToastEnabled }
		val hasPageNumbers = settingOf(AppSettings.KEY_PAGES_NUMBERS) { isPagesNumbersEnabled }
		val orientationNames = stringArrayResource(R.array.screen_orientations)
		SettingsGroup(title = null) {
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_READER_FULLSCREEN,
					title = stringResource(R.string.fullscreen_mode),
					isChecked = isFullscreen,
					corners = corners,
					onChange = { prefs.edit { putBoolean(AppSettings.KEY_READER_FULLSCREEN, it) } },
					support = stringResource(R.string.reader_fullscreen_summary),
				)
			}
			row { corners ->
				ChoiceRow(
					title = stringResource(R.string.screen_orientation),
					items = Orientations,
					selected = orientation,
					nameOf = { orientationNames.getOrElse(Orientations.indexOf(it)) { "" } },
					corners = corners,
					onSelect = { prefs.edit { putString(AppSettings.KEY_READER_ORIENTATION, it.toString()) } },
					modifier = Modifier.setting(AppSettings.KEY_READER_ORIENTATION),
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
		SettingsGroup(title = null) {
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_READER_BAR,
					title = stringResource(R.string.reader_info_bar),
					isChecked = hasBar,
					corners = corners,
					onChange = { prefs.edit { putBoolean(AppSettings.KEY_READER_BAR, it) } },
					support = stringResource(R.string.reader_info_bar_summary),
				)
			}
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_READER_BAR_TRANSPARENT,
					title = stringResource(R.string.reader_info_bar_transparent),
					isChecked = isBarTransparent,
					corners = corners,
					onChange = { prefs.edit { putBoolean(AppSettings.KEY_READER_BAR_TRANSPARENT, it) } },
					isEnabled = hasBar,
				)
			}
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_READER_CHAPTER_TOAST,
					title = stringResource(R.string.reader_chapter_toast),
					isChecked = hasChapterToast,
					corners = corners,
					onChange = { prefs.edit { putBoolean(AppSettings.KEY_READER_CHAPTER_TOAST, it) } },
					support = stringResource(R.string.reader_chapter_toast_summary),
				)
			}
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_PAGES_NUMBERS,
					title = stringResource(R.string.show_pages_numbers),
					isChecked = hasPageNumbers,
					corners = corners,
					onChange = { prefs.edit { putBoolean(AppSettings.KEY_PAGES_NUMBERS, it) } },
					support = stringResource(R.string.show_pages_numbers_summary),
				)
			}
		}
	}
}
