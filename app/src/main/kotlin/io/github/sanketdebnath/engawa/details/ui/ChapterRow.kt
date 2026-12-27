package io.github.sanketdebnath.engawa.details.ui

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.details.ui.model.ChapterListItem

/** The chapters of a manga in reading order, split into what is left and what is behind the reader. */
data class ChapterGroups(
	val unread: List<ChapterListItem>,
	val read: List<ChapterListItem>,
) {

	/** Read chapters fold away while there is something left to read. */
	fun shown(isReadShown: Boolean, isReversed: Boolean): List<ChapterListItem> = when {
		unread.isEmpty() -> read
		!isReadShown -> unread
		// The chapter behind the reader comes first, whichever way the list runs
		else -> unread + if (isReversed) read else read.asReversed()
	}
}

/** A finished manga has nothing left to read, although its last chapter still counts as the current one. */
fun List<ChapterListItem>.toChapterGroups(isFinished: Boolean): ChapterGroups {
	val (unread, read) = partition { it.isUnread && !isFinished }
	return ChapterGroups(unread, read)
}

/**
 * @param currentPage where the reader stopped, counted from 0. Only the chapter in progress shows it.
 * @param isWide puts the date beside the name instead of below it
 */
@Composable
fun ChapterRow(
	item: ChapterListItem,
	isFinished: Boolean,
	currentPage: Int?,
	corners: Corners,
	onClick: () -> Unit,
	onLongClick: () -> Unit,
	modifier: Modifier = Modifier,
	isWide: Boolean = false,
) {
	val colors = MaterialTheme.colorScheme
	val isInProgress = item.isCurrent && !isFinished
	val support = if (isInProgress && currentPage != null) {
		stringResource(R.string.deck_page, currentPage + 1)
	} else {
		listOfNotNull(
			item.uploadDate?.toString(),
			item.chapter.scanlator?.takeIf { it.isNotBlank() },
		).joinToString()
	}
	// PressableSurface has no long press, which selects chapters
	val shape = corners.toShape()
	Surface(
		modifier = modifier
			.fillMaxWidth()
			.clip(shape)
			.combinedClickable(
				role = Role.Button,
				onLongClickLabel = stringResource(R.string.deck_select),
				onLongClick = onLongClick,
				onClick = onClick,
			),
		shape = shape,
		color = if (isInProgress) colors.secondaryContainer else colors.surfaceContainerHigh,
		contentColor = if (item.isUnread && !isFinished) colors.onSurface else colors.onSurfaceVariant,
	) {
		Row(
			modifier = Modifier
				.heightIn(min = 60.dp)
				.padding(horizontal = 14.dp, vertical = 8.dp),
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(12.dp),
		) {
			item.chapter.numberString()?.let { number ->
				Text(
					text = number,
					modifier = Modifier.widthIn(min = 38.dp),
					style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, fontFeatureSettings = "tnum"),
					maxLines = 1,
				)
			}
			Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
				Text(
					text = item.getTitle(LocalResources.current),
					style = MaterialTheme.typography.labelLarge,
					maxLines = 2,
					overflow = TextOverflow.Ellipsis,
				)
				if (!isWide && support.isNotEmpty()) {
					Support(support)
				}
			}
			if (isWide && support.isNotEmpty()) {
				Support(support, Modifier.widthIn(max = 260.dp))
			}
			ChapterMarks(item)
		}
	}
}

@Composable
private fun Support(text: String, modifier: Modifier = Modifier) {
	Text(
		text = text,
		modifier = modifier,
		style = MaterialTheme.typography.bodySmall,
		color = MaterialTheme.colorScheme.onSurfaceVariant,
		maxLines = 1,
		overflow = TextOverflow.Ellipsis,
	)
}

@Composable
private fun ChapterMarks(item: ChapterListItem) {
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
private fun Mark(icon: Int, label: String) {
	Icon(
		painter = painterResource(icon),
		contentDescription = label,
		modifier = Modifier.size(20.dp),
		tint = MaterialTheme.colorScheme.onSurfaceVariant,
	)
}
