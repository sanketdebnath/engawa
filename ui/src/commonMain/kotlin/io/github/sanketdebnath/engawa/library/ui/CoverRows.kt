package io.github.sanketdebnath.engawa.library.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.model.displayTitle
import io.github.sanketdebnath.engawa.core.model.genreNames
import io.github.sanketdebnath.engawa.list.domain.ReadingProgress
import io.github.sanketdebnath.engawa.list.ui.model.MangaCompactListModel
import io.github.sanketdebnath.engawa.list.ui.model.MangaDetailedListModel
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.deck_new_count
import io.github.sanketdebnath.engawa.ui.resources.deck_select
import io.github.sanketdebnath.engawa.ui.resources.favourites
import io.github.sanketdebnath.engawa.ui.resources.ic_heart
import io.github.sanketdebnath.engawa.ui.resources.ic_save_ok
import io.github.sanketdebnath.engawa.ui.resources.on_device
import io.github.sanketdebnath.engawa.ui.resources.percent_string_pattern
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The "List" look: a small cover, the title and its genres. */
@Composable
fun CompactCoverRow(
	item: MangaCompactListModel,
	isSelected: Boolean,
	onClick: () -> Unit,
	onLongClick: () -> Unit,
) = SelectableRow(isSelected, onClick, onLongClick) {
	Cover(
		item = item,
		modifier = Modifier
			.size(48.dp, 69.dp)
			.clip(RoundedCornerShape(14.dp)),
		showTitleOnError = false,
	)
	Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
		RowTitle(item.title)
		SupportText(item.subtitle.ifEmpty { item.source.displayTitle() }, maxLines = 1)
	}
	NewCount(item.counter)
}

/** The "Details" look: a larger cover with everything the list knows about the manga. */
@Composable
fun DetailedCoverRow(
	item: MangaDetailedListModel,
	isSelected: Boolean,
	onClick: () -> Unit,
	onLongClick: () -> Unit,
) = SelectableRow(isSelected, onClick, onLongClick) {
	Cover(
		item = item,
		modifier = Modifier
			.size(84.dp, 120.dp)
			.clip(RoundedCornerShape(18.dp)),
		showTitleOnError = false,
	)
	Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
		RowTitle(item.title)
		item.subtitle?.let { SupportText(it, maxLines = 1) }
		if (item.manga.tags.isNotEmpty()) {
			SupportText(item.manga.genreNames.joinToString(), maxLines = 2)
		}
		Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
			item.progress?.takeIf { it.isValid() }?.let { progress ->
				Text(
					text = stringResource(
						Res.string.percent_string_pattern,
						ReadingProgress.percentToString(progress.percent),
					),
					style = MaterialTheme.typography.labelMedium,
				)
			}
			if (item.isFavorite) {
				StateIcon(Res.drawable.ic_heart, stringResource(Res.string.favourites))
			}
			if (item.isSaved) {
				StateIcon(Res.drawable.ic_save_ok, stringResource(Res.string.on_device))
			}
		}
	}
	NewCount(item.counter)
}

@Composable
private fun SelectableRow(
	isSelected: Boolean,
	onClick: () -> Unit,
	onLongClick: () -> Unit,
	content: @Composable RowScope.() -> Unit,
) {
	val colors = MaterialTheme.colorScheme
	val corner by animateDpAsState(if (isSelected) 34.dp else 22.dp, label = "rowCorner")
	val shape = RoundedCornerShape(corner)
	Surface(
		modifier = Modifier
			.fillMaxWidth()
			.clip(shape)
			.combinedClickable(
				role = Role.Button,
				onLongClickLabel = stringResource(Res.string.deck_select),
				onLongClick = onLongClick,
				onClick = onClick,
			)
			.semantics { selected = isSelected },
		shape = shape,
		color = if (isSelected) colors.onSurface else colors.surfaceContainerLow,
		contentColor = if (isSelected) colors.surface else colors.onSurface,
	) {
		Row(
			modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 8.dp, end = 16.dp),
			horizontalArrangement = Arrangement.spacedBy(14.dp),
			verticalAlignment = Alignment.CenterVertically,
			content = content,
		)
	}
}

@Composable
private fun RowTitle(title: String) {
	Text(
		text = title,
		style = MaterialTheme.typography.titleSmall,
		maxLines = 2,
		overflow = TextOverflow.Ellipsis,
	)
}

@Composable
private fun SupportText(text: String, maxLines: Int) {
	val colors = MaterialTheme.colorScheme
	Text(
		text = text,
		style = MaterialTheme.typography.bodyMedium,
		// The muted colour is only readable on the row at rest, not on a selected one
		color = if (LocalContentColor.current == colors.surface) colors.surface else colors.onSurfaceVariant,
		maxLines = maxLines,
		overflow = TextOverflow.Ellipsis,
	)
}

@Composable
private fun StateIcon(icon: DrawableResource, label: String) {
	Icon(painterResource(icon), contentDescription = label, Modifier.size(20.dp))
}

@Composable
private fun NewCount(count: Int) {
	if (count <= 0) {
		return
	}
	Surface(
		shape = CircleShape,
		color = MaterialTheme.colorScheme.secondaryContainer,
		contentColor = MaterialTheme.colorScheme.onSurface,
	) {
		Box(Modifier.heightIn(min = 30.dp), contentAlignment = Alignment.Center) {
			Text(
				text = stringResource(Res.string.deck_new_count, count),
				modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
				style = MaterialTheme.typography.labelMedium,
			)
		}
	}
}
