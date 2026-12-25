package io.github.sanketdebnath.engawa.download.ui.list

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.util.FileSize
import io.github.sanketdebnath.engawa.download.ui.list.chapters.DownloadChapter
import io.github.sanketdebnath.engawa.explore.ui.cardColor
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import kotlin.math.roundToInt

internal interface DownloadActions {

	fun onClick(item: DownloadItemModel)

	fun onLongClick(item: DownloadItemModel)

	fun onExpand(item: DownloadItemModel)

	fun onCancel(item: DownloadItemModel)

	fun onPause(item: DownloadItemModel)

	fun onResume(item: DownloadItemModel)

	fun onSkip(item: DownloadItemModel)

	fun onSkipAll(item: DownloadItemModel)

	fun onRead(item: DownloadItemModel)

	fun onFreeSpace()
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
	val isActive = item.group == DownloadGroup.ACTIVE
	val chapters by item.chapters.collectAsStateWithLifecycle()
	val saved by item.saved.collectAsStateWithLifecycle()
	// The running download takes the colour of its source, with white on top
	val sourceColor = item.manga?.source?.takeIf { isActive && !isSelected }?.cardColor()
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
			modifier = Modifier.padding(if (isActive) 18.dp else 10.dp),
			verticalArrangement = Arrangement.spacedBy(10.dp),
		) {
			Row(
				horizontalArrangement = Arrangement.spacedBy(if (isActive) 18.dp else 14.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				DownloadCover(item, isLarge = isActive)
				Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
					DownloadTitle(item)
					if (isActive) {
						ActiveStatus(item, chapters, textColor ?: colors.onSurfaceVariant)
					} else {
						RowStatus(item, chapters, saved, textColor)
					}
				}
				if (item.group == DownloadGroup.READY && saved != null) {
					HeaderButton(R.drawable.ic_play, stringResource(R.string.read)) { actions.onRead(item) }
				}
				if (!isActive && !chapters.isNullOrEmpty()) {
					ExpandButton(item, actions)
				}
			}
			if (isActive) {
				ActiveButtons(item, canExpand = !chapters.isNullOrEmpty(), color = textColor ?: colors.onSurface, actions)
			}
			val shownChapters = chapters
			if (item.isExpanded && !shownChapters.isNullOrEmpty()) {
				Chapters(shownChapters, item.chaptersDownloaded)
			}
			if (!isActive) {
				DownloadCardButtons(item, actions)
			}
		}
	}
}

@Composable
private fun DownloadTitle(item: DownloadItemModel) {
	val title = item.manga?.title ?: stringResource(R.string.unknown)
	Text(
		text = if (item.group == DownloadGroup.STOPPED) stringResource(R.string.downloads_stopped, title) else title,
		style = if (item.group == DownloadGroup.ACTIVE) {
			MaterialTheme.typography.titleMedium.copy(fontSize = 21.sp, lineHeight = 25.sp)
		} else {
			MaterialTheme.typography.titleSmall
		},
		maxLines = 3,
		overflow = TextOverflow.Ellipsis,
	)
}

