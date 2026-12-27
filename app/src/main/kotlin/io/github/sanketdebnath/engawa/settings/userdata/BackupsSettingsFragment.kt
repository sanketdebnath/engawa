package io.github.sanketdebnath.engawa.settings.userdata

import android.net.Uri
import android.os.Bundle
import android.text.format.DateUtils
import android.text.format.Formatter
import android.view.View
import androidx.activity.result.ActivityResultCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.backups.domain.BackupUtils
import io.github.sanketdebnath.engawa.backups.ui.backup.BackupService
import io.github.sanketdebnath.engawa.backups.ui.periodical.PeriodicalBackupSettingsFragment
import io.github.sanketdebnath.engawa.core.exceptions.resolve.SnackbarErrorObserver
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.periodicalBackupDirectory
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.core.util.ext.tryLaunch
import io.github.sanketdebnath.engawa.settings.SettingsActivity
import io.github.sanketdebnath.engawa.settings.compose.LinkRow
import io.github.sanketdebnath.engawa.settings.compose.SettingsGroup
import io.github.sanketdebnath.engawa.settings.compose.SettingsPageFragment
import io.github.sanketdebnath.engawa.settings.compose.setting
import java.util.Date

@AndroidEntryPoint
class BackupsSettingsFragment : SettingsPageFragment(R.string.settings_tile_backup),
	ActivityResultCallback<Uri?> {

	private val viewModel: BackupsSettingsViewModel by viewModels()

	private val backupSelectCall = registerForActivityResult(
		ActivityResultContracts.OpenDocument(),
		this,
	)

	private val backupCreateCall = registerForActivityResult(
		ActivityResultContracts.CreateDocument("application/zip"),
	) { uri ->
		if (uri != null && !BackupService.start(requireContext(), uri)) {
			showNotSupported()
		}
	}

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		viewModel.onError.observeEvent(viewLifecycleOwner, SnackbarErrorObserver(snackbarHost, this))
	}

	override fun onResume() {
		super.onResume()
		viewModel.refreshBackups()
	}

	@Composable
	override fun ColumnScope.Page() {
		val backups by viewModel.backups.collectAsStateWithLifecycle()
		backups?.let { Headline(it.firstOrNull()?.date) }
		Row(
			horizontalArrangement = Arrangement.spacedBy(4.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			PrimaryButton(
				title = stringResource(R.string.backup_now),
				onClick = ::createBackup,
				modifier = Modifier
					.weight(1f)
					.setting(AppSettings.KEY_BACKUP),
				icon = R.drawable.ic_cloud_upload,
			)
			TonalButton(
				title = stringResource(R.string.restore),
				onClick = ::selectBackup,
				modifier = Modifier.setting(AppSettings.KEY_RESTORE),
			)
		}
		backups?.takeIf { it.isNotEmpty() }?.let { BackupList(it) }
		PeriodicalGroup()
	}

	@Composable
	private fun Headline(lastBackup: Date?) {
		Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
			Text(
				text = if (lastBackup != null) {
					stringResource(R.string.backup_safe_since, formatDay(lastBackup))
				} else {
					stringResource(R.string.backup_none_found)
				},
				modifier = Modifier.semantics { heading() },
				style = MaterialTheme.typography.displaySmall.copy(fontSize = 44.sp, lineHeight = 50.sp),
			)
			Text(
				text = stringResource(
					if (lastBackup != null) R.string.backup_contents else R.string.backup_none_found_hint,
				),
				style = MaterialTheme.typography.bodyLarge,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
	}

	@Composable
	private fun BackupList(backups: List<BackupEntry>) {
		val context = LocalContext.current
		SettingsGroup(stringResource(R.string.backup_your_backups)) {
			backups.forEach { backup ->
				row { corners ->
					ActionRow(
						title = formatDay(backup.date),
						corners = corners,
						onClick = { router.showBackupRestoreDialog(backup.uri) },
						support = backup.size.takeIf { it > 0 }?.let { Formatter.formatShortFileSize(context, it) },
						color = MaterialTheme.colorScheme.surfaceContainerLow,
						leading = { Icon(painterResource(R.drawable.ic_file_zip), contentDescription = null) },
						trailing = { Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null) },
					)
				}
			}
		}
	}

	private fun formatDay(date: Date): String =
		DateUtils.formatDateTime(requireContext(), date.time, DateUtils.FORMAT_SHOW_DATE)

	@Composable
	private fun PeriodicalGroup() {
		val initial = remember {
			if (settings.isPeriodicalBackupEnabled) settings.periodicalBackupFrequency else 0f
		}
		val frequency by viewModel.periodicalBackupFrequency.collectAsStateWithLifecycle(initial)
		val names = stringArrayResource(R.array.backup_frequency)
		val values = stringArrayResource(R.array.values_backup_frequency)
		val maxCount = settingOf(AppSettings.KEY_BACKUP_PERIODICAL_TRIM) { periodicalBackupMaxCount }
		val hasFolder = settingOf(AppSettings.KEY_BACKUP_PERIODICAL_OUTPUT) { periodicalBackupDirectory != null }
		val name = names.getOrNull(backupFrequencyIndex(values, frequency))
		val summary = when {
			frequency == 0f -> stringResource(R.string.services_off)
			// The service does nothing without a folder, so no schedule may be claimed
			!hasFolder -> stringResource(R.string.backup_no_folder)
			name == null || maxCount == Int.MAX_VALUE -> name
			else -> stringResource(R.string.backup_keeps, name, maxCount)
		}
		SettingsGroup(null) {
			row { corners ->
				LinkRow(
					title = stringResource(R.string.backup_by_itself),
					corners = corners,
					onClick = {
						(activity as? SettingsActivity)?.openFragment(
							PeriodicalBackupSettingsFragment::class.java,
							null,
							false,
						)
					},
					modifier = Modifier.setting(AppSettings.KEY_BACKUP_PERIODICAL_ENABLED),
					support = summary,
				)
			}
		}
	}

	override fun onActivityResult(result: Uri?) {
		if (result != null) {
			router.showBackupRestoreDialog(result)
		}
	}

	private fun createBackup() {
		if (!backupCreateCall.tryLaunch(BackupUtils.generateFileName(requireContext()))) {
			showNotSupported()
		}
	}

	private fun selectBackup() {
		if (!backupSelectCall.tryLaunch(arrayOf("*/*"))) {
			showNotSupported()
		}
	}

	private fun showNotSupported() {
		Snackbar.make(snackbarHost, R.string.operation_not_supported, Snackbar.LENGTH_SHORT).show()
	}
}
