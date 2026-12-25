package io.github.sanketdebnath.engawa.download.ui.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.download.ui.list.chapters.DownloadChapter
import io.github.sanketdebnath.engawa.library.ui.Cover

private val ChaptersMaxHeight = 240.dp

@Composable
internal fun DownloadCover(item: DownloadItemModel, isLarge: Boolean) {
	val manga = item.manga
	val modifier = Modifier
		.size(width = if (isLarge) 118.dp else 44.dp, height = if (isLarge) 169.dp else 62.dp)
		.clip(RoundedCornerShape(if (isLarge) 28.dp else 14.dp))
	if (manga != null) {
		Cover(manga, manga.coverUrl, modifier)
	} else {
		Surface(modifier, color = MaterialTheme.colorScheme.surfaceContainerHigh) {}
	}
}

@Composable
internal fun Chapters(chapters: List<DownloadChapter>, downloaded: Int) {
	val state = rememberLazyListState()
	val offset = with(LocalDensity.current) { (ChaptersMaxHeight / 3).roundToPx() }
	LaunchedEffect(chapters, downloaded) {
		state.scrollToItem(downloaded.coerceIn(chapters.indices), -offset)
	}
	LazyColumn(
		state = state,
		modifier = Modifier
			.fillMaxWidth()
			.heightIn(max = ChaptersMaxHeight),
	) {
		items(chapters.size) { index ->
			val chapter = chapters[index]
			Row(
				modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
				horizontalArrangement = Arrangement.spacedBy(14.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				Text(chapter.number.orEmpty(), style = MaterialTheme.typography.labelSmall)
				Text(
					text = chapter.name,
					modifier = Modifier.weight(1f),
					style = MaterialTheme.typography.bodySmall,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
				)
				if (chapter.isDownloaded) {
					Icon(
						painter = painterResource(R.drawable.ic_check),
						contentDescription = stringResource(R.string.download_complete),
						modifier = Modifier.size(18.dp),
					)
				}
			}
		}
	}
}
