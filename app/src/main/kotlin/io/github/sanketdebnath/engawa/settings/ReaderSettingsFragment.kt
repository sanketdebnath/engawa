package io.github.sanketdebnath.engawa.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.ZoomMode
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.ReaderAnimation
import io.github.sanketdebnath.engawa.core.prefs.ReaderBackground
import io.github.sanketdebnath.engawa.core.prefs.ReaderMode
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.compose.SegmentedRow
import io.github.sanketdebnath.engawa.reader.ui.config.ReadModeRow
import io.github.sanketdebnath.engawa.settings.appearance.SettingSwitch
import io.github.sanketdebnath.engawa.settings.appearance.openSettingsSubPage
import io.github.sanketdebnath.engawa.settings.compose.LinkRow
import io.github.sanketdebnath.engawa.settings.compose.MultiChoiceRow
import io.github.sanketdebnath.engawa.settings.compose.SettingsGroup
import io.github.sanketdebnath.engawa.settings.compose.SettingsPageFragment
import io.github.sanketdebnath.engawa.settings.compose.setting
import io.github.sanketdebnath.engawa.settings.reader.ReaderControlsSettingsFragment
import io.github.sanketdebnath.engawa.settings.reader.ReaderMoreSettingsFragment
import io.github.sanketdebnath.engawa.settings.reader.ReaderPreview
import io.github.sanketdebnath.engawa.settings.reader.ReaderPreviewViewModel
import io.github.sanketdebnath.engawa.settings.reader.ReaderScreenSettingsFragment

@AndroidEntryPoint
class ReaderSettingsFragment : SettingsPageFragment(R.string.settings_tile_reader) {

	private val viewModel by viewModels<ReaderPreviewViewModel>()

	@Composable
	override fun ColumnScope.Page() {
		val mode = settingOf(AppSettings.KEY_READER_MODE) { defaultReaderMode }
		val zoomMode = settingOf(AppSettings.KEY_ZOOM_MODE) { zoomMode }
		val background = settingOf(AppSettings.KEY_READER_BACKGROUND) { readerBackground }
		val lastRead by viewModel.lastRead.collectAsStateWithLifecycle()
		lastRead?.let { ReaderPreview(it, mode, zoomMode, background) }
		Column(Modifier.setting(AppSettings.KEY_READER_MODE), verticalArrangement = Arrangement.spacedBy(10.dp)) {
			SectionTitle(stringResource(R.string.default_mode))
			ReadModeRow(mode, onSelect = { prefs.edit { putString(AppSettings.KEY_READER_MODE, it.name) } })
		}
		PageSizeChoice(zoomMode)
		BackgroundChoice(background)
		AnimationChoice()
		PageGroup(mode)
		MoreGroup()
	}

	@Composable
	private fun PageSizeChoice(selected: ZoomMode) {
		Choices(
			key = AppSettings.KEY_ZOOM_MODE,
			title = stringResource(R.string.scale_mode),
			items = listOf(ZoomMode.FIT_CENTER, ZoomMode.FIT_WIDTH, ZoomMode.FIT_HEIGHT, ZoomMode.KEEP_START),
			selected = selected,
			nameOf = {
				stringResource(
					when (it) {
						ZoomMode.FIT_CENTER -> R.string.reader_zoom_fit
						ZoomMode.FIT_WIDTH -> R.string.reader_zoom_width
						ZoomMode.FIT_HEIGHT -> R.string.reader_zoom_height
						ZoomMode.KEEP_START -> R.string.reader_zoom_zoomed
					},
				)
			},
			onSelect = { prefs.edit { putString(AppSettings.KEY_ZOOM_MODE, it.name) } },
		)
	}

	@Composable
	private fun BackgroundChoice(selected: ReaderBackground) {
		Choices(
			key = AppSettings.KEY_READER_BACKGROUND,
			title = stringResource(R.string.background),
			items = listOf(
				ReaderBackground.DEFAULT,
				ReaderBackground.BLACK,
				ReaderBackground.WHITE,
				ReaderBackground.LIGHT,
				ReaderBackground.DARK,
			),
			selected = selected,
			nameOf = {
				stringResource(
					when (it) {
						ReaderBackground.DEFAULT -> R.string.reader_behind_theme
						ReaderBackground.BLACK -> R.string.color_black
						ReaderBackground.WHITE -> R.string.color_white
						ReaderBackground.LIGHT -> R.string.color_light
						ReaderBackground.DARK -> R.string.color_dark
					},
				)
			},
			onSelect = { prefs.edit { putString(AppSettings.KEY_READER_BACKGROUND, it.name) } },
		)
	}

	@Composable
	private fun AnimationChoice() {
		val animation = settingOf(AppSettings.KEY_READER_ANIMATION) { readerAnimation }
		Choices(
			key = AppSettings.KEY_READER_ANIMATION,
			title = stringResource(R.string.pages_animation),
			items = listOf(ReaderAnimation.DEFAULT, ReaderAnimation.NONE, ReaderAnimation.ADVANCED),
			selected = animation,
			nameOf = {
				stringResource(
					when (it) {
						ReaderAnimation.DEFAULT -> R.string.reader_turn_slide
						ReaderAnimation.NONE -> R.string.none
						ReaderAnimation.ADVANCED -> R.string.reader_turn_cover
					},
				)
			},
			onSelect = { prefs.edit { putString(AppSettings.KEY_READER_ANIMATION, it.name) } },
		)
	}

	@Composable
	private fun <T> Choices(
		key: String,
		title: String,
		items: List<T>,
		selected: T,
		nameOf: @Composable (T) -> String,
		onSelect: (T) -> Unit,
	) {
		Column(Modifier.setting(key), verticalArrangement = Arrangement.spacedBy(10.dp)) {
			SectionTitle(title)
			SegmentedRow(items = items, isSelected = { it == selected }, nameOf = nameOf, onClick = onSelect)
		}
	}

	@Composable
	private fun PageGroup(mode: ReaderMode) {
		val isDetected = settingOf(AppSettings.KEY_READER_MODE_DETECT) { isReaderModeDetectionEnabled }
		val isScreenOn = settingOf(AppSettings.KEY_READER_SCREEN_ON) { isReaderKeepScreenOn }
		val crop = settingOf(AppSettings.KEY_READER_CROP) {
			val stored = this@ReaderSettingsFragment.prefs.getStringSet(AppSettings.KEY_READER_CROP, null)
			// The set that the preferences hand out must not be kept or changed
			stored?.toSet().orEmpty()
		}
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
				val off = stringResource(R.string.reader_trim_off)
				MultiChoiceRow(
					title = stringResource(R.string.crop_pages),
					items = cropValues,
					selected = crop,
					nameOf = { cropNames[cropValues.indexOf(it)] },
					corners = corners,
					onChange = { prefs.edit { putStringSet(AppSettings.KEY_READER_CROP, it) } },
					modifier = Modifier.setting(AppSettings.KEY_READER_CROP),
					support = if (crop.isEmpty()) off else null,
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

	@Composable
	private fun MoreGroup() {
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
}
