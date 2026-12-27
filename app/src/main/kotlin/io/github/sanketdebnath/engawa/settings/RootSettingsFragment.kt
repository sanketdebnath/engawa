package io.github.sanketdebnath.engawa.settings

import android.annotation.SuppressLint
import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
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
import io.github.sanketdebnath.engawa.BuildConfig
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.TriStateOption
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.util.FileSize
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.ScrobblerService
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.iconResId
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.titleResId
import io.github.sanketdebnath.engawa.settings.about.AboutSettingsFragment
import io.github.sanketdebnath.engawa.settings.appearance.PrivacySettingsFragment
import io.github.sanketdebnath.engawa.settings.compose.LinkRow
import io.github.sanketdebnath.engawa.settings.compose.SettingsGroup
import io.github.sanketdebnath.engawa.settings.compose.SettingsPageFragment
import io.github.sanketdebnath.engawa.settings.compose.ShareBar
import io.github.sanketdebnath.engawa.settings.compose.formatDayAndTime
import io.github.sanketdebnath.engawa.settings.search.SettingsSearchViewModel
import io.github.sanketdebnath.engawa.settings.sources.SourcesSettingsFragment
import io.github.sanketdebnath.engawa.settings.tracker.TrackerSettingsFragment
import io.github.sanketdebnath.engawa.settings.userdata.BackupsSettingsFragment
import io.github.sanketdebnath.engawa.stats.domain.StatsRecord
import io.github.sanketdebnath.engawa.stats.ui.text

@AndroidEntryPoint
class RootSettingsFragment : SettingsPageFragment(R.string.settings) {

	private val viewModel: RootSettingsViewModel by viewModels()
	private val activityViewModel: SettingsSearchViewModel by activityViewModels()

	private var connectedServices by mutableStateOf(emptyList<ScrobblerService>())

	override fun onResume() {
		super.onResume()
		connectedServices = viewModel.getConnectedServices()
	}

	@Composable
	override fun ColumnScope.Page() {
		SearchButton()
		OverviewGrid(
			listOf(
				readerTile(),
				appearanceTile(),
				sourcesTile(),
				newChaptersTile(),
				downloadsTile(),
				storageTile(),
				servicesTile(),
				backupTile(),
				privacyTile(),
				statisticsTile(),
			),
		)
		Links()
	}

	@Composable
	private fun readerTile(): OverviewTile {
		val lastRead by viewModel.lastRead.collectAsStateWithLifecycle()
		val mode = settingOf(AppSettings.KEY_READER_MODE) { defaultReaderMode }
		val zoom = settingOf(AppSettings.KEY_ZOOM_MODE) { zoomMode }
		return OverviewTile(
			title = stringResource(R.string.settings_tile_reader),
			support = stringArrayResource(R.array.reader_modes)[mode.ordinal] + ", " +
				stringArrayResource(R.array.zoom_modes)[zoom.ordinal].replaceFirstChar { it.lowercase() },
			art = { lastRead?.let { CoverArt(it) } ?: IconArt(R.drawable.ic_book_page) },
			isOpen = isOpen(ReaderSettingsFragment::class.java),
		) { open(ReaderSettingsFragment::class.java) }
	}

	@Composable
	private fun appearanceTile(): OverviewTile {
		val theme = settingOf(AppSettings.KEY_THEME) { theme }
		val index = stringArrayResource(R.array.values_theme).indexOf(theme.toString())
		return OverviewTile(
			title = stringResource(R.string.appearance),
			support = stringArrayResource(R.array.themes).getOrNull(index),
			art = { SwatchArt() },
			isOpen = isOpen(AppearanceSettingsFragment::class.java),
		) { open(AppearanceSettingsFragment::class.java) }
	}

	@Composable
	private fun sourcesTile(): OverviewTile {
		val sources by viewModel.enabledSources.collectAsStateWithLifecycle()
		return OverviewTile(
			title = stringResource(R.string.settings_tile_sources),
			support = sources?.let { stringResource(R.string.sources_added_count, it.size) },
			art = {
				val added = sources.orEmpty()
				if (added.isEmpty()) IconArt(R.drawable.ic_manga_source) else SourcesArt(added)
			},
			isOpen = isOpen(SourcesSettingsFragment::class.java),
		) { open(SourcesSettingsFragment::class.java) }
	}

