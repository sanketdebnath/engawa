package io.github.sanketdebnath.engawa.settings.appearance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.ProgressIndicatorMode
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.compose.SegmentedRow
import io.github.sanketdebnath.engawa.list.ui.config.ListLook
import io.github.sanketdebnath.engawa.settings.compose.ChoiceRow
import io.github.sanketdebnath.engawa.settings.compose.MultiChoiceRow
import io.github.sanketdebnath.engawa.settings.compose.SettingsGroup
import io.github.sanketdebnath.engawa.settings.compose.SettingsPageFragment
import io.github.sanketdebnath.engawa.settings.compose.SliderSettingRow
import io.github.sanketdebnath.engawa.settings.compose.setting
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource as sharedString

private const val GRID_SIZE_MIN = 50f
private const val GRID_SIZE_MAX = 150f

// Positions between the ends, one every 5 percent
private const val GRID_SIZE_STEPS = 19

@AndroidEntryPoint
class ListsSettingsFragment : SettingsPageFragment(R.string.settings_lists) {

	private val viewModel by viewModels<ListsPreviewViewModel>()

	@Composable
	override fun ColumnScope.Page() {
		val covers by viewModel.covers.collectAsStateWithLifecycle()
		if (covers.isNotEmpty()) {
			ListsPreview(covers)
		}
		ListModeChoice()
		val gridSize = settingOf(AppSettings.KEY_GRID_SIZE) { gridSize }
		val progress = settingOf(AppSettings.KEY_PROGRESS_INDICATORS) { progressIndicatorMode }
		val defaultBadges = resources.getStringArray(R.array.values_list_badges).toSet()
		val badges = settingOf(AppSettings.KEY_MANGA_LIST_BADGES) {
			val stored = this@ListsSettingsFragment.prefs.getStringSet(AppSettings.KEY_MANGA_LIST_BADGES, null)
			// The set that the preferences hand out must not be kept or changed
			stored?.toSet() ?: defaultBadges
		}
		val isQuickFilter = settingOf(AppSettings.KEY_QUICK_FILTER) { isQuickFilterEnabled }
		val progressNames = stringArrayResource(R.array.progress_indicators)
		val badgeNames = stringArrayResource(R.array.list_badges)
		val badgeValues = resources.getStringArray(R.array.values_list_badges).toList()
		SettingsGroup(title = null) {
			row { corners ->
				SliderSettingRow(
					title = stringResource(R.string.appearance_cover_size),
					value = gridSize.toFloat(),
					range = GRID_SIZE_MIN..GRID_SIZE_MAX,
					valueText = { stringResource(R.string.percent_string_pattern, it.roundToInt().toString()) },
					corners = corners,
					onSave = { settings.gridSize = it.roundToInt() },
					modifier = Modifier.setting(AppSettings.KEY_GRID_SIZE),
					steps = GRID_SIZE_STEPS,
				)
			}
			row { corners ->
				ChoiceRow(
					title = stringResource(R.string.show_reading_indicators),
					items = ProgressIndicatorMode.entries,
					selected = progress,
					nameOf = { progressNames[it.ordinal] },
					corners = corners,
					onSelect = { prefs.edit { putString(AppSettings.KEY_PROGRESS_INDICATORS, it.name) } },
					modifier = Modifier.setting(AppSettings.KEY_PROGRESS_INDICATORS),
				)
			}
			row { corners ->
				MultiChoiceRow(
					title = stringResource(R.string.badges_in_lists),
					items = badgeValues,
					selected = badges,
					nameOf = { badgeNames[badgeValues.indexOf(it)] },
					corners = corners,
					onChange = { prefs.edit { putStringSet(AppSettings.KEY_MANGA_LIST_BADGES, it) } },
					modifier = Modifier.setting(AppSettings.KEY_MANGA_LIST_BADGES),
				)
			}
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_QUICK_FILTER,
					title = stringResource(R.string.show_quick_filters),
					isChecked = isQuickFilter,
					corners = corners,
					onChange = { prefs.edit { putBoolean(AppSettings.KEY_QUICK_FILTER, it) } },
				)
			}
		}
	}

	@Composable
	private fun ListModeChoice() {
		val listMode = settingOf(AppSettings.KEY_LIST_MODE) { listMode }
		val isGrid = settingOf(AppSettings.KEY_LIBRARY_GRID) { isLibraryGrid }
		val look = if (isGrid) ListLook.entries.first { it.mode == listMode } else ListLook.DECK
		Column(Modifier.setting(AppSettings.KEY_LIST_MODE), verticalArrangement = Arrangement.spacedBy(10.dp)) {
			SectionTitle(stringResource(R.string.list_mode))
			SegmentedRow(
				items = ListLook.entries,
				isSelected = { it == look },
				nameOf = { sharedString(it.title) },
				onClick = {
					// The deck keeps the list mode, for the lists that have no deck
					settings.isLibraryGrid = it != ListLook.DECK
					it.mode?.let { mode -> settings.listMode = mode }
				},
				iconOf = {
					val icon = when (it) {
						ListLook.DECK -> R.drawable.ic_deck
						ListLook.GRID -> R.drawable.ic_grid
						ListLook.LIST -> R.drawable.ic_list
						ListLook.DETAILS -> R.drawable.ic_list_detailed
					}
					painterResource(icon)
				},
			)
		}
	}
}
