package org.koitharu.kotatsu.settings

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentFactory
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.preference.Preference
import androidx.preference.PreferenceManager
import androidx.preference.get
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.BuildConfig
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.nav.router
import org.koitharu.kotatsu.core.prefs.AppSettings
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.PressableSurface
import org.koitharu.kotatsu.settings.about.AboutSettingsFragment
import org.koitharu.kotatsu.settings.appearance.PrivacySettingsFragment
import org.koitharu.kotatsu.settings.compose.LinkRow
import org.koitharu.kotatsu.settings.compose.SettingsGroup
import org.koitharu.kotatsu.settings.compose.SettingsPageFragment
import org.koitharu.kotatsu.settings.search.SettingsSearchViewModel
import org.koitharu.kotatsu.settings.sources.SourcesSettingsFragment
import org.koitharu.kotatsu.settings.tracker.TrackerSettingsFragment
import org.koitharu.kotatsu.settings.userdata.BackupsSettingsFragment

private val TWO_COLUMNS_WIDTH = 300.dp

@AndroidEntryPoint
class RootSettingsFragment : SettingsPageFragment(R.string.settings) {

	private val viewModel: RootSettingsViewModel by viewModels()
	private val activityViewModel: SettingsSearchViewModel by activityViewModels()

	@Composable
	override fun ColumnScope.Page() {
		val enabledSources by viewModel.enabledSourcesCount.collectAsStateWithLifecycle()
		val totalSources = viewModel.totalSourcesCount
		val theme = settingOf(AppSettings.KEY_THEME) { theme }
		val readerMode = settingOf(AppSettings.KEY_READER_MODE) { defaultReaderMode }
		val zoomMode = settingOf(AppSettings.KEY_ZOOM_MODE) { zoomMode }
		val themeIndex = resources.getStringArray(R.array.values_theme).indexOf(theme.toString())
		val isLocked = settingOf(AppSettings.KEY_APP_PASSWORD) { !appPassword.isNullOrEmpty() }

		val pages = listOf(
			Entry(
				title = stringResource(R.string.reader_settings),
				icon = R.drawable.ic_book_page,
				support = stringArrayResource(R.array.reader_modes)[readerMode.ordinal] + ", " +
					stringArrayResource(R.array.zoom_modes)[zoomMode.ordinal],
			) { open(ReaderSettingsFragment::class.java) },
			Entry(
				title = stringResource(R.string.appearance),
				icon = R.drawable.ic_appearance,
				support = stringArrayResource(R.array.themes).getOrNull(themeIndex),
			) { open(AppearanceSettingsFragment::class.java) },
			Entry(
				title = stringResource(R.string.remote_sources),
				icon = R.drawable.ic_manga_source,
				support = if (enabledSources >= 0) {
					stringResource(R.string.enabled_d_of_d, enabledSources, totalSources)
				} else {
					pluralStringResource(R.plurals.items, totalSources, totalSources)
				},
			) { open(SourcesSettingsFragment::class.java) },
			Entry(
				title = stringResource(R.string.check_for_new_chapters),
				icon = R.drawable.ic_feed,
				support = summaryOf(R.string.track_sources, R.string.notifications_settings),
			) { open(TrackerSettingsFragment::class.java) },
			Entry(
				title = stringResource(R.string.downloads),
				icon = R.drawable.ic_download,
				support = summaryOf(R.string.manga_save_location, R.string.downloads_wifi_only),
			) { open(DownloadsSettingsFragment::class.java) },
			Entry(
				title = stringResource(R.string.storage_and_network),
				icon = R.drawable.ic_usage,
				support = summaryOf(R.string.storage_usage, R.string.proxy, R.string.prefetch_content),
			) { open(StorageAndNetworkSettingsFragment::class.java) },
			Entry(
				title = stringResource(R.string.services),
				icon = R.drawable.ic_services,
				support = summaryOf(R.string.suggestions, R.string.sync, R.string.tracking),
			) { open(ServicesSettingsFragment::class.java) },
			Entry(
				title = stringResource(R.string.backup_restore),
				icon = R.drawable.ic_backup_restore,
				support = summaryOf(R.string.create_or_restore_backup, R.string.periodic_backups),
			) { open(BackupsSettingsFragment::class.java) },
			Entry(
				title = stringResource(R.string.privacy),
				icon = R.drawable.ic_lock,
				support = stringResource(if (isLocked) R.string.settings_lock_on else R.string.settings_lock_off),
			) { open(PrivacySettingsFragment::class.java) },
			Entry(
				title = stringResource(R.string.statistics),
				icon = R.drawable.ic_timelapse,
			) { router.openStatistic() },
		)
		val other = listOf(
			Entry(stringResource(R.string.favourites_categories), R.drawable.ic_heart_outline) {
				router.openFavoriteCategories()
			},
			Entry(stringResource(R.string._import), R.drawable.ic_add) { router.showImportDialog() },
			Entry(
				title = stringResource(R.string.about),
				icon = R.drawable.ic_info_outline,
				support = stringResource(R.string.app_version, BuildConfig.VERSION_NAME),
			) { open(AboutSettingsFragment::class.java) },
		) + debugEntries()

		SearchButton()
		EntryGrid(pages)
		EntryGroup(other)
	}

