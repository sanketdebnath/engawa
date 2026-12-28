package io.github.sanketdebnath.engawa.explore.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.model.displayTitle
import io.github.sanketdebnath.engawa.core.ui.compose.DeckThumbnailHeight
import io.github.sanketdebnath.engawa.core.ui.compose.DeckThumbnailWidth
import io.github.sanketdebnath.engawa.core.ui.compose.shrinkToFit
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.deck_select
import io.github.sanketdebnath.engawa.ui.resources.ic_add
import io.github.sanketdebnath.engawa.ui.resources.ic_pin
import io.github.sanketdebnath.engawa.ui.resources.new_sources_text
import io.github.sanketdebnath.engawa.ui.resources.source_add
import io.github.sanketdebnath.engawa.ui.resources.source_available_short
import io.github.sanketdebnath.engawa.ui.resources.source_kept_front
import io.github.sanketdebnath.engawa.ui.resources.source_needs_check
import io.github.sanketdebnath.engawa.ui.resources.source_not_working_short
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun SourceDeckItem.title(): String = when (this) {
	is SourceDeckItem.Source -> card.source.displayTitle()
	is SourceDeckItem.Add -> stringResource(Res.string.source_add)
}

fun SourceDeckItem.color(): Color = when (this) {
	// A source that is not working loses its colour
	is SourceDeckItem.Source -> if (card.isBroken) BrokenSourceColor else card.source.cardColor()
	is SourceDeckItem.Add -> AddSourceColor
}

private val BrokenSourceColor = Color(0xFF33303A)
private val GrayFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/** The filter cuts off what is drawn outside the element, so the padding for turned covers comes after this. */
fun Modifier.grayedIf(isGray: Boolean): Modifier =
	if (isGray) graphicsLayer { colorFilter = GrayFilter } else this

/** Marks the way to the catalogue after an update brought new sources. */
@Composable
fun NewSourcesDot(modifier: Modifier = Modifier) {
	val label = stringResource(Res.string.new_sources_text)
	Box(
		modifier
			.size(12.dp)
			.background(Color.White, CircleShape)
			.semantics { contentDescription = label },
	)
}

@Composable
fun SourceThumbnail(item: SourceDeckItem, isCurrent: Boolean, onClick: () -> Unit) {
	val title = item.title()
	val size = if (isCurrent) 40.dp else 32.dp
	Box(
		modifier = Modifier
			.size(DeckThumbnailWidth, DeckThumbnailHeight)
			.clickable(role = Role.Button, onClick = onClick)
			.semantics {
				contentDescription = title
				selected = isCurrent
			}
			.alpha(if (isCurrent) 1f else 0.7f),
		contentAlignment = Alignment.Center,
	) {
		when (item) {
			is SourceDeckItem.Source -> SourceMark(item.card.source, size, background = item.color())
			is SourceDeckItem.Add -> Box {
				Icon(
					painter = painterResource(Res.drawable.ic_add),
					contentDescription = null,
					modifier = Modifier
						.size(size)
						.clip(RoundedCornerShape(size * 0.37f))
						.background(AddSourceColor)
						.padding(6.dp),
					tint = Color.White,
				)
				if (item.hasNewSources) {
					NewSourcesDot(
						Modifier
							.align(Alignment.TopEnd)
							.padding(2.dp),
					)
				}
			}
		}
	}
}

/**
 * A source in the grid. Tap opens it, long press selects it.
 *
 * @param onLongClick null for the tile that cannot be selected
 */
@Composable
fun SourceTile(
	item: SourceDeckItem,
	isSelected: Boolean,
	onClick: () -> Unit,
	onLongClick: (() -> Unit)?,
	modifier: Modifier = Modifier,
	height: Dp = 204.dp,
	coverWidth: Dp = 74.dp,
) {
	val shape = RoundedCornerShape(if (isSelected) 44.dp else 32.dp)
	val selectionColor = MaterialTheme.colorScheme.onSurface
	Surface(
		modifier = modifier
			.height(height)
			.clip(shape)
			.combinedClickable(
				role = Role.Button,
				onLongClickLabel = if (onLongClick != null) stringResource(Res.string.deck_select) else null,
				onLongClick = onLongClick,
				onClick = onClick,
			)
			.semantics { selected = isSelected }
			.then(if (isSelected) Modifier.border(4.dp, selectionColor, shape) else Modifier),
		shape = shape,
		color = item.color(),
		contentColor = Color.White,
	) {
		Box {
			when (item) {
				is SourceDeckItem.Source -> if (item.card.covers.isEmpty()) {
					SourceMark(
						source = item.card.source,
						size = 72.dp,
						modifier = Modifier
							.align(Alignment.TopCenter)
							.padding(top = 32.dp),
						background = Color.White.copy(alpha = 0.14f),
					)
				} else {
					FannedCovers(
						source = item.card.source,
						covers = item.card.covers,
						coverWidth = coverWidth,
						modifier = Modifier
							.grayedIf(item.card.isBroken)
							.fillMaxWidth()
							.padding(top = 18.dp, bottom = 20.dp),
					)
				}

				is SourceDeckItem.Add -> {
					Icon(
						painter = painterResource(Res.drawable.ic_add),
						contentDescription = null,
						modifier = Modifier
							.align(Alignment.TopCenter)
							.padding(top = 40.dp)
							.size(56.dp),
					)
					if (item.hasNewSources) {
						NewSourcesDot(
							Modifier
								.align(Alignment.TopEnd)
								.padding(18.dp),
						)
					}
				}
			}
			if (item is SourceDeckItem.Source && item.card.source.isPinned) {
				Icon(
					painter = painterResource(Res.drawable.ic_pin),
					contentDescription = stringResource(Res.string.source_kept_front),
					modifier = Modifier
						.align(Alignment.TopEnd)
						.padding(14.dp)
						.size(20.dp),
				)
			}
			Column(
				Modifier
					.align(Alignment.BottomStart)
					.padding(start = 16.dp, end = 12.dp, bottom = 13.dp),
			) {
				Text(
					text = item.title(),
					autoSize = shrinkToFit(MaterialTheme.typography.titleSmall),
					style = MaterialTheme.typography.titleSmall,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
				)
				Text(
					text = when (item) {
						is SourceDeckItem.Add ->
							stringResource(Res.string.source_available_short, "%,d".format(item.availableCount))

						is SourceDeckItem.Source -> when {
							item.card.isBroken -> stringResource(Res.string.source_not_working_short)
							item.card.needsCheck -> stringResource(Res.string.source_needs_check)
							else -> item.card.source.languageName()
						}
					},
					style = MaterialTheme.typography.bodySmall,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
				)
			}
		}
	}
}
