package io.github.sanketdebnath.engawa.backups.ui.restore

import android.os.Bundle
import android.text.format.DateUtils
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.ui.compose.ActionTile
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeBinding
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet
import io.github.sanketdebnath.engawa.core.ui.compose.DISABLED_ALPHA
import io.github.sanketdebnath.engawa.core.ui.compose.DialogAction
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.SheetScaffold
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.ui.compose.showDialog
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayMessage
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent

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
		val date = backupDate
		SheetScaffold(
			title = if (date != null) {
				stringResource(
					R.string.backup_bring_back_from,
					DateUtils.formatDateTime(requireContext(), date.time, DateUtils.FORMAT_SHOW_DATE),
				)
			} else {
				stringResource(R.string.restore_backup)
			},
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
						modifier = Modifier.weight(2f),
						isEnabled = !isLoading && entries.any { it.isChecked },
					)
				}
			},
		) {
			if (isLoading) {
				LinearProgressIndicator(Modifier.fillMaxWidth())
				Text(
					text = stringResource(if (entries.isNotEmpty()) R.string.processing_ else R.string.loading_),
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			} else {
				SectionTiles(entries)
				Text(
					text = stringResource(R.string.restore_hint),
					style = MaterialTheme.typography.bodyLarge,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
		}
	}

	@Composable
	private fun SectionTiles(entries: List<BackupSectionModel>) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
		entries.chunked(COLUMNS).forEach { line ->
			Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
				line.forEach { item ->
					val name = stringResource(item.titleResId)
					ActionTile(
						title = item.count?.let { stringResource(R.string.backup_section_count, name, it) } ?: name,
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
