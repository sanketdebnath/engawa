package io.github.sanketdebnath.engawa.favourites.ui.categories

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.keepWordsWhole
import io.github.sanketdebnath.engawa.favourites.domain.model.Cover
import io.github.sanketdebnath.engawa.ui.resources.create_category
import io.github.sanketdebnath.engawa.ui.resources.empty
import io.github.sanketdebnath.engawa.ui.resources.ic_add
import io.github.sanketdebnath.engawa.ui.resources.manga_count
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import io.github.sanketdebnath.engawa.ui.resources.Res as R

private const val COVER_RATIO = 80f / 115f
private val CoverWidth = 80.dp
private val TileHeight = 222.dp
private val TileShape = RoundedCornerShape(34.dp)

class TileMark(val icon: DrawableResource,val label: String)

/**
 * @param corner the button in the top corner, for what can be done to this category
 * @param handle drags the tile to another place
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CategoryTile(
	title: String,
	mangaCount: Int,
	covers: List<Cover>,
	isSelected: Boolean,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	onLongClick: (() -> Unit)? = null,
	marks: List<TileMark> = emptyList(),
	corner: (@Composable () -> Unit)? = null,
	handle: (@Composable () -> Unit)? = null,
) {
	val colors = MaterialTheme.colorScheme
	Surface(
		modifier = modifier
			.fillMaxWidth()
			.clip(TileShape)
			.combinedClickable(onClick = onClick, onLongClick = onLongClick)
			.semantics { selected = isSelected },
		shape = TileShape,
		color = if (isSelected) colors.onSurface else colors.surfaceContainerLow,
		contentColor = if (isSelected) colors.surface else colors.onSurface,
	) {
		Box {
			Column(Modifier.heightIn(min = TileHeight)) {
				Box(
					modifier = Modifier
						.fillMaxWidth()
						.height(151.dp)
						.clipToBounds(),
					contentAlignment = Alignment.Center,
				) {
					CoverFan(covers, CoverWidth, COVER_RATIO, sideDrop = 6.dp, cornerRadius = 13.dp)
				}
				Row(
					modifier = Modifier
						.padding(start = 18.dp, end = 4.dp, bottom = 12.dp)
						// As high as the handle, so that the names of all tiles stand on one line
						.heightIn(min = 48.dp),
					verticalAlignment = Alignment.CenterVertically,
				) {
					Column(Modifier.weight(1f)) {
						Text(
							text = title,
							autoSize = keepWordsWhole(MaterialTheme.typography.titleMedium),
							style = MaterialTheme.typography.titleMedium,
							maxLines = 2,
							overflow = TextOverflow.Ellipsis,
						)
						TileSupport(
							mangaCount = mangaCount,
							marks = marks,
							color = if (isSelected) colors.surface else colors.onSurfaceVariant,
						)
					}
					handle?.invoke()
				}
			}
			if (corner != null) {
				Box(
					Modifier
						.align(Alignment.TopEnd)
						.padding(8.dp)
						// Reaches over a cover of any colour
						.background(colors.surfaceContainerLow.copy(alpha = 0.86f), CircleShape),
				) { corner() }
			}
		}
	}
}

@Composable
private fun TileSupport(mangaCount: Int, marks: List<TileMark>, color: Color) {
	Row(
		horizontalArrangement = Arrangement.spacedBy(6.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		Text(
			text = if (mangaCount == 0) {
				stringResource(R.string.empty)
			} else {
				pluralStringResource(R.plurals.manga_count, mangaCount, mangaCount)
			},
			style = MaterialTheme.typography.bodyMedium,
			color = color,
		)
		for (mark in marks) {
			Icon(painterResource(mark.icon), contentDescription = mark.label, Modifier.size(16.dp))
		}
	}
}

@Composable
internal fun NewCategoryTile(onClick: () -> Unit, modifier: Modifier = Modifier) {
	val colors = MaterialTheme.colorScheme
	PressableSurface(
		onClick = onClick,
		corners = Corners(34.dp),
		color = Color.Transparent,
		contentColor = colors.onSurface,
		modifier = modifier
			.fillMaxWidth()
			.border(2.dp, colors.secondaryContainer, TileShape),
	) {
		Column(
			modifier = Modifier
				.heightIn(min = TileHeight)
				.padding(12.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
		) {
			Icon(painterResource(R.drawable.ic_add), contentDescription = null, Modifier.size(40.dp))
			Text(
				text = stringResource(R.string.create_category),
				style = MaterialTheme.typography.titleSmall,
				textAlign = TextAlign.Center,
			)
		}
	}
}
