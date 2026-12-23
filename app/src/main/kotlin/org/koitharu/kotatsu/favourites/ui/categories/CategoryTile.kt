package org.koitharu.kotatsu.favourites.ui.categories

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.LocalCoverLoader
import org.koitharu.kotatsu.core.ui.compose.PressableSurface
import org.koitharu.kotatsu.core.util.ext.mangaSourceExtra
import org.koitharu.kotatsu.favourites.domain.model.Cover

private const val SIDE_TILT = 11f
private const val COVER_RATIO = 80f / 115f
private val CoverWidth = 72.dp
private val TileHeight = 222.dp
private val TileShape = RoundedCornerShape(34.dp)

internal class TileMark(val icon: Int, val label: String)

/**
 * @param corner the button in the top corner, for what can be done to this category
 * @param handle drags the tile to another place
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CategoryTile(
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
					CoverFan(covers)
				}
				Row(
					modifier = Modifier.padding(start = 18.dp, end = 4.dp, bottom = 12.dp),
					verticalAlignment = Alignment.CenterVertically,
				) {
					Column(Modifier.weight(1f)) {
						Text(
							text = title,
							style = MaterialTheme.typography.titleSmall,
							maxLines = 2,
							overflow = TextOverflow.Ellipsis,
						)
						TileSupport(mangaCount, marks)
					}
					handle?.invoke()
				}
			}
			if (corner != null) {
				Box(
					Modifier
						.align(Alignment.TopEnd)
						.padding(4.dp),
				) { corner() }
			}
		}
	}
}

@Composable
private fun TileSupport(mangaCount: Int, marks: List<TileMark>) {
	Row(
		horizontalArrangement = Arrangement.spacedBy(6.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		Text(
			text = if (mangaCount == 0) {
				stringResource(R.string.empty)
			} else {
				pluralStringResource(R.plurals.items, mangaCount, mangaCount)
			},
			style = MaterialTheme.typography.bodyMedium,
			color = LocalContentColor.current,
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

/** Covers in one category come from different sources, so each one is loaded with its own. */
@Composable
private fun CoverFan(covers: List<Cover>) {
	val sideShift = CoverWidth * 0.48f
	Box(contentAlignment = Alignment.Center) {
		covers.getOrNull(1)?.let { FanCover(it, CoverWidth, Modifier.offset(-sideShift, 6.dp).rotate(-SIDE_TILT)) }
		covers.getOrNull(2)?.let { FanCover(it, CoverWidth, Modifier.offset(sideShift, 6.dp).rotate(SIDE_TILT)) }
		covers.firstOrNull()?.let { FanCover(it, CoverWidth, Modifier) }
	}
}

@Composable
private fun FanCover(cover: Cover, width: Dp, modifier: Modifier) {
	val context = LocalContext.current
	val request = remember(cover) {
		ImageRequest.Builder(context)
			.data(cover.url)
			.mangaSourceExtra(cover.mangaSource)
			.crossfade(true)
			.build()
	}
	AsyncImage(
		model = request,
		contentDescription = null,
		imageLoader = LocalCoverLoader.current,
		modifier = modifier
			.size(width, width / COVER_RATIO)
			.clip(RoundedCornerShape(13.dp))
			.background(MaterialTheme.colorScheme.secondaryContainer),
		contentScale = ContentScale.Crop,
	)
}
