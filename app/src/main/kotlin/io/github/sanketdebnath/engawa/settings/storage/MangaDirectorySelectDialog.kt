package io.github.sanketdebnath.engawa.settings.storage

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.ToastErrorObserver
import io.github.sanketdebnath.engawa.core.os.OpenDocumentTreeHelper
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeBinding
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.SheetScaffold
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.util.FileSize
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.core.util.ext.tryLaunch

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
			Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
				folders.forEach { item -> FolderCard(item) }
			}
		}
	}

	/** The bar is how full the storage is, which decides between two of them. */
	@Composable
	private fun FolderCard(item: DirectoryModel) {
		val colors = MaterialTheme.colorScheme
		PressableSurface(
			onClick = { viewModel.onItemClick(item) },
			corners = Corners(34.dp),
			color = colors.surfaceContainerHigh,
			contentColor = colors.onSurface,
			modifier = Modifier
				.fillMaxWidth()
				.semantics { selected = item.isChecked },
		) {
			Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
				Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
					Box(
						modifier = Modifier
							.size(56.dp)
							.background(colors.secondaryContainer, RoundedCornerShape(20.dp)),
						contentAlignment = Alignment.Center,
					) {
						val icon = if (item.isAppPrivate) R.drawable.ic_phone else R.drawable.ic_folder_file
						Icon(painterResource(icon), contentDescription = null, Modifier.size(28.dp))
					}
					Column(Modifier.weight(1f)) {
						Text(item.title ?: stringResource(item.titleRes), style = MaterialTheme.typography.titleSmall)
						val free = FileSize.BYTES.format(LocalContext.current, item.available)
						val path = item.file?.absolutePath?.takeUnless { item.isAppPrivate }
						Text(
							text = listOfNotNull(stringResource(R.string.size_free, free), path).joinToString("\n"),
							style = MaterialTheme.typography.bodyMedium,
							color = colors.onSurfaceVariant,
						)
					}
					if (item.isChecked) {
						Icon(painterResource(R.drawable.ic_check_circle), contentDescription = null)
					}
				}
				if (item.total > 0) {
					LinearProgressIndicator(
						progress = { 1f - item.available.toFloat() / item.total },
						modifier = Modifier
							.fillMaxWidth()
							.height(12.dp),
						color = colors.onSurface,
						trackColor = colors.secondaryContainer,
						drawStopIndicator = {},
					)
				}
			}
		}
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
