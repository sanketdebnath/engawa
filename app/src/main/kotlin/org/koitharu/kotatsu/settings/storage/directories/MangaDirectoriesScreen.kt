package org.koitharu.kotatsu.settings.storage.directories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.PrimaryButton
import org.koitharu.kotatsu.core.util.FileSize
import org.koitharu.kotatsu.settings.sources.catalog.SourceScreen

@Composable
fun MangaDirectoriesScreen(
	items: List<DirectoryConfigModel>,
	isLoading: Boolean,
	onBack: () -> Unit,
	onAddClick: () -> Unit,
	onRemoveClick: (DirectoryConfigModel) -> Unit,
) {
	SourceScreen(title = stringResource(R.string.folders_title), onBack = onBack) {
		if (isLoading) {
			LinearProgressIndicator(Modifier.fillMaxWidth())
		}
		val bottomInset = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding()
		LazyColumn(
			modifier = Modifier.fillMaxSize(),
			contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomInset + 24.dp),
			verticalArrangement = Arrangement.spacedBy(3.dp),
		) {
			itemsIndexed(items, key = { _, item -> item.path.absolutePath }) { index, item ->
				DirectoryCard(item, Corners.column(index, items.size, 26.dp), onRemoveClick)
			}
			item("add") {
				PrimaryButton(
					title = stringResource(R.string.folders_add),
					onClick = onAddClick,
					modifier = Modifier
						.fillMaxWidth()
						.padding(top = 19.dp),
					icon = R.drawable.ic_add,
				)
			}
		}
	}
}

@Composable
private fun DirectoryCard(
	item: DirectoryConfigModel,
	corners: Corners,
	onRemoveClick: (DirectoryConfigModel) -> Unit,
) {
	val colors = MaterialTheme.colorScheme
	Surface(
		modifier = Modifier
			.fillMaxWidth()
			.semantics(mergeDescendants = true) { selected = item.isDefault },
		shape = corners.toShape(),
		color = colors.surfaceContainerLow,
	) {
		Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
			Row(
				horizontalArrangement = Arrangement.spacedBy(14.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				Icon(painterResource(R.drawable.ic_storage), contentDescription = null)
				DirectoryText(item, Modifier.weight(1f))
				if (item.isDefault) {
					Icon(painterResource(R.drawable.ic_check), contentDescription = null)
				}
				if (!item.isAppPrivate) {
					IconButton(onClick = { onRemoveClick(item) }, enabled = !item.isDefault) {
						Icon(painterResource(R.drawable.ic_close), stringResource(R.string.remove))
					}
				}
			}
			LinearProgressIndicator(
				progress = { (item.size.toFloat() / item.available.coerceAtLeast(1)).coerceIn(0f, 1f) },
				modifier = Modifier.fillMaxWidth(),
				color = colors.onSurface,
				trackColor = colors.secondaryContainer,
			)
		}
	}
}

@Composable
private fun DirectoryText(item: DirectoryConfigModel, modifier: Modifier) {
	val colors = MaterialTheme.colorScheme
	Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
		Text(item.title, style = MaterialTheme.typography.titleSmall)
		Text(item.path.absolutePath, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
		Text(
			text = stringResource(
				R.string.available_pattern,
				FileSize.BYTES.format(LocalContext.current, item.available),
			),
			style = MaterialTheme.typography.bodyMedium,
			color = colors.onSurfaceVariant,
		)
		if (item.isDefault) {
			Text(stringResource(R.string.download_default_directory), style = MaterialTheme.typography.labelLarge)
		}
		if (!item.isAccessible) {
			Text(
				text = stringResource(R.string.no_write_permission_to_file),
				style = MaterialTheme.typography.bodyMedium,
				color = colors.error,
			)
		}
		if (item.isAppPrivate) {
			Text(stringResource(R.string.private_app_directory_warning), style = MaterialTheme.typography.bodyMedium)
		}
	}
}
