package org.koitharu.kotatsu.settings.reader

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
import org.koitharu.kotatsu.settings.compose.DisabledRow
import org.koitharu.kotatsu.settings.compose.SettingsGroup
import org.koitharu.kotatsu.settings.compose.SettingsPageFragment
import org.koitharu.kotatsu.settings.compose.SliderSettingRow
import org.koitharu.kotatsu.settings.compose.setting
import kotlin.math.roundToInt

private const val ZOOM_OUT_MAX = 50f

// Positions between the ends, one every 10 percent
private const val ZOOM_OUT_STEPS = 4

// NetworkPolicy.NON_METERED, as the settings file stores it
private const val PRELOAD_DEFAULT = "2"

@AndroidEntryPoint
class ReaderMoreSettingsFragment : SettingsPageFragment(R.string.settings_reader_more) {

	@Composable
	override fun ColumnScope.Page() {
		WebtoonGroup()
		MemoryGroup()
	}

	@Composable
	private fun WebtoonGroup() {
		val isZoom = settingOf(AppSettings.KEY_WEBTOON_ZOOM) { isWebtoonZoomEnabled }
		val zoomOut = settingOf(AppSettings.KEY_WEBTOON_ZOOM_OUT) {
			this@ReaderMoreSettingsFragment.prefs.getInt(AppSettings.KEY_WEBTOON_ZOOM_OUT, 0)
		}
		val hasGaps = settingOf(AppSettings.KEY_WEBTOON_GAPS) { isWebtoonGapsEnabled }
		val hasPullGesture = settingOf(AppSettings.KEY_WEBTOON_PULL_GESTURE) { isWebtoonPullGestureEnabled }
		SettingsGroup(stringResource(R.string.webtoon)) {
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_WEBTOON_ZOOM,
					title = stringResource(R.string.webtoon_zoom),
					isChecked = isZoom,
					corners = corners,
					onChange = { prefs.edit { putBoolean(AppSettings.KEY_WEBTOON_ZOOM, it) } },
					support = stringResource(R.string.webtoon_zoom_summary),
				)
			}
			row { corners ->
				val title = stringResource(R.string.default_webtoon_zoom_out)
				if (isZoom) {
					SliderSettingRow(
						title = title,
						value = zoomOut.toFloat(),
						range = 0f..ZOOM_OUT_MAX,
						valueText = { stringResource(R.string.percent_string_pattern, it.roundToInt().toString()) },
						corners = corners,
						onSave = { prefs.edit { putInt(AppSettings.KEY_WEBTOON_ZOOM_OUT, it.roundToInt()) } },
						modifier = Modifier.setting(AppSettings.KEY_WEBTOON_ZOOM_OUT),
						steps = ZOOM_OUT_STEPS,
					)
				} else {
					DisabledRow(
						title = title,
						support = stringResource(R.string.percent_string_pattern, zoomOut.toString()),
						corners = corners,
						modifier = Modifier.setting(AppSettings.KEY_WEBTOON_ZOOM_OUT),
					)
				}
			}
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_WEBTOON_GAPS,
					title = stringResource(R.string.webtoon_gaps),
					isChecked = hasGaps,
					corners = corners,
					onChange = { settings.isWebtoonGapsEnabled = it },
					support = stringResource(R.string.webtoon_gaps_summary),
				)
			}
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_WEBTOON_PULL_GESTURE,
					title = stringResource(R.string.enable_pull_gesture_title),
					isChecked = hasPullGesture,
					corners = corners,
					onChange = { settings.isWebtoonPullGestureEnabled = it },
					support = stringResource(R.string.enable_pull_gesture_summary),
				)
			}
		}
	}

	@Composable
	private fun MemoryGroup() {
		val is32Bit = settingOf(AppSettings.KEY_32BIT_COLOR) { is32BitColorsEnabled }
		val isOptimized = settingOf(AppSettings.KEY_READER_OPTIMIZE) { isReaderOptimizationEnabled }
		val isNewEngine = settingOf(AppSettings.KEY_READER_NEW_ENGINE) { isNewReaderEngine }
		val isMultiTask =settingOf(AppSettings.KEY_READER_MULTITASK) { isReaderMultiTaskEnabled }
		val preload = settingOf(AppSettings.KEY_PAGES_PRELOAD) {
			this@ReaderMoreSettingsFragment.prefs.getString(AppSettings.KEY_PAGES_PRELOAD, null) ?: PRELOAD_DEFAULT
		}
		val policyNames = stringArrayResource(R.array.network_policy)
		val policyValues = resources.getStringArray(R.array.values_network_policy).toList()
		SettingsGroup(stringResource(R.string.settings_memory)) {
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_32BIT_COLOR,
					title = stringResource(R.string.enhanced_colors),
					isChecked = is32Bit,
					corners = corners,
					onChange = { prefs.edit { putBoolean(AppSettings.KEY_32BIT_COLOR, it) } },
					support = stringResource(R.string.enhanced_colors_summary),
				)
			}
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_READER_OPTIMIZE,
					title = stringResource(R.string.reader_optimize),
					isChecked = isOptimized,
					corners = corners,
					onChange = { prefs.edit { putBoolean(AppSettings.KEY_READER_OPTIMIZE, it) } },
					support = stringResource(R.string.reader_optimize_summary),
				)
			}
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_READER_NEW_ENGINE,
					title = stringResource(R.string.reader_new_engine),
					isChecked = isNewEngine,
					corners = corners,
					onChange = { prefs.edit { putBoolean(AppSettings.KEY_READER_NEW_ENGINE, it) } },
					support = stringResource(R.string.reader_new_engine_summary),
				)
			}
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_READER_MULTITASK,
					title = stringResource(R.string.reader_multitask),
					isChecked = isMultiTask,
					corners = corners,
					onChange = { prefs.edit { putBoolean(AppSettings.KEY_READER_MULTITASK, it) } },
					support = stringResource(R.string.reader_multitask_summary),
				)
			}
			row { corners ->
				ChoiceRow(
					title = stringResource(R.string.preload_pages),
					items = policyValues,
					selected = preload,
					nameOf = { policyNames.getOrElse(policyValues.indexOf(it)) { "" } },
					corners = corners,
					onSelect = { prefs.edit { putString(AppSettings.KEY_PAGES_PRELOAD, it) } },
					modifier = Modifier.setting(AppSettings.KEY_PAGES_PRELOAD),
				)
			}
		}
	}
}