/** Where the running download is, how far along and for how long. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ActiveStatus(item: DownloadItemModel, chapters: List<DownloadChapter>?, color: Color) {
	val position = downloadPosition(item.max, item.progress, chapters?.size ?: 0)
	val place = if (position == null || chapters == null) {
		stringResource(R.string.manga_downloading_)
	} else {
		val number = chapters[position.chapter].number
		if (number == null) {
			stringResource(R.string.downloads_position_of, position.chapter + 1, chapters.size, position.page, position.pages)
		} else {
			stringResource(R.string.downloads_position, number, position.page, position.pages)
		}
	}
	Text(place, style = MaterialTheme.typography.bodyMedium, color = color)
	val modifier = Modifier
		.fillMaxWidth()
		.padding(vertical = 4.dp)
	if (item.isIndeterminate) {
		LinearWavyProgressIndicator(modifier = modifier, color = color, trackColor = color.copy(alpha = 0.3f))
	} else {
		LinearWavyProgressIndicator(
			progress = { item.percent.coerceIn(0f, 1f) },
			modifier = modifier,
			color = color,
			trackColor = color.copy(alpha = 0.3f),
		)
	}
	val time = when {
		item.isStuck -> stringResource(R.string.stuck)
		item.hasEta -> timeLeftText(item.eta - System.currentTimeMillis())
		else -> null
	}
	if (time != null) {
		Text(time, style = MaterialTheme.typography.bodyMedium, color = color)
	}
}

@Composable
private fun timeLeftText(millis: Long): String {
	val minutes = (millis / 60_000f).roundToInt()
	return when {
		minutes < 1 -> stringResource(R.string.downloads_left_soon)
		minutes < 60 -> pluralStringResource(R.plurals.downloads_left_minutes, minutes, minutes)
		else -> {
			val hours = (minutes / 60f).roundToInt()
			pluralStringResource(R.plurals.downloads_left_hours, hours, hours)
		}
	}
}

@Composable
private fun RowStatus(
	item: DownloadItemModel,
	chapters: List<DownloadChapter>?,
	saved: SavedDownload?,
	textColor: Color?,
) {
	val colors = MaterialTheme.colorScheme
	val muted = textColor ?: colors.onSurfaceVariant
	val count = chapters?.size ?: 0
	val status = when (item.group) {
		DownloadGroup.ACTIVE -> null
		DownloadGroup.UP_NEXT -> when {
			item.isPaused -> stringResource(R.string.paused)
			item.isWaitingForNetwork -> stringResource(R.string.downloads_waits_network)
			item.isWaitingForWifi -> stringResource(R.string.downloads_waits_wifi)
			count > 0 -> pluralStringResource(R.plurals.chapters, count, count)
			else -> stringResource(R.string.queued)
		}

		DownloadGroup.STOPPED -> item.error ?: stringResource(R.string.error_occurred)
		DownloadGroup.READY -> readyText(item, saved)
		DownloadGroup.CANCELLED -> stringResource(R.string.canceled)
	}
	if (status != null) {
		Text(status, style = MaterialTheme.typography.bodyMedium, color = muted, maxLines = 6)
	}
	val free = item.lowSpaceBytes
	if (free != null) {
		Text(
			text = stringResource(R.string.downloads_low_space, FileSize.BYTES.format(LocalContext.current, free)),
			style = MaterialTheme.typography.titleSmall,
			color = textColor ?: colors.error,
		)
	}
}

@Composable
private fun readyText(item: DownloadItemModel, saved: SavedDownload?): String {
	val count = saved?.chapters ?: item.chaptersDownloaded
	val chapterText = if (count > 0) pluralStringResource(R.plurals.chapters, count, count) else null
	val size = saved?.let { FileSize.BYTES.format(LocalContext.current, it.bytes) }
	return listOfNotNull(chapterText, size).joinToString().ifEmpty { stringResource(R.string.download_complete) }
}

@Composable
private fun ExpandButton(item: DownloadItemModel, actions: DownloadActions) = HeaderButton(
	icon = if (item.isExpanded) R.drawable.ic_expand_less else R.drawable.ic_expand_more,
	label = stringResource(if (item.isExpanded) R.string.collapse else R.string.expand),
	onClick = { actions.onExpand(item) },
)

/** Pausing is what one comes here for, so it gets the width. The card has its own colour, so the button only tints it. */
@Composable
private fun ActiveButtons(item: DownloadItemModel, canExpand: Boolean, color: Color, actions: DownloadActions) {
	val buttons = downloadButtons(item)
	Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
		if (buttons.pause) {
			Surface(
				onClick = { actions.onPause(item) },
				modifier = Modifier.weight(1f),
				shape = CircleShape,
				color = color.copy(alpha = 0.2f),
				contentColor = color,
			) {
				Row(
					modifier = Modifier.padding(14.dp),
					horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
					verticalAlignment = Alignment.CenterVertically,
				) {
					Icon(painterResource(R.drawable.ic_action_pause), contentDescription = null, Modifier.size(20.dp))
					Text(stringResource(R.string.pause), style = MaterialTheme.typography.labelLarge)
				}
			}
		} else {
			Spacer(Modifier.weight(1f))
		}
		if (canExpand) {
			ExpandButton(item, actions)
		}
		if (buttons.cancel) {
			HeaderButton(R.drawable.ic_close, stringResource(android.R.string.cancel)) { actions.onCancel(item) }
		}
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DownloadCardButtons(item: DownloadItemModel, actions: DownloadActions) {
	val buttons = downloadButtons(item)
	val canFreeSpace = item.lowSpaceBytes != null
	if (buttons == DownloadButtons() && !canFreeSpace) {
		return
	}
	FlowRow(
		modifier = Modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
		verticalArrangement = Arrangement.spacedBy(6.dp),
	) {
		if (canFreeSpace) {
			TonalButton(stringResource(R.string.downloads_free_space), { actions.onFreeSpace() })
		}
		if (buttons.pause) {
			TonalButton(stringResource(R.string.pause), { actions.onPause(item) })
		}
		if (buttons.resume) {
			val title = if (item.error == null) R.string.resume else R.string.try_again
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
