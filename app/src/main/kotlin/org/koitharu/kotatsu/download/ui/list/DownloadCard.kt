package org.koitharu.kotatsu.download.ui.list

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.work.WorkInfo
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.ui.compose.TonalButton
import org.koitharu.kotatsu.download.ui.list.chapters.DownloadChapter
import org.koitharu.kotatsu.explore.ui.cardColor
import org.koitharu.kotatsu.library.ui.Cover
import org.koitharu.kotatsu.library.ui.HeaderButton
import org.koitharu.kotatsu.parsers.util.format

private val ChaptersMaxHeight = 240.dp

internal interface DownloadActions {

	fun onClick(item: DownloadItemModel)

	fun onLongClick(item: DownloadItemModel)

	fun onExpand(item: DownloadItemModel)

	fun onCancel(item: DownloadItemModel)

	fun onPause(item: DownloadItemModel)

	fun onResume(item: DownloadItemModel)

	fun onSkip(item: DownloadItemModel)

	fun onSkipAll(item: DownloadItemModel)
}

/** A running download leads with a large cover, the others are rows. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DownloadCard(
	item: DownloadItemModel,
	shape: Shape,
	isSelected: Boolean,
	actions: DownloadActions,
	modifier: Modifier = Modifier,
) {
	val colors = MaterialTheme.colorScheme
	val isRunning = item.workState == WorkInfo.State.RUNNING
	val chapters by item.chapters.collectAsStateWithLifecycle()
	// The running download takes the colour of its source, with white on top
	val sourceColor = item.manga?.source?.takeIf { isRunning && !isSelected }?.cardColor()
	// What all text uses when the card is not on its usual ground
	val textColor = when {
		isSelected -> colors.surface
		sourceColor != null -> Color.White
		else -> null
	}
	Surface(
		modifier = modifier
			.fillMaxWidth()
			.clip(shape)
			.combinedClickable(onClick = { actions.onClick(item) }, onLongClick = { actions.onLongClick(item) })
			.semantics { selected = isSelected },
		shape = shape,
		color = if (isSelected) colors.onSurface else sourceColor ?: colors.surfaceContainerLow,
		contentColor = textColor ?: colors.onSurface,
	) {
		Column(
			modifier = Modifier.padding(if (isRunning) 18.dp else 10.dp),
			verticalArrangement = Arrangement.spacedBy(10.dp),
		) {
			Row(
				horizontalArrangement = Arrangement.spacedBy(if (isRunning) 18.dp else 14.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				DownloadCover(item, width = if (isRunning) 118.dp else 44.dp, height = if (isRunning) 169.dp else 62.dp)
				Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
					Text(
						text = item.manga?.title ?: stringResource(R.string.unknown),
						style = if (isRunning) {
							MaterialTheme.typography.titleMedium.copy(fontSize = 21.sp, lineHeight = 25.sp)
						} else {
							MaterialTheme.typography.titleSmall
						},
						maxLines = 2,
						overflow = TextOverflow.Ellipsis,
					)
					DownloadStatus(item, textColor)
				}
				if (!chapters.isNullOrEmpty()) {
					HeaderButton(
						icon = if (item.isExpanded) R.drawable.ic_expand_less else R.drawable.ic_expand_more,
						label = stringResource(if (item.isExpanded) R.string.collapse else R.string.expand),
						onClick = { actions.onExpand(item) },
					)
				}
			}
			if (isRunning) {
				DownloadProgress(item, textColor ?: colors.onSurfaceVariant)
			}
			val shownChapters = chapters
			if (item.isExpanded && !shownChapters.isNullOrEmpty()) {
				Chapters(shownChapters, item.chaptersDownloaded)
			}
			DownloadCardButtons(item, actions)
		}
	}
}

@Composable
private fun DownloadCover(item: DownloadItemModel, width: Dp, height: Dp) {
	val shape = RoundedCornerShape(if (width > 60.dp) 28.dp else 14.dp)
	val manga = item.manga
	val modifier = Modifier
		.size(width, height)
		.clip(shape)
	if (manga != null) {
		Cover(manga, manga.coverUrl, modifier)
	} else {
		Surface(modifier, color = MaterialTheme.colorScheme.surfaceContainerHigh) {}
	}
}

@Composable
private fun DownloadStatus(item: DownloadItemModel, textColor: Color?) {
	val colors = MaterialTheme.colorScheme
	val muted = textColor ?: colors.onSurfaceVariant
	val status = when (item.workState) {
		WorkInfo.State.ENQUEUED,
		WorkInfo.State.BLOCKED -> R.string.queued

		WorkInfo.State.RUNNING -> if (item.isPaused) R.string.paused else R.string.manga_downloading_
		WorkInfo.State.SUCCEEDED -> R.string.download_complete
		WorkInfo.State.FAILED -> R.string.error_occurred
		WorkInfo.State.CANCELLED -> R.string.canceled
	}
	Text(stringResource(status), style = MaterialTheme.typography.bodyMedium, color = muted)
	val error = when (item.workState) {
		WorkInfo.State.RUNNING -> item.error.takeIf { item.isPaused }
		WorkInfo.State.FAILED -> item.error
		else -> null
	}
	if (error != null) {
		Text(
			text = error,
			style = MaterialTheme.typography.titleSmall,
			color = textColor ?: colors.error,
			maxLines = 4,
			overflow = TextOverflow.Ellipsis,
		)
		return
	}
	val details = when (item.workState) {
		WorkInfo.State.RUNNING -> when {
			item.isPaused -> null
			item.isStuck -> stringResource(R.string.stuck)
			else -> item.getEtaString()?.toString()
		}

		WorkInfo.State.SUCCEEDED -> item.chaptersDownloaded.takeIf { it > 0 }?.let {
			pluralStringResource(R.plurals.chapters, it, it)
		}

		WorkInfo.State.ENQUEUED,
		WorkInfo.State.BLOCKED,
		WorkInfo.State.FAILED,
		WorkInfo.State.CANCELLED -> null
	}
	if (details != null) {
		Text(details, style = MaterialTheme.typography.bodyMedium, color = muted)
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DownloadProgress(item: DownloadItemModel, color: Color) {
	Row(
		horizontalArrangement = Arrangement.spacedBy(10.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		val modifier = Modifier.weight(1f)
		if (item.isIndeterminate) {
			LinearWavyProgressIndicator(modifier = modifier, color = color)
		} else {
			LinearWavyProgressIndicator(
				progress = { item.percent.coerceIn(0f, 1f) },
				modifier = modifier,
				color = color,
				// A paused download lies still
				amplitude = { if (item.isPaused) 0f else 1f },
			)
		}
		Text(
			text = stringResource(R.string.percent_string_pattern, (item.percent * 100f).format(1)),
			style = MaterialTheme.typography.bodyMedium,
		)
	}
}

@Composable
private fun Chapters(chapters: List<DownloadChapter>, downloaded: Int) {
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DownloadCardButtons(item: DownloadItemModel, actions: DownloadActions) {
	val buttons = downloadButtons(item)
	if (buttons == DownloadButtons()) {
		return
	}
	FlowRow(
		modifier = Modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
		verticalArrangement = Arrangement.spacedBy(6.dp),
	) {
		if (buttons.pause) {
			TonalButton(stringResource(R.string.pause), { actions.onPause(item) })
		}
		if (buttons.resume) {
			val title = if (item.error == null) R.string.resume else R.string.retry
			TonalButton(stringResource(title), { actions.onResume(item) })
		}
		if (buttons.skip) {
			TonalButton(stringResource(R.string.skip), { actions.onSkip(item) })
			TonalButton(stringResource(R.string.skip_all), { actions.onSkipAll(item) })
		}
		if (buttons.cancel) {
			TonalButton(stringResource(android.R.string.cancel), { actions.onCancel(item) })
		}
	}
}
