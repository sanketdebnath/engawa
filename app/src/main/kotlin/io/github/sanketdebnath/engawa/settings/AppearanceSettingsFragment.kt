package io.github.sanketdebnath.engawa.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.appLocales
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.compose.SegmentedRow
import io.github.sanketdebnath.engawa.core.ui.util.ActivityRecreationHandle
import io.github.sanketdebnath.engawa.core.util.ext.postDelayed
import io.github.sanketdebnath.engawa.core.util.ext.printStackTraceDebug
import io.github.sanketdebnath.engawa.settings.appearance.LanguageDialog
import io.github.sanketdebnath.engawa.settings.appearance.ListsSettingsFragment
import io.github.sanketdebnath.engawa.settings.appearance.PrivacySettingsFragment
import io.github.sanketdebnath.engawa.settings.appearance.SettingSwitch
import io.github.sanketdebnath.engawa.settings.appearance.ThemePreview
import io.github.sanketdebnath.engawa.settings.appearance.openSettingsSubPage
import io.github.sanketdebnath.engawa.settings.appearance.ownName
import io.github.sanketdebnath.engawa.settings.compose.ChoiceRow
import io.github.sanketdebnath.engawa.settings.compose.DisabledRow
import io.github.sanketdebnath.engawa.settings.compose.LinkRow
import io.github.sanketdebnath.engawa.settings.compose.SettingsGroup
import io.github.sanketdebnath.engawa.settings.compose.SettingsPageFragment
import io.github.sanketdebnath.engawa.settings.compose.setting
import io.github.sanketdebnath.engawa.settings.nav.NavConfigFragment
import io.github.sanketdebnath.engawa.settings.reader.ReaderPreviewViewModel
import javax.inject.Inject

@AndroidEntryPoint
class AppearanceSettingsFragment : SettingsPageFragment(R.string.appearance) {

	@Inject
	lateinit var activityRecreationHandle: ActivityRecreationHandle

	private val previewViewModel by viewModels<ReaderPreviewViewModel>()

	@Composable
	override fun ColumnScope.Page() {
		val lastRead by previewViewModel.lastRead.collectAsStateWithLifecycle()
		val isAmoled = settingOf(AppSettings.KEY_THEME_AMOLED) { isAmoledTheme }
		ThemePreview(lastRead, isAmoled)
		ThemeChoice()
		GeneralGroup()
		SettingsGroup(stringResource(R.string.more)) {
			row { corners ->
				LinkRow(
					title = stringResource(R.string.settings_lists),
					corners = corners,
					onClick = { openSettingsSubPage(ListsSettingsFragment::class.java) },
					support = stringResource(R.string.settings_lists_text),
				)
			}
			row { corners ->
				LinkRow(
					title = stringResource(R.string.main_screen),
					corners = corners,
					onClick = { openSettingsSubPage(NavConfigFragment::class.java) },
					support = stringResource(R.string.settings_main_screen_text),
				)
			}
			row { corners ->
				LinkRow(
					title = stringResource(R.string.privacy),
					corners = corners,
					onClick = { openSettingsSubPage(PrivacySettingsFragment::class.java) },
					support = stringResource(R.string.protect_application),
				)
			}
		}
		DetailsGroup()
	}

	@Composable
	private fun ThemeChoice() {
		val theme = settingOf(AppSettings.KEY_THEME) { theme }
		val values = resources.getStringArray(R.array.values_theme)
		val names = stringArrayResource(R.array.themes)
		Column(Modifier.setting(AppSettings.KEY_THEME), verticalArrangement = Arrangement.spacedBy(10.dp)) {
			SectionTitle(stringResource(R.string.theme))
			SegmentedRow(
				items = values.indices.toList(),
				isSelected = { values[it] == theme.toString() },
				nameOf = { names[it] },
				onClick = {
					prefs.edit { putString(AppSettings.KEY_THEME, values[it]) }
					AppCompatDelegate.setDefaultNightMode(settings.theme)
				},
			)
		}
	}

