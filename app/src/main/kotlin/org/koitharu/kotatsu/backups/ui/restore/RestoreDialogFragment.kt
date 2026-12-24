package org.koitharu.kotatsu.backups.ui.restore

import android.os.Bundle
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.nav.router
import org.koitharu.kotatsu.core.ui.compose.ActionTile
import org.koitharu.kotatsu.core.ui.compose.ComposeBinding
import org.koitharu.kotatsu.core.ui.compose.ComposeSheet
import org.koitharu.kotatsu.core.ui.compose.DISABLED_ALPHA
import org.koitharu.kotatsu.core.ui.compose.DialogAction
import org.koitharu.kotatsu.core.ui.compose.PrimaryButton
import org.koitharu.kotatsu.core.ui.compose.SheetScaffold
import org.koitharu.kotatsu.core.ui.compose.TonalButton
import org.koitharu.kotatsu.core.ui.compose.showDialog
import org.koitharu.kotatsu.core.util.ext.getDisplayMessage
import org.koitharu.kotatsu.core.util.ext.observeEvent
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date

@AndroidEntryPoint
class RestoreDialogFragment : ComposeSheet() {

	private val viewModel: RestoreViewModel by viewModels()

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		isCancelable = false
	}

	override fun onViewBindingCreated(binding: ComposeBinding, savedInstanceState: Bundle?) {
		super.onViewBindingCreated(binding, savedInstanceState)
		viewModel.onError.observeEvent(viewLifecycleOwner, this::onError)
	}

	@Composable
	override fun Content() {
		val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
		val entries by viewModel.availableEntries.collectAsStateWithLifecycle()
		val backupDate by viewModel.backupDate.collectAsStateWithLifecycle()
		SheetScaffold(
			title = stringResource(R.string.restore_backup),
			footer = {
				Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
					TonalButton(
						title = stringResource(android.R.string.cancel),
						onClick = ::dismiss,
						modifier = Modifier.weight(1f),
					)
					PrimaryButton(
						title = stringResource(R.string.restore),
						onClick = ::restore,
						modifier = Modifier.weight(1f),
						isEnabled = !isLoading && entries.any { it.isChecked },
					)
				}
			},
		) {
			val subtitle = when {
				!isLoading -> backupDate?.formatBackupDate()
				entries.isNotEmpty() -> stringResource(R.string.processing_)
				else -> stringResource(R.string.loading_)
			}
			if (isLoading) {
				LinearProgressIndicator(Modifier.fillMaxWidth())
			} else {
				SectionTiles(entries)
			}
			if (subtitle != null) {
				Text(
					text = subtitle,
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
			if (!isLoading) {
				Text(
					text = stringResource(R.string.restore_hint),
					style = MaterialTheme.typography.bodyLarge,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
		}
	}

	@Composable
	private fun SectionTiles(entries: List<BackupSectionModel>) {
		entries.chunked(COLUMNS).forEach { line ->
			Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
				line.forEach { item ->
					ActionTile(
						title = stringResource(item.titleResId),
						icon = item.iconResId,
						onClick = { if (item.isEnabled) viewModel.onItemClick(item) },
						modifier = if (item.isEnabled) {
							Modifier.weight(1f)
						} else {
							Modifier
								.weight(1f)
								.alpha(DISABLED_ALPHA)
								.semantics { disabled() }
						},
						isSelected = item.isChecked,
					)
				}
				repeat(COLUMNS - line.size) {
					Spacer(Modifier.weight(1f))
				}
			}
		}
	}

	private fun restore() {
		if (startRestoreService()) {
			Toast.makeText(requireContext(), R.string.backup_restored_background, Toast.LENGTH_SHORT).show()
			router.closeWelcomeSheet()
			dismiss()
		} else {
			Toast.makeText(requireContext(), R.string.operation_not_supported, Toast.LENGTH_SHORT).show()
		}
	}

	private fun startRestoreService(): Boolean {
		return RestoreService.start(
			context ?: return false,
			viewModel.uri ?: return false,
			viewModel.getCheckedSections(),
		)
	}

	private fun Date.formatBackupDate(): String {
		return getString(
			R.string.backup_date_,
			SimpleDateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(this),
		)
	}

	private fun onError(e: Throwable) {
		(context ?: return).showDialog(
			title = getString(R.string.error),
			message = e.getDisplayMessage(resources),
			actions = listOf(DialogAction(getString(R.string.close))),
		)
		dismiss()
	}

	private companion object {

		const val COLUMNS = 3
	}
}
