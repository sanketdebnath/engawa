package io.github.sanketdebnath.engawa.settings

import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.annotation.ArrayRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.documentfile.provider.DocumentFile
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.os.OpenDocumentTreeHelper
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.DownloadFormat
import io.github.sanketdebnath.engawa.core.prefs.TriStateOption
import io.github.sanketdebnath.engawa.core.prefs.getPagesSaveDir
import io.github.sanketdebnath.engawa.core.prefs.observeAsFlow
import io.github.sanketdebnath.engawa.core.ui.compose.DISABLED_ALPHA
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.compose.SegmentedRow
import io.github.sanketdebnath.engawa.core.ui.compose.SwitchRow
import io.github.sanketdebnath.engawa.core.util.ext.getQuantityStringSafe
import io.github.sanketdebnath.engawa.core.util.ext.printStackTraceDebug
import io.github.sanketdebnath.engawa.core.util.ext.resolveFile
import io.github.sanketdebnath.engawa.core.util.ext.tryLaunch
import io.github.sanketdebnath.engawa.core.util.ext.viewLifecycleScope
import io.github.sanketdebnath.engawa.download.ui.worker.DownloadWorker
import io.github.sanketdebnath.engawa.local.data.LocalStorageManager
import io.github.sanketdebnath.engawa.settings.compose.LinkRow
import io.github.sanketdebnath.engawa.settings.compose.SettingsGroup
import io.github.sanketdebnath.engawa.settings.compose.SettingsPageFragment
import io.github.sanketdebnath.engawa.settings.compose.setting
import io.github.sanketdebnath.engawa.settings.utils.DozeHelper
import javax.inject.Inject

@AndroidEntryPoint
class DownloadsSettingsFragment : SettingsPageFragment(R.string.downloads) {

	private val viewModel by viewModels<StorageAndNetworkSettingsViewModel>()
	private val dozeHelper = DozeHelper(this)
	private var isUpdatingConstraints by mutableStateOf(false)

	@Inject
	lateinit var storageManager: LocalStorageManager

	@Inject
	lateinit var downloadsScheduler: DownloadWorker.Scheduler

