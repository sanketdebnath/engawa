package io.github.sanketdebnath.engawa.backups.ui.backup

import android.os.Bundle
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeBinding
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet
import io.github.sanketdebnath.engawa.core.ui.compose.DialogAction
import io.github.sanketdebnath.engawa.core.ui.compose.SheetScaffold
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.ui.compose.showDialog
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayMessage
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent

@AndroidEntryPoint
class BackupDialogFragment : ComposeSheet() {

	private val viewModel by viewModels<BackupViewModel>()

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		// Closing it stops the backup, so only the Cancel button may do that
		isCancelable = false
	}

	override fun onViewBindingCreated(binding: ComposeBinding, savedInstanceState: Bundle?) {
		super.onViewBindingCreated(binding, savedInstanceState)
		viewModel.onBackupDone.observeEvent(viewLifecycleOwner) { onBackupDone() }
		viewModel.onError.observeEvent(viewLifecycleOwner, this::onError)
	}

	@Composable
	override fun Content() {
		val progress by viewModel.progress.collectAsStateWithLifecycle()
		SheetScaffold(
			title = stringResource(R.string.create_backup),
			footer = {
				TonalButton(
					title = stringResource(android.R.string.cancel),
					onClick = ::dismiss,
					modifier = Modifier.fillMaxWidth(),
				)
			},
		) {
			if (progress.isIndeterminate) {
				LinearProgressIndicator(Modifier.fillMaxWidth())
			} else {
				LinearProgressIndicator(
					progress = { progress.percent },
					modifier = Modifier.fillMaxWidth(),
				)
			}
			Text(
				text = stringResource(R.string.processing_),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
	}

	private fun onError(e: Throwable) {
		(context ?: return).showDialog(
			title = getString(R.string.error),
			message = e.getDisplayMessage(resources),
			actions = listOf(DialogAction(getString(R.string.close))),
		)
		dismiss()
	}

	private fun onBackupDone() {
		Toast.makeText(requireContext(), R.string.backup_saved, Toast.LENGTH_SHORT).show()
		dismiss()
	}
}
