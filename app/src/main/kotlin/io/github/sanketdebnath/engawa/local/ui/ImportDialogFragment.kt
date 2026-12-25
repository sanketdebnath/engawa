package io.github.sanketdebnath.engawa.local.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.os.OpenDocumentTreeHelper
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.SheetScaffold
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.util.ext.tryLaunch
import io.github.sanketdebnath.engawa.local.data.LocalStorageManager
import javax.inject.Inject

private val ArchiveColor = Color(0xFF2B4F86)
private val FolderColor = Color(0xFF1D6B4D)

@AndroidEntryPoint
class ImportDialogFragment : ComposeSheet() {

	@Inject
	lateinit var storageManager: LocalStorageManager

	private val importFileCall = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) {
		startImport(it)
	}
	private val importDirCall = OpenDocumentTreeHelper(this) {
		startImport(listOfNotNull(it))
	}

	@Composable
	override fun Content() {
		SheetScaffold(
			title = stringResource(R.string.import_title),
			footer = {
				TonalButton(
					title = stringResource(android.R.string.cancel),
					onClick = ::dismiss,
					modifier = Modifier.fillMaxWidth(),
				)
			},
		) {
			Row(
				modifier = Modifier.height(IntrinsicSize.Max),
				horizontalArrangement = Arrangement.spacedBy(8.dp),
			) {
				val tile = Modifier
					.weight(1f)
					.fillMaxHeight()
				Choice(
					title = R.string.comics_archive,
					description = R.string.comics_archive_import_description,
					icon = R.drawable.ic_file_zip,
					color = ArchiveColor,
					modifier = tile,
				) { importFileCall.tryLaunch(arrayOf("*/*")) }
				Choice(
					title = R.string.folder_with_images,
					description = R.string.folder_with_images_import_description,
					icon = R.drawable.ic_folder_file,
					color = FolderColor,
					modifier = tile,
				) { importDirCall.tryLaunch(null) }
			}
		}
	}

	@Composable
	private fun Choice(
		title: Int,
		description: Int,
		icon: Int,
		color: Color,
		modifier: Modifier,
		launch: () -> Boolean,
	) {
		val context = LocalContext.current
		PressableSurface(
			onClick = {
				if (!launch()) {
					Toast.makeText(context, R.string.operation_not_supported, Toast.LENGTH_SHORT).show()
				}
			},
			corners = Corners(34.dp),
			color = color,
			contentColor = Color.White,
			modifier = modifier,
		) {
			Column(
				modifier = Modifier
					.heightIn(min = 230.dp)
					.padding(horizontal = 18.dp, vertical = 20.dp),
				verticalArrangement = Arrangement.SpaceBetween,
			) {
				Icon(painterResource(icon), contentDescription = null, Modifier.size(56.dp))
				Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
					Text(stringResource(title), style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp))
					Text(stringResource(description), style = MaterialTheme.typography.bodyMedium)
				}
			}
		}
	}

	private fun startImport(uris: Collection<Uri>) {
		if (uris.isEmpty()) {
			return
		}
		uris.forEach {
			storageManager.takePermissions(it)
		}
		val ctx = requireContext()
		val msg = if (ImportService.start(ctx, uris)) {
			R.string.import_will_start_soon
		} else {
			R.string.error_occurred
		}
		Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
		dismiss()
	}
}