	private val pickFileTreeLauncher = OpenDocumentTreeHelper(this) {
		if (it != null) onDirectoryPicked(it)
	}

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		dozeHelper.update()
	}

	override fun onDestroyView() {
		isUpdatingConstraints = false
		super.onDestroyView()
	}

	@Composable
	override fun ColumnScope.Page() {
		val metered = settingOf(AppSettings.KEY_DOWNLOADS_METERED_NETWORK) { allowDownloadOnMeteredNetwork }
		val format = settingOf(AppSettings.KEY_DOWNLOADS_FORMAT) { preferredDownloadFormat }
		val saved by viewModel.savedManga.collectAsStateWithLifecycle()
		val usage by viewModel.storageUsage.collectAsStateWithLifecycle()

		SavedCard(saved, usage?.available?.bytes)
		Choices(
			title = stringResource(R.string.download_over_cellular),
			names = R.array.metered_network_options,
			items = TriStateOption.entries,
			selected = metered,
			modifier = Modifier
				.setting(AppSettings.KEY_DOWNLOADS_METERED_NETWORK)
				.alpha(if (isUpdatingConstraints) DISABLED_ALPHA else 1f),
			onClick = ::onMeteredNetworkChanged,
		)
		Choices(
			title = stringResource(R.string.preferred_download_format),
			names = R.array.download_formats,
			items = DownloadFormat.entries,
			selected = format,
			modifier = Modifier.setting(AppSettings.KEY_DOWNLOADS_FORMAT),
			onClick = { prefs.edit { putString(AppSettings.KEY_DOWNLOADS_FORMAT, it.name) } },
		)
		FoldersGroup()
		PagesGroup()
		Text(
			text = stringResource(R.string.downloads_settings_info),
			modifier = Modifier.setting(KEY_INFO),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		if (dozeHelper.isAvailable) {
			SettingsGroup(stringResource(R.string.if_downloads_stop)) {
				row { corners ->
					LinkRow(
						title = stringResource(R.string.disable_battery_optimization),
						corners = corners,
						onClick = { dozeHelper.startIgnoreDoseActivity() },
						modifier = Modifier.setting(AppSettings.KEY_IGNORE_DOZE),
						support = stringResource(R.string.disable_battery_optimization_summary_downloads),
					)
				}
			}
		}
	}

	@Composable
	private fun <T : Enum<T>> Choices(
		title: String,
		@ArrayRes names: Int,
		items: List<T>,
		selected: T,
		modifier: Modifier,
		onClick: (T) -> Unit,
	) {
		val titles = stringArrayResource(names)
		Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
			SectionTitle(title)
			SegmentedRow(
				items = items,
				isSelected = { it == selected },
				nameOf = { titles.getOrElse(it.ordinal) { _ -> it.name } },
				onClick = onClick,
			)
		}
	}

	@Composable
	private fun FoldersGroup() {
		val storageName = summaryOf(AppSettings.KEY_LOCAL_STORAGE) {
			val storage = storageManager.getDefaultWriteableDir()
			if (storage != null) {
				storageManager.getDirectoryDisplayName(storage, isFullPath = true)
			} else {
				getString(R.string.not_available)
			}
		}
		val directoriesCount = summaryOf(AppSettings.KEY_LOCAL_MANGA_DIRS) {
			val dirs = storageManager.getReadableDirs().size
			resources.getQuantityStringSafe(R.plurals.folder_count, dirs, dirs)
		}
		SettingsGroup(stringResource(R.string.folders)) {
			row { corners ->
				LinkRow(
					title = stringResource(R.string.manga_save_location),
					corners = corners,
					onClick = { router.showDirectorySelectDialog() },
					modifier = Modifier.setting(AppSettings.KEY_LOCAL_STORAGE),
					support = storageName,
				)
			}
			row { corners ->
				LinkRow(
					title = stringResource(R.string.local_manga_directories),
					corners = corners,
					onClick = { router.openDirectoriesSettings() },
					modifier = Modifier.setting(AppSettings.KEY_LOCAL_MANGA_DIRS),
					support = directoriesCount,
				)
			}
		}
	}

	@Composable
	private fun PagesGroup() {
		val context = LocalContext.current
		val notSet = stringResource(androidx.preference.R.string.not_set)
		val directory = summaryOf(AppSettings.KEY_PAGES_SAVE_DIR) {
			val file = withContext(Dispatchers.IO) { settings.getPagesSaveDir(context) }
			file?.let { it.uri.resolveFile(context)?.path ?: it.uri.toString() } ?: notSet
		}
		val isAskEnabled = settingOf(AppSettings.KEY_PAGES_SAVE_ASK) { isPagesSavingAskEnabled }
		SettingsGroup(stringResource(R.string.pages_saving)) {
			row { corners ->
				LinkRow(
					title = stringResource(R.string.default_page_save_dir),
					corners = corners,
					onClick = ::pickPagesDirectory,
					modifier = Modifier.setting(AppSettings.KEY_PAGES_SAVE_DIR),
					support = directory,
				)
			}
			row { corners ->
				SwitchRow(
					title = stringResource(R.string.ask_for_dest_dir_every_time),
					isChecked = isAskEnabled,
					corners = corners,
					onChange = { prefs.edit { putBoolean(AppSettings.KEY_PAGES_SAVE_ASK, it) } },
					modifier = Modifier.setting(AppSettings.KEY_PAGES_SAVE_ASK),
					color = MaterialTheme.colorScheme.surfaceContainerLow,
				)
			}
		}
	}

	/** A text that takes work to read, and is read again whenever its setting changes. */
	@Composable
	private fun summaryOf(key: String, load: suspend () -> String?): String? {
		val summary by produceState<String?>(null, key) {
			settings.observeAsFlow(key) { this@DownloadsSettingsFragment.prefs.all[key]?.toString() }.collect { value = load() }
		}
		return summary
	}

	private fun pickPagesDirectory() {
		if (!pickFileTreeLauncher.tryLaunch(settings.getPagesSaveDir(requireContext())?.uri)) {
			Snackbar.make(snackbarHost, R.string.operation_not_supported, Snackbar.LENGTH_SHORT).show()
		}
	}

	private fun onDirectoryPicked(uri: Uri) {
		storageManager.takePermissions(uri)
		val doc = DocumentFile.fromTreeUri(requireContext(), uri)?.takeIf {
			it.canWrite()
		}
		settings.pagesSaveLocation = doc?.uri?.toString()
	}

	private fun onMeteredNetworkChanged(option: TriStateOption) {
		if (isUpdatingConstraints) {
			return
		}
		settings.allowDownloadOnMeteredNetwork = option
		val isAllowed = when (option) {
			TriStateOption.ENABLED -> true
			TriStateOption.ASK -> return
			TriStateOption.DISABLED -> false
		}
		viewLifecycleScope.launch {
			try {
				isUpdatingConstraints = true
				withContext(Dispatchers.Default) {
					downloadsScheduler.updateConstraints(isAllowed)
				}
			} catch (e: Exception) {
				e.printStackTraceDebug()
			} finally {
				isUpdatingConstraints = false
			}
		}
	}

	private companion object {

		const val KEY_INFO = "tracker_notifications_info"
	}
}