	@Composable
	private fun EntryGrid(entries: List<Entry>) {
		BoxWithConstraints {
			// Half the width would break words in the narrow pane of a tablet, and with large letters
			val columns = if (maxWidth / LocalDensity.current.fontScale < TWO_COLUMNS_WIDTH) 1 else 2
			// Not a lazy grid: the page already scrolls
			Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
				entries.chunked(columns).forEach { row ->
					Row(
						modifier = Modifier.height(IntrinsicSize.Min),
						horizontalArrangement = Arrangement.spacedBy(8.dp),
					) {
						row.forEach { entry ->
							Tile(
								entry,
								Modifier
									.weight(1f)
									.fillMaxHeight(),
							)
						}
					}
				}
			}
		}
	}

	@Composable
	private fun Tile(entry: Entry, modifier: Modifier) {
		val colors = MaterialTheme.colorScheme
		PressableSurface(
			onClick = entry.onClick,
			corners = Corners(32.dp),
			color = colors.surfaceContainerLow,
			contentColor = colors.onSurface,
			modifier = modifier,
		) {
			Column(
				modifier = Modifier
					.heightIn(min = 168.dp)
					.padding(16.dp),
				verticalArrangement = Arrangement.SpaceBetween,
			) {
				Box(Modifier.height(70.dp), contentAlignment = Alignment.CenterStart) {
					if (entry.icon == R.drawable.ic_appearance) Swatches() else IconArt(entry.icon)
				}
				Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
					Text(entry.title, style = MaterialTheme.typography.titleMedium)
					if (entry.support != null) {
						Text(
							text = entry.support,
							style = MaterialTheme.typography.bodySmall,
							color = colors.onSurfaceVariant,
						)
					}
				}
			}
		}
	}

	@Composable
	private fun IconArt(icon: Int) {
		Box(
			modifier = Modifier
				.size(60.dp)
				.background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(22.dp)),
			contentAlignment = Alignment.Center,
		) {
			Icon(painterResource(icon), contentDescription = null, Modifier.size(30.dp))
		}
	}

	/** The palette, fanned like the covers elsewhere. */
	@Composable
	private fun Swatches() {
		val colors = MaterialTheme.colorScheme
		Row(horizontalArrangement = Arrangement.spacedBy((-22).dp)) {
			listOf(colors.primary, colors.onSurface, colors.surfaceContainerHighest).forEach { swatch ->
				Box(
					Modifier
						.size(52.dp, 70.dp)
						.background(colors.surfaceContainerLow, RoundedCornerShape(18.dp))
						.padding(4.dp)
						.background(swatch, RoundedCornerShape(14.dp)),
				)
			}
		}
	}

	@Composable
	private fun SearchButton() {
		PressableSurface(
			onClick = activityViewModel::startSearch,
			corners = Corners(32.dp),
			color = MaterialTheme.colorScheme.surfaceContainerHigh,
			modifier = Modifier.fillMaxWidth(),
		) {
			Row(
				modifier = Modifier
					.heightIn(min = 56.dp)
					.padding(horizontal = 18.dp, vertical = 12.dp),
				horizontalArrangement = Arrangement.spacedBy(12.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				val muted = MaterialTheme.colorScheme.onSurfaceVariant
				Icon(painterResource(R.drawable.ic_search), contentDescription = null, tint = muted)
				Text(
					text = stringResource(R.string.settings_search_hint),
					style = MaterialTheme.typography.bodyLarge,
					color = muted,
				)
			}
		}
	}

	@Composable
	private fun EntryGroup(entries: List<Entry>) {
		SettingsGroup(title = null) {
			entries.forEach { entry ->
				row { corners ->
					LinkRow(entry.title, corners, entry.onClick, support = entry.support, icon = entry.icon)
				}
			}
		}
	}

	@Composable
	private fun summaryOf(vararg items: Int): String {
		return items.map { stringResource(it) }.joinToString()
	}

	/** Only debug and nightly builds list something here. */
	@SuppressLint("RestrictedApi")
	@Composable
	private fun debugEntries(): List<Entry> {
		val context = LocalContext.current
		return remember(context) {
			val screen = PreferenceManager(context).inflateFromResource(context, R.xml.pref_root_debug, null)
			List(screen.preferenceCount) { screen[it] }.mapNotNull { it.toEntry() }
		}
	}

	private fun Preference.toEntry(): Entry? {
		val name = fragment ?: return null
		val entryTitle = title?.toString() ?: return null
		return Entry(entryTitle, icon = 0) {
			open(FragmentFactory.loadFragmentClass(requireContext().classLoader, name))
		}
	}

	private fun open(fragmentClass: Class<out Fragment>) {
		(requireActivity() as SettingsActivity).openFragment(fragmentClass, args = null, isFromRoot = true)
	}

	private class Entry(
		val title: String,
		val icon: Int,
		val support: String? = null,
		val onClick: () -> Unit,
	)
}
