package io.github.sanketdebnath.engawa.local.ui.info

import android.os.Bundle
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.SnackbarErrorObserver
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeBinding
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet
import io.github.sanketdebnath.engawa.core.ui.compose.SheetScaffold
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.util.FileSize
import io.github.sanketdebnath.engawa.core.util.ext.getQuantityStringSafe
import io.github.sanketdebnath.engawa.core.util.ext.getStorageName
import io.github.sanketdebnath.engawa.core.util.ext.observe
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import java.io.File

/** Where the files of a manga are, how much space they take, and a way to clear the read ones. */
@AndroidEntryPoint
class LocalInfoDialog : ComposeSheet() {

	private val viewModel: LocalInfoViewModel by viewModels()

	override fun onViewBindingCreated(binding: ComposeBinding, savedInstanceState: Bundle?) {
		super.onViewBindingCreated(binding, savedInstanceState)
		viewModel.onCleanedUp.observeEvent(viewLifecycleOwner, ::onCleanedUp)
		viewModel.onError.observeEvent(viewLifecycleOwner, SnackbarErrorObserver(binding.root, this))
		viewModel.isCleaningUp.observe(viewLifecycleOwner) { isCancelable = !it }
	}

	@Composable
	override fun Content() {
		val path by viewModel.path.collectAsStateWithLifecycle()
		val size by viewModel.size.collectAsStateWithLifecycle()
		val totalSize by viewModel.totalSize.collectAsStateWithLifecycle()
		val availableSize by viewModel.availableSize.collectAsStateWithLifecycle()
		val isCleaningUp by viewModel.isCleaningUp.collectAsStateWithLifecycle()
		SheetScaffold(title = stringResource(R.string.sheet_files_title)) {
			val file = path?.let(::File)
			if (file == null) {
				Text(stringResource(R.string.loading_), style = MaterialTheme.typography.bodyLarge)
			} else {
				Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
					Text(
						text = "${file.getStorageName(LocalContext.current)}, ${file.name}",
						style = MaterialTheme.typography.titleSmall,
					)
					// To find the files with another app
					SelectionContainer {
						Text(
							text = file.path,
							style = MaterialTheme.typography.bodySmall,
							color = MaterialTheme.colorScheme.onSurfaceVariant,
						)
					}
				}
			}
			if (size >= 0 && availableSize >= 0) {
				SpaceUsed(size, totalSize, availableSize)
			}
			FlowRow(
				modifier = Modifier.fillMaxWidth(),
				horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
				verticalArrangement = Arrangement.spacedBy(6.dp),
			) {
				TonalButton(
					title = stringResource(
						if (isCleaningUp) R.string.sheet_files_deleting else R.string.delete_read_chapters,
					),
					onClick = viewModel::cleanup,
					isEnabled = !isCleaningUp && path != null,
				)
				TonalButton(
					title = stringResource(R.string.close),
					onClick = ::dismiss,
					isEnabled = !isCleaningUp,
				)
			}
		}
	}

	private fun onCleanedUp(result: Pair<Int, Long>) {
		val c = context ?: return
		val (chaptersCount, freedBytes) = result
		val text = if (chaptersCount == 0 && freedBytes == 0L) {
			c.getString(R.string.no_chapters_deleted)
		} else {
			c.getString(
				R.string.chapters_deleted_pattern,
				c.resources.getQuantityStringSafe(R.plurals.chapters, chaptersCount, chaptersCount),
				FileSize.BYTES.format(c, freedBytes),
			)
		}
		Toast.makeText(c, text, Toast.LENGTH_SHORT).show()
	}
}

@Composable
private fun SpaceUsed(size: Long, totalSize: Long, availableSize: Long) {
	val context = LocalContext.current
	val colors = MaterialTheme.colorScheme
	fun shareOf(bytes: Long) = (bytes.toDouble() / totalSize.coerceAtLeast(1L)).toFloat().coerceIn(0f, 1f)
	Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
		Box(
			Modifier
				.fillMaxWidth()
				.height(16.dp)
				.clip(CircleShape)
				.background(colors.secondaryContainer),
		) {
			Box(
				Modifier
					.fillMaxWidth(shareOf(totalSize - availableSize))
					.fillMaxHeight()
					.background(colors.onSurfaceVariant),
			)
			Box(
				Modifier
					// A few megabytes on a large phone would be thinner than a pixel
					.widthIn(min = 4.dp)
					.fillMaxWidth(shareOf(size))
					.fillMaxHeight()
					.background(colors.onSurface),
			)
		}
		Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
			Text(
				text = stringResource(R.string.sheet_files_used, FileSize.BYTES.format(context, size)),
				style = MaterialTheme.typography.labelMedium,
			)
			Text(
				text = stringResource(R.string.sheet_files_free, FileSize.BYTES.format(context, availableSize)),
				style = MaterialTheme.typography.labelMedium,
			)
		}
	}
}
