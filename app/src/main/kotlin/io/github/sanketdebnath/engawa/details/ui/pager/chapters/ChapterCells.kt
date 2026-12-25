package io.github.sanketdebnath.engawa.details.ui.pager.chapters

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.details.ui.model.ChapterListItem

@Composable
fun SelectableChapterRow(
	row: ChapterSheetRow.Chapter,
	isSelected: Boolean,
	onClick: () -> Unit,
	onLongClick: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val item = row.item
	val support = listOfNotNull(
		item.uploadDate?.toString(),
		item.chapter.scanlator?.takeIf { it.isNotBlank() },
	).joinToString()
	ChapterSurface(
		item = item,
		isSelected = isSelected,
		shape = if (isSelected) {
			RoundedCornerShape(24.dp)
		} else {
			Corners.column(row.index, row.groupSize, 24.dp).toShape()
		},
		onClick = onClick,
		onLongClick = onLongClick,
		modifier = modifier,
	) {
		Row(
			modifier = Modifier
				.heightIn(min = 60.dp)
				.padding(horizontal = 14.dp, vertical = 8.dp),
			horizontalArrangement = Arrangement.spacedBy(12.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			item.chapter.numberString()?.let { number ->
				Text(
					text = number,
					modifier = Modifier.widthIn(min = 38.dp),
					style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
					maxLines = 1,
				)
			}
			Column(Modifier.weight(1f)) {
				Text(
					text = item.getTitle(LocalResources.current),
					style = MaterialTheme.typography.labelLarge,
					maxLines = 2,
					overflow = TextOverflow.Ellipsis,
				)
				if (support.isNotEmpty()) {
					Text(
						text = support,
						style = MaterialTheme.typography.bodySmall,
						maxLines = 1,
						overflow = TextOverflow.Ellipsis,
					)
				}
			}
			ChapterMarks(item, 20.dp)
		}
	}
}

@Composable
fun SelectableChapterCell(
	item: ChapterListItem,
	isSelected: Boolean,
	onClick: () -> Unit,
	onLongClick: () -> Unit,
) {
	val title = item.getTitle(LocalResources.current)
	ChapterSurface(
		item = item,
		isSelected = isSelected,
		shape = RoundedCornerShape(if (isSelected) 24.dp else 16.dp),
		onClick = onClick,
		onLongClick = onLongClick,
	) {
		Column(
			modifier = Modifier
				.heightIn(min = 64.dp)
				.padding(6.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
		) {
			Text(
				text = item.chapter.numberString() ?: "?",
				modifier = Modifier.semantics { contentDescription = title },
				style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
				maxLines = 1,
			)
			Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { ChapterMarks(item, 14.dp) }
		}
	}
}

@Composable
private fun ChapterSurface(
	item: ChapterListItem,
	isSelected: Boolean,
	shape: Shape,
	onClick: () -> Unit,
	onLongClick: () -> Unit,
	modifier: Modifier = Modifier,
	content: @Composable () -> Unit,
) {
	val colors = MaterialTheme.colorScheme
	Surface(
		modifier = modifier
			.fillMaxWidth()
			.clip(shape)
			.combinedClickable(
				role = Role.Button,
				onLongClickLabel = stringResource(R.string.deck_select),
				onLongClick = onLongClick,
				onClick = onClick,
			)
			.semantics { selected = isSelected },
		shape = shape,
		color = when {
			isSelected -> colors.onSurface
			item.isCurrent -> colors.secondaryContainer
			else -> colors.surfaceContainerHigh
		},
		contentColor = when {
			isSelected -> colors.surface
			item.isCurrent || item.isUnread -> colors.onSurface
			else -> colors.onSurfaceVariant
		},
		content = content,
	)
}

@Composable
private fun ChapterMarks(item: ChapterListItem, size: Dp) {
	if (item.isCurrent) {
		ChapterMark(R.drawable.ic_current_chapter, stringResource(R.string.sheet_chapter_current), size)
	}
	if (item.isNew) {
		ChapterMark(R.drawable.ic_new, stringResource(R.string._new), size)
	}
	if (item.isBookmarked) {
		ChapterMark(R.drawable.ic_bookmark, stringResource(R.string.bookmarks), size)
	}
	if (item.isDownloaded) {
		ChapterMark(R.drawable.ic_save_ok, stringResource(R.string.on_device), size)
	}
}

@Composable
private fun ChapterMark(icon: Int, label: String, size: Dp) {
	Icon(painterResource(icon), contentDescription = label, modifier = Modifier.size(size))
}