	@Composable
	private fun newChaptersTile(): OverviewTile {
		val lastCheck by viewModel.lastCheck.collectAsStateWithLifecycle()
		val isEnabled = settingOf(AppSettings.KEY_TRACKER_ENABLED) { isTrackerEnabled }
		val count = lastCheck?.newChapters ?: 0
		return OverviewTile(
			title = stringResource(R.string.new_chapters),
			support = when {
				!isEnabled -> stringResource(R.string.off)
				lastCheck == null -> null
				else -> lastCheck?.time?.let {
					stringResource(R.string.checked_at, LocalContext.current.formatDayAndTime(it))
				} ?: stringResource(R.string.not_checked_yet)
			},
			art = {
				if (count > 0) {
					Text(count.toString(), style = MaterialTheme.typography.displaySmall)
				} else {
					IconArt(R.drawable.ic_feed)
				}
			},
			isOpen = isOpen(TrackerSettingsFragment::class.java),
		) { open(TrackerSettingsFragment::class.java) }
	}

	@Composable
	private fun downloadsTile(): OverviewTile {
		val saved by viewModel.savedBytes.collectAsStateWithLifecycle()
		val metered = settingOf(AppSettings.KEY_DOWNLOADS_METERED_NETWORK) { allowDownloadOnMeteredNetwork }
		val network = stringResource(
			when (metered) {
				TriStateOption.ENABLED -> R.string.on_any_network
				TriStateOption.ASK -> R.string.asks_on_mobile_data
				TriStateOption.DISABLED -> R.string.on_wifi
			},
		)
		val size = saved?.takeIf { it > 0L }?.let { stringResource(R.string.size_saved, formatSize(it)) }
		return OverviewTile(
			title = stringResource(R.string.downloads),
			support = listOfNotNull(network, size).joinToString(),
			art = { IconArt(R.drawable.ic_download) },
			isOpen = isOpen(DownloadsSettingsFragment::class.java),
		) { open(DownloadsSettingsFragment::class.java) }
	}

	@Composable
	private fun storageTile(): OverviewTile {
		val saved by viewModel.savedBytes.collectAsStateWithLifecycle()
		val cache by viewModel.cacheBytes.collectAsStateWithLifecycle()
		val free by viewModel.freeBytes.collectAsStateWithLifecycle()
		return OverviewTile(
			title = stringResource(R.string.settings_tile_storage),
			support = cache?.let { stringResource(R.string.size_can_be_cleared, formatSize(it)) },
			isOpen = isOpen(StorageAndNetworkSettingsFragment::class.java),
			art = {
				val colors = MaterialTheme.colorScheme
				val savedShare = (saved ?: 0L).toFloat()
				val cacheShare = (cache ?: 0L).toFloat()
				val total = (savedShare + cacheShare + (free ?: 0L)).coerceAtLeast(1f)
				ShareBar(
					parts = listOf(savedShare / total to colors.onSurface, cacheShare / total to colors.onSurfaceVariant),
					height = 20.dp,
				)
			},
		) { open(StorageAndNetworkSettingsFragment::class.java) }
	}

	@Composable
	private fun servicesTile(): OverviewTile {
		val names = connectedServices.map { stringResource(it.titleResId) }
		return OverviewTile(
			title = stringResource(R.string.tracking),
			support = if (names.isEmpty()) {
				stringResource(R.string.not_connected)
			} else {
				stringResource(R.string.service_connected, names.joinToString())
			},
			art = { IconArt(connectedServices.singleOrNull()?.iconResId ?: R.drawable.ic_sync_alt) },
			isOpen = isOpen(ServicesSettingsFragment::class.java),
		) { open(ServicesSettingsFragment::class.java) }
	}

