package io.github.sanketdebnath.engawa.details.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.details.ui.model.ChapterListItem
import io.github.sanketdebnath.engawa.ui.resources._new
import io.github.sanketdebnath.engawa.ui.resources.bookmarks
import io.github.sanketdebnath.engawa.ui.resources.ic_bookmark
import io.github.sanketdebnath.engawa.ui.resources.ic_save_ok
import io.github.sanketdebnath.engawa.ui.resources.on_device
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import io.github.sanketdebnath.engawa.ui.resources.Res as R

/** Says at the end of a chapter's row whether it is new, has a bookmark or is stored on the device. */
@Composable
fun ChapterMarks(item: ChapterListItem) {
	if (item.isNew) {
		Text(
			text = stringResource(R.string._new),
			style = MaterialTheme.typography.labelMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
	}
	if (item.isBookmarked) {
		Mark(R.drawable.ic_bookmark, stringResource(R.string.bookmarks))
	}
	if (item.isDownloaded) {
		Mark(R.drawable.ic_save_ok, stringResource(R.string.on_device))
	}
}

@Composable
private fun Mark(icon: DrawableResource, label: String) {
	Icon(
		painter = painterResource(icon),
		contentDescription = label,
		modifier = Modifier.size(20.dp),
		tint = MaterialTheme.colorScheme.onSurfaceVariant,
	)
}
