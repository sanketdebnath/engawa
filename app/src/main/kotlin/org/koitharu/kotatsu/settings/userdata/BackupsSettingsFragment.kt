package org.koitharu.kotatsu.settings.userdata

import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.activity.result.ActivityResultCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.backups.domain.BackupUtils
import org.koitharu.kotatsu.backups.ui.backup.BackupService
import org.koitharu.kotatsu.backups.ui.periodical.PeriodicalBackupSettingsFragment
import org.koitharu.kotatsu.core.exceptions.resolve.SnackbarErrorObserver
import org.koitharu.kotatsu.core.nav.router
import org.koitharu.kotatsu.core.prefs.AppSettings
import org.koitharu.kotatsu.core.ui.compose.PrimaryButton
import org.koitharu.kotatsu.core.ui.compose.TonalButton
import org.koitharu.kotatsu.core.util.ext.observeEvent
import org.koitharu.kotatsu.core.util.ext.tryLaunch
import org.koitharu.kotatsu.settings.SettingsActivity
import org.koitharu.kotatsu.settings.compose.LinkRow
import org.koitharu.kotatsu.settings.compose.SettingsGroup
import org.koitharu.kotatsu.settings.compose.SettingsPageFragment
import org.koitharu.kotatsu.settings.compose.setting

@AndroidEntryPoint
class BackupsSettingsFragment : SettingsPageFragment(R.string.backup_restore),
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

	@Composable
	override fun ColumnScope.Page() {
		Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
			Description(stringResource(R.string.backup_information))
			Row(
				horizontalArrangement = Arrangement.spacedBy(4.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				PrimaryButton(
					title = stringResource(R.string.create_backup),
					onClick = ::createBackup,
					modifier = Modifier
						.weight(1f)
						.setting(AppSettings.KEY_BACKUP),
					icon = R.drawable.ic_backup_restore,
				)
				TonalButton(
					title = stringResource(R.string.restore),
					onClick = ::selectBackup,
					modifier = Modifier.setting(AppSettings.KEY_RESTORE),
				)
			}
		}
		PeriodicalGroup()
	}

	@Composable
	private fun Description(text: String) {
		Text(
			text = text,
			modifier = Modifier.padding(horizontal = 16.dp),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
	}

	@Composable
	private fun PeriodicalGroup() {
		val initial = remember {
			if (settings.isPeriodicalBackupEnabled) settings.periodicalBackupFrequency else 0f
		}
		val frequency by viewModel.periodicalBackupFrequency.collectAsStateWithLifecycle(initial)
		val names = stringArrayResource(R.array.backup_frequency)
		val values = stringArrayResource(R.array.values_backup_frequency)
		val summary = if (frequency == 0f) {
			stringResource(R.string.disabled)
		} else {
			names.getOrNull(backupFrequencyIndex(values, frequency))
		}
		SettingsGroup(null) {
			row { corners ->
				LinkRow(
					title = stringResource(R.string.periodic_backups),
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
