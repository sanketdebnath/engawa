package io.github.sanketdebnath.engawa.settings.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.os.AppShortcutManager
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.NavItem
import io.github.sanketdebnath.engawa.core.prefs.SearchSuggestionType
import io.github.sanketdebnath.engawa.core.prefs.title
import io.github.sanketdebnath.engawa.core.prefs.titleResId
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.main.ui.barIcon
import io.github.sanketdebnath.engawa.settings.appearance.SettingSwitch
import io.github.sanketdebnath.engawa.settings.compose.KeepTogether
import io.github.sanketdebnath.engawa.settings.compose.MultiChoiceRow
import io.github.sanketdebnath.engawa.settings.compose.SettingsGroup
import io.github.sanketdebnath.engawa.settings.compose.SettingsPageFragment
import io.github.sanketdebnath.engawa.settings.compose.setting
import javax.inject.Inject

/** The main screen: which sections its bar holds, and how it behaves. */
@AndroidEntryPoint
class NavConfigFragment : SettingsPageFragment(R.string.main_screen) {

	@Inject
	lateinit var appShortcutManager: AppShortcutManager

	private val viewModel by viewModels<NavConfigViewModel>()

	@Composable
	override fun ColumnScope.Page() {
		val items by viewModel.items.collectAsStateWithLifecycle()
		BarPreview(items)
		NavSections(items, viewModel, Modifier.setting(AppSettings.KEY_NAV_MAIN))
		KeepTogether {
			AvailableSections(items)
			// Only true while the bar leads to Explore
			if (NavItem.EXPLORE in items) {
				Text(
					text = stringResource(R.string.settings_explore_menu_note),
					modifier = Modifier.padding(horizontal = 4.dp),
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
		}
		BehaviourGroup()
	}

	/** The bar as it will look, with the first section open. It only shows, the rows below change it. */
	@Composable
	private fun BarPreview(items: List<NavItem>) {
		val colors = MaterialTheme.colorScheme
		Row(
			modifier = Modifier
				.fillMaxWidth()
				.background(colors.surfaceContainerLow, RoundedCornerShape(40.dp))
				.padding(horizontal = 14.dp, vertical = 26.dp)
				.clearAndSetSemantics {}
				.height(64.dp)
				.background(colors.surfaceContainerHigh, CircleShape)
				.padding(horizontal = 8.dp),
			horizontalArrangement = Arrangement.SpaceBetween,
			verticalAlignment = Alignment.CenterVertically,
		) {
			items.forEachIndexed { index, item ->
				val isOpen = index == 0
				Row(
					modifier = Modifier
						.height(48.dp)
						.widthIn(min = 48.dp)
						.background(if (isOpen) colors.secondaryContainer else Color.Transparent, CircleShape)
						.padding(horizontal = if (isOpen) 14.dp else 0.dp),
					horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
					verticalAlignment = Alignment.CenterVertically,
				) {
					SectionIcon(item.barIcon(isSelected = isOpen))
					if (isOpen) {
						Text(stringResource(item.title), style = MaterialTheme.typography.labelMedium, maxLines = 1)
					}
				}
			}
		}
	}

	@Composable
	private fun AvailableSections(items: List<NavItem>) {
		val available = NavItem.entries.filterNot { it in items }
		if (available.isEmpty()) {
			return
		}
		val canAdd = items.size < viewModel.maxCount
		SettingsGroup(stringResource(R.string.settings_not_in_bar)) {
			available.forEach { item ->
				row { corners ->
					ActionRow(
						title = stringResource(item.title),
						corners = corners,
						onClick = { viewModel.addItem(item) },
						color = MaterialTheme.colorScheme.surfaceContainerLow,
						support = if (canAdd) null else stringResource(R.string.items_limit_exceeded),
						leading = { SectionIcon(item.barIcon(isSelected = false)) },
						trailing = { if (canAdd) SectionIcon(R.drawable.ic_add, R.string.add) },
					)
				}
			}
		}
	}

	@Composable
	private fun BehaviourGroup() {
		val suggestions = settingOf(AppSettings.KEY_SEARCH_SUGGESTION_TYPES) { searchSuggestionTypes }
		val hasFab = settingOf(AppSettings.KEY_MAIN_FAB) { isMainFabEnabled }
		val hasLabels = settingOf(AppSettings.KEY_NAV_LABELS) { isNavLabelsVisible }
		val isPinned = settingOf(AppSettings.KEY_NAV_PINNED) { isNavBarPinned }
		val isExitConfirmed = settingOf(AppSettings.KEY_EXIT_CONFIRM) { isExitConfirmationEnabled }
		val hasShortcuts = settingOf(AppSettings.KEY_SHORTCUTS) { isDynamicShortcutsEnabled }
		val names = SearchSuggestionType.entries.associateWith { stringResource(it.titleResId) }
		SettingsGroup(stringResource(R.string.settings_behaviour)) {
			row { corners ->
				MultiChoiceRow(
					title = stringResource(R.string.search_suggestions),
					items = SearchSuggestionType.entries,
					selected = suggestions,
					nameOf = { names.getValue(it) },
					corners = corners,
					onChange = { types ->
						val values = types.mapTo(HashSet()) { it.name }
						prefs.edit { putStringSet(AppSettings.KEY_SEARCH_SUGGESTION_TYPES, values) }
					},
					modifier = Modifier.setting(AppSettings.KEY_SEARCH_SUGGESTION_TYPES),
				)
			}
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_MAIN_FAB,
					title = stringResource(R.string.main_screen_fab),
					isChecked = hasFab,
					corners = corners,
					onChange = { prefs.edit { putBoolean(AppSettings.KEY_MAIN_FAB, it) } },
					support = stringResource(R.string.main_screen_fab_summary),
				)
			}
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_NAV_LABELS,
					title = stringResource(R.string.show_labels_in_navbar),
					isChecked = hasLabels,
					corners = corners,
					onChange = { prefs.edit { putBoolean(AppSettings.KEY_NAV_LABELS, it) } },
				)
			}
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_NAV_PINNED,
					title = stringResource(R.string.pin_navigation_ui),
					isChecked = isPinned,
					corners = corners,
					onChange = { prefs.edit { putBoolean(AppSettings.KEY_NAV_PINNED, it) } },
					support = stringResource(R.string.pin_navigation_ui_summary),
				)
			}
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_EXIT_CONFIRM,
					title = stringResource(R.string.exit_confirmation),
					isChecked = isExitConfirmed,
					corners = corners,
					onChange = { prefs.edit { putBoolean(AppSettings.KEY_EXIT_CONFIRM, it) } },
				)
			}
			if (appShortcutManager.isDynamicShortcutsAvailable()) {
				row { corners ->
					SettingSwitch(
						key = AppSettings.KEY_SHORTCUTS,
						title = stringResource(R.string.history_shortcuts),
						isChecked = hasShortcuts,
						corners = corners,
						onChange = { prefs.edit { putBoolean(AppSettings.KEY_SHORTCUTS, it) } },
						support = stringResource(R.string.history_shortcuts_summary),
					)
				}
			}
		}
	}

	@Composable
	private fun SectionIcon(icon: Int, label: Int = 0) {
		Icon(painterResource(icon), contentDescription = if (label == 0) null else stringResource(label))
	}
}
