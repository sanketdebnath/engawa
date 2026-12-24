package org.koitharu.kotatsu.settings.storage

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.exceptions.resolve.ToastErrorObserver
import org.koitharu.kotatsu.core.os.OpenDocumentTreeHelper
import org.koitharu.kotatsu.core.ui.compose.ActionRow
import org.koitharu.kotatsu.core.ui.compose.ComposeBinding
import org.koitharu.kotatsu.core.ui.compose.ComposeSheet
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.SheetScaffold
import org.koitharu.kotatsu.core.ui.compose.TonalButton
import org.koitharu.kotatsu.core.util.FileSize
import org.koitharu.kotatsu.core.util.ext.observeEvent
import org.koitharu.kotatsu.core.util.ext.tryLaunch

@AndroidEntryPoint
class MangaDirectorySelectDialog : ComposeSheet() {

	private val viewModel: MangaDirectorySelectViewModel by viewModels()
	private val pickFileTreeLauncher = OpenDocumentTreeHelper(
		activityResultCaller = this,
		flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
			or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
			or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION,
	) {
		if (it != null) viewModel.onCustomDirectoryPicked(it)
	}
	private val permissionRequestLauncher = registerForActivityResult(
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
			RequestStorageManagerPermissionContract()
		} else {
			ActivityResultContracts.RequestPermission()
		},
	) {
		if (it) {
			viewModel.refresh()
			if (!pickFileTreeLauncher.tryLaunch(null)) {
				showNotSupported()
			}
		}
	}

	override fun onViewBindingCreated(binding: ComposeBinding, savedInstanceState: Bundle?) {
		super.onViewBindingCreated(binding, savedInstanceState)
		viewModel.onDismissDialog.observeEvent(viewLifecycleOwner) { dismiss() }
		viewModel.onPickDirectory.observeEvent(viewLifecycleOwner) { pickCustomDirectory() }
		viewModel.onError.observeEvent(viewLifecycleOwner, ToastErrorObserver(binding.composeView, this))
	}

	@Composable
	override fun Content() {
		val items by viewModel.items.collectAsStateWithLifecycle()
		val folders = items.filter { it.file != null }
		val other = items.find { it.file == null }
		SheetScaffold(
			title = stringResource(R.string.folders_pick_title),
			footer = {
				Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
					TonalButton(
						title = stringResource(android.R.string.cancel),
						onClick = ::dismiss,
						modifier = Modifier.weight(1f),
					)
					TonalButton(
						title = stringResource(R.string.folders_other),
						onClick = { other?.let(viewModel::onItemClick) },
						modifier = Modifier.weight(1f),
						isEnabled = other != null,
					)
				}
			},
		) {
			Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
				folders.forEach { item -> FolderRow(item, Corners(34.dp)) }
			}
		}
	}

	@Composable
	private fun FolderRow(item: DirectoryModel, corners: Corners) {
		val free = stringResource(
			R.string.available_pattern,
			FileSize.BYTES.format(LocalContext.current, item.available),
		)
		ActionRow(
			title = item.title ?: stringResource(item.titleRes),
			corners = corners,
			onClick = { viewModel.onItemClick(item) },
			modifier = Modifier
				.fillMaxWidth()
				.semantics { selected = item.isChecked },
			support = listOfNotNull(item.file?.absolutePath, free).joinToString("\n"),
			color = MaterialTheme.colorScheme.surfaceContainerHigh,
			leading = {
				Box(
					modifier = Modifier
						.size(56.dp)
						.background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(20.dp)),
					contentAlignment = Alignment.Center,
				) {
					Icon(painterResource(R.drawable.ic_storage), contentDescription = null, Modifier.size(28.dp))
				}
			},
			trailing = {
				if (item.isChecked) {
					Icon(painterResource(R.drawable.ic_check), contentDescription = null)
				}
			},
		)
	}

	private fun pickCustomDirectory() {
		if (!permissionRequestLauncher.tryLaunch(Manifest.permission.WRITE_EXTERNAL_STORAGE)) {
			showNotSupported()
		}
	}

	private fun showNotSupported() {
		Toast.makeText(context ?: return, R.string.operation_not_supported, Toast.LENGTH_SHORT).show()
	}
}