	@Composable
	private fun backupTile(): OverviewTile {
		val lastBackup by viewModel.lastBackup.collectAsStateWithLifecycle()
		return OverviewTile(
			title = stringResource(R.string.settings_tile_backup),
			support = lastBackup?.let {
				DateUtils.getRelativeTimeSpanString(it.time, System.currentTimeMillis(), DateUtils.DAY_IN_MILLIS).toString()
			} ?: stringResource(R.string.keep_library_copy),
			art = { IconArt(R.drawable.ic_cloud_upload) },
			isOpen = isOpen(BackupsSettingsFragment::class.java),
		) { open(BackupsSettingsFragment::class.java) }
	}

	@Composable
	private fun privacyTile(): OverviewTile {
		val isLocked = settingOf(AppSettings.KEY_APP_PASSWORD) { !appPassword.isNullOrEmpty() }
		return OverviewTile(
			title = stringResource(R.string.privacy),
			support = stringResource(if (isLocked) R.string.settings_lock_on else R.string.settings_lock_off),
			art = { IconArt(if (isLocked) R.drawable.ic_lock else R.drawable.ic_lock_open) },
			isOpen = isOpen(PrivacySettingsFragment::class.java),
		) { open(PrivacySettingsFragment::class.java) }
	}

	@Composable
	private fun statisticsTile(): OverviewTile {
		val days by viewModel.readingTime.collectAsStateWithLifecycle()
		val isEnabled = settingOf(AppSettings.KEY_STATS_ENABLED) { isStatsEnabled }
		val total = days.orEmpty().sum()
		return OverviewTile(
			title = stringResource(R.string.statistics),
			support = when {
				total > 0L -> stringResource(
					R.string.time_this_week,
					StatsRecord(null, total).time.text(),
				)

				!isEnabled -> stringResource(R.string.off)
				else -> stringResource(R.string.nothing_read_this_week)
			},
			art = { if (total > 0L) DaysArt(days.orEmpty()) else IconArt(R.drawable.ic_timelapse) },
		) { router.openStatistic() }
	}

	@Composable
	private fun formatSize(bytes: Long): String = FileSize.BYTES.format(LocalContext.current, bytes)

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
	private fun Links() {
		val debugPages = debugPages()
		SettingsGroup(title = null) {
			row { corners ->
				LinkRow(
					title = stringResource(R.string.favourites_categories),
					corners = corners,
					onClick = { router.openFavoriteCategories() },
					icon = R.drawable.ic_folder_star,
				)
			}
			row { corners ->
				LinkRow(
					title = stringResource(R.string.import_from_files),
					corners = corners,
					onClick = { router.showImportDialog() },
					icon = R.drawable.ic_folder_file,
				)
			}
			row { corners ->
				LinkRow(
					title = stringResource(R.string.about_engawa),
					corners = corners,
					onClick = { open(AboutSettingsFragment::class.java) },
					support = stringResource(R.string.app_version, BuildConfig.VERSION_NAME),
					icon = R.drawable.ic_info_outline,
					isOpen = isOpen(AboutSettingsFragment::class.java),
				)
			}
			debugPages.forEach { page ->
				row { corners ->
					LinkRow(
						title = page.title.toString(),
						corners = corners,
						onClick = {
							open(FragmentFactory.loadFragmentClass(requireContext().classLoader, checkNotNull(page.fragment)))
						},
					)
				}
			}
		}
	}

	/** Only debug and nightly builds list something here. */
	@SuppressLint("RestrictedApi")
	@Composable
	private fun debugPages(): List<Preference> {
		val context = LocalContext.current
		return remember(context) {
			val screen = PreferenceManager(context).inflateFromResource(context, R.xml.pref_root_debug, null)
			List(screen.preferenceCount) { screen[it] }.filter { it.fragment != null && it.title != null }
		}
	}

	private fun isOpen(page: Class<out Fragment>): Boolean = (activity as? SettingsActivity)?.openPage == page

	private fun open(fragmentClass: Class<out Fragment>) {
		(requireActivity() as SettingsActivity).openFragment(fragmentClass, args = null, isFromRoot = true)
	}
}
