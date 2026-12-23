package org.koitharu.kotatsu.search.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.library.ui.Cover
import org.koitharu.kotatsu.list.ui.model.MangaListModel

/** A cover in a row that scrolls sideways. */
@Composable
fun FoundCover(
	item: MangaListModel,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	support: String? = null,
	isSelected: Boolean = false,
	onLongClick: (() -> Unit)? = null,
) {
	val colors = MaterialTheme.colorScheme
	val corner by animateDpAsState(if (isSelected) 36.dp else 24.dp, label = "foundCorner")
	val shape = RoundedCornerShape(corner)
	Column(
		modifier = modifier
			.width(116.dp)
			.clip(RoundedCornerShape(topStart = corner, topEnd = corner))
			.combinedClickable(
				role = Role.Button,
				onLongClickLabel = if (onLongClick != null) stringResource(R.string.deck_select) else null,
				onLongClick = onLongClick,
				onClick = onClick,
			)
			.semantics { selected = isSelected },
		verticalArrangement = Arrangement.spacedBy(6.dp),
	) {
		Cover(
			item = item,
			modifier = Modifier
				.fillMaxWidth()
				.aspectRatio(116f / 150f)
				.clip(shape)
				.then(if (isSelected) Modifier.border(4.dp, colors.onSurface, shape) else Modifier),
			showTitleOnError = false,
		)
		Text(
			text = item.title,
			style = MaterialTheme.typography.labelMedium,
			maxLines = 2,
			overflow = TextOverflow.Ellipsis,
		)
		if (support != null) {
			Text(
				text = support,
				style = MaterialTheme.typography.bodySmall,
				color = colors.onSurfaceVariant,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
			)
		}
	}
}