	@Composable
	private fun GeneralGroup() {
		val isAmoled = settingOf(AppSettings.KEY_THEME_AMOLED) { isAmoledTheme }
		val isGlass = settingOf(AppSettings.KEY_GLASS) { isGlassEnabled }
		SettingsGroup(title = null) {
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_THEME_AMOLED,
					title = stringResource(R.string.black_dark_theme),
					isChecked = isAmoled,
					corners = corners,
					onChange = {
						prefs.edit { putBoolean(AppSettings.KEY_THEME_AMOLED, it) }
						postRestart()
					},
					support = stringResource(R.string.black_dark_theme_summary),
				)
			}
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_GLASS,
					title = stringResource(R.string.glass),
					isChecked = isGlass,
					corners = corners,
					onChange = { prefs.edit { putBoolean(AppSettings.KEY_GLASS, it) } },
					support = stringResource(R.string.glass_summary),
				)
			}
			row { corners -> LanguageRow(corners) }
		}
	}

	@Composable
	private fun LanguageRow(corners: Corners) {
		val selected = settingOf(AppSettings.KEY_APP_LOCALE) { appLocales.toLanguageTags() }
		var isDialogOpen by rememberSaveable { mutableStateOf(false) }
		val locale = AppCompatDelegate.getApplicationLocales().get(0)
		ActionRow(
			title = stringResource(R.string.language),
			corners = corners,
			onClick = { if (!openSystemLanguageSettings()) isDialogOpen = true },
			modifier = Modifier.setting(AppSettings.KEY_APP_LOCALE),
			support = locale?.ownName() ?: stringResource(R.string.follow_system),
			color = MaterialTheme.colorScheme.surfaceContainerLow,
		)
		if (isDialogOpen) {
			LanguageDialog(
				selected = selected,
				onSelect = {
					isDialogOpen = false
					prefs.edit { putString(AppSettings.KEY_APP_LOCALE, it) }
					AppCompatDelegate.setApplicationLocales(settings.appLocales)
				},
				onDismiss = { isDialogOpen = false },
			)
		}
	}

	@Composable
	private fun DetailsGroup() {
		val isCollapsed = settingOf(AppSettings.KEY_COLLAPSE_DESCRIPTION) { !isDescriptionExpanded }
		val isPagesTab = settingOf(AppSettings.KEY_PAGES_TAB) { isPagesTabEnabled }
		val detailsTab = settingOf(AppSettings.KEY_DETAILS_TAB) {
			this@AppearanceSettingsFragment.prefs.getString(AppSettings.KEY_DETAILS_TAB, null) ?: "-1"
		}
		val values = resources.getStringArray(R.array.details_tabs_values).toList()
		val names = stringArrayResource(R.array.details_tabs)
		SettingsGroup(stringResource(R.string.appearance_details_page)) {
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_COLLAPSE_DESCRIPTION,
					title = stringResource(R.string.collapse_long_description),
					isChecked = isCollapsed,
					corners = corners,
					onChange = { prefs.edit { putBoolean(AppSettings.KEY_COLLAPSE_DESCRIPTION, it) } },
				)
			}
			row { corners ->
				SettingSwitch(
					key = AppSettings.KEY_PAGES_TAB,
					title = stringResource(R.string.show_pages_thumbs),
					isChecked = isPagesTab,
					corners = corners,
					onChange = { prefs.edit { putBoolean(AppSettings.KEY_PAGES_TAB, it) } },
				)
			}
			row { corners ->
				val title = stringResource(R.string.default_tab)
				val current = names.getOrNull(values.indexOf(detailsTab)).orEmpty()
				if (isPagesTab) {
					ChoiceRow(
						title = title,
						items = values,
						selected = detailsTab,
						nameOf = { names[values.indexOf(it)] },
						corners = corners,
						onSelect = { prefs.edit { putString(AppSettings.KEY_DETAILS_TAB, it) } },
						modifier = Modifier.setting(AppSettings.KEY_DETAILS_TAB),
						support = current,
					)
				} else {
					DisabledRow(title, current, corners, Modifier.setting(AppSettings.KEY_DETAILS_TAB))
				}
			}
		}
	}

	/** @return false when the phone has no page for the language of one app */
	private fun openSystemLanguageSettings(): Boolean {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
			return false
		}
		val uri = Uri.fromParts("package", requireContext().packageName, null)
		return try {
			startActivity(Intent(Settings.ACTION_APP_LOCALE_SETTINGS, uri))
			true
		} catch (e: ActivityNotFoundException) {
			e.printStackTraceDebug()
			false
		}
	}

	private fun postRestart() {
		viewLifecycleOwner.lifecycle.postDelayed(400) {
			activityRecreationHandle.recreateAll()
		}
	}
}
