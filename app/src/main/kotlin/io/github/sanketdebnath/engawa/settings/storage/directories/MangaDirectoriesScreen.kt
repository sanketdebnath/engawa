package io.github.sanketdebnath.engawa.settings.storage.directories

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.util.FileSize
import io.github.sanketdebnath.engawa.library.ui.hasRoomForPane
import io.github.sanketdebnath.engawa.settings.sources.catalog.SourceScreen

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
		val isTablet = LocalConfiguration.current.let { hasRoomForPane(it.screenWidthDp, it.screenHeightDp) }
		LazyVerticalGrid(
			columns = if (isTablet) GridCells.Adaptive(400.dp) else GridCells.Fixed(1),
			modifier = Modifier.fillMaxSize(),
			contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomInset + 24.dp),
			horizontalArrangement = Arrangement.spacedBy(22.dp),
			verticalArrangement = Arrangement.spacedBy(22.dp),
		) {
			items(items, key = { it.path.absolutePath }) { item ->
				DirectoryCard(item, Corners(34.dp), onRemoveClick)
			}
			item("add") {
				TonalButton(
					title = stringResource(R.string.folders_add),
					onClick = onAddClick,
					modifier = Modifier.fillMaxWidth(),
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
		Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
			Row(
				horizontalArrangement = Arrangement.spacedBy(14.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				Box(
					modifier = Modifier
						.size(56.dp)
						.background(colors.secondaryContainer, RoundedCornerShape(20.dp)),
					contentAlignment = Alignment.Center,
				) {
					val icon = if (item.isAppPrivate) R.drawable.ic_phone else R.drawable.ic_folder_file
					Icon(painterResource(icon), contentDescription = null, Modifier.size(28.dp))
				}
				DirectoryText(item, Modifier.weight(1f))
				if (item.isDefault) {
					Icon(painterResource(R.drawable.ic_check_circle), contentDescription = null)
				}
				if (!item.isAppPrivate) {
					IconButton(onClick = { onRemoveClick(item) }, enabled = !item.isDefault) {
						Icon(painterResource(R.drawable.ic_close), stringResource(R.string.remove))
					}
				}
			}
			LinearProgressIndicator(
				progress = { 1f - item.available.toFloat() / item.total.coerceAtLeast(1) },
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

@Composable
private fun DirectoryText(item: DirectoryConfigModel, modifier: Modifier) {
	val colors = MaterialTheme.colorScheme
	Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
		Text(item.title, style = MaterialTheme.typography.titleSmall)
		val count = if (item.mangaCount > 0) {
			pluralStringResource(R.plurals.manga_count, item.mangaCount, item.mangaCount)
		} else {
			stringResource(R.string.no_manga_found)
		}
		val free = stringResource(R.string.size_free, FileSize.BYTES.format(LocalContext.current, item.available))
		Text("$count, $free", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
		// The path of the app's own folder says nothing to a reader, a picked one tells two apart
		if (!item.isAppPrivate) {
			Text(item.path.absolutePath, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
		}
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
