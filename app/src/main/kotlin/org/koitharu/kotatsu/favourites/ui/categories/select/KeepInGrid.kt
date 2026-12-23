package org.koitharu.kotatsu.favourites.ui.categories.select

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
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
import org.koitharu.kotatsu.core.ui.compose.sheetScroll
import org.koitharu.kotatsu.core.util.ext.mangaSourceExtra
import org.koitharu.kotatsu.favourites.domain.model.Cover
import org.koitharu.kotatsu.favourites.ui.categories.select.model.KeepInCategory
import org.koitharu.kotatsu.parsers.model.Manga

private const val SIDE_TILT = 11f
private const val COVER_RATIO = 60f / 86f
private val MinTileWidth = 150.dp
private val TileHeight = 176.dp

@Composable
fun KeepInGrid(
	manga: List<Manga>,
	titles: String,
	categories: List<KeepInCategory>,
	onCategoryClick: (KeepInCategory) -> Unit,
	onCreateClick: () -> Unit,
) {
	LazyVerticalGrid(
		columns = GridCells.Adaptive(MinTileWidth),
		modifier = Modifier.sheetScroll(),
		horizontalArrangement = Arrangement.spacedBy(8.dp),
		verticalArrangement = Arrangement.spacedBy(8.dp),
	) {
		item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
			ChosenManga(manga, titles, Modifier.padding(bottom = 8.dp))
		}
		items(categories, key = { it.category.id }) { item ->
			CategoryTile(item) { onCategoryClick(item) }
		}
		item(key = "create") { CreateTile(onCreateClick) }
	}
}

@Composable
private fun ChosenManga(manga: List<Manga>, titles: String, modifier: Modifier) {
	val covers = remember(manga) { manga.take(3).map { Cover(it.coverUrl, it.source.name) } }
	Row(
		modifier = modifier,
		horizontalArrangement = Arrangement.spacedBy(14.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		Box(Modifier.size(if (covers.size > 1) 84.dp else 44.dp, 72.dp), contentAlignment = Alignment.Center) {
			CoverFan(covers, coverWidth = 44.dp)
		}
		Text(
			text = titles,
			modifier = Modifier.weight(1f),
			style = MaterialTheme.typography.bodyLarge,
			maxLines = 3,
			overflow = TextOverflow.Ellipsis,
		)
	}
}

@Composable
private fun CategoryTile(item: KeepInCategory, onClick: () -> Unit) {
	val colors = MaterialTheme.colorScheme
	val corner = if (item.state == ToggleableState.On) 44.dp else 28.dp
	val outline = when (item.state) {
		ToggleableState.On -> Modifier.border(3.dp, colors.onSurface, RoundedCornerShape(corner))
		ToggleableState.Indeterminate -> Modifier.border(2.dp, colors.onSurfaceVariant, RoundedCornerShape(corner))
		ToggleableState.Off -> Modifier
	}
	PressableSurface(
		onClick = onClick,
		corners = Corners(corner),
		color = colors.surfaceContainerHigh,
		contentColor = colors.onSurface,
		modifier = Modifier
			.fillMaxWidth()
			.then(outline)
			.semantics {
				role = Role.Checkbox
				toggleableState = item.state
			},
	) {
		Column(Modifier.heightIn(min = TileHeight)) {
			Box(
				modifier = Modifier
					.fillMaxWidth()
					.height(114.dp)
					.clipToBounds(),
				contentAlignment = Alignment.Center,
			) {
				CoverFan(item.covers, coverWidth = 60.dp)
			}
			Row(
				modifier = Modifier.padding(start = 18.dp, end = 14.dp, bottom = 12.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				Column(Modifier.weight(1f)) {
					Text(
						text = item.category.title,
						style = MaterialTheme.typography.titleSmall,
						maxLines = 2,
						overflow = TextOverflow.Ellipsis,
					)
					CategorySupport(item)
				}
				when (item.state) {
					ToggleableState.On -> Icon(painterResource(R.drawable.ic_check), contentDescription = null)
					ToggleableState.Indeterminate -> Icon(
						painter = painterResource(R.drawable.ic_minus),
						contentDescription = null,
					)

					ToggleableState.Off -> Unit
				}
			}
		}
	}
}

@Composable
private fun CategorySupport(item: KeepInCategory) {
	Row(
		horizontalArrangement = Arrangement.spacedBy(6.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		Text(
			text = pluralStringResource(R.plurals.sheet_keep_count, item.covers.size, item.covers.size),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		if (item.isTracked) {
			CategoryMark(R.drawable.ic_notification, stringResource(R.string.sheet_keep_tracked))
		}
		if (!item.category.isVisibleInLibrary) {
			CategoryMark(R.drawable.ic_eye_off, stringResource(R.string.sheet_keep_hidden))
		}
	}
}

@Composable
private fun CategoryMark(icon: Int, label: String) {
	Icon(
		painter = painterResource(icon),
		contentDescription = label,
		modifier = Modifier.size(16.dp),
		tint = MaterialTheme.colorScheme.onSurfaceVariant,
	)
}

@Composable
private fun CreateTile(onClick: () -> Unit) {
	val colors = MaterialTheme.colorScheme
	PressableSurface(
		onClick = onClick,
		corners = Corners(28.dp),
		color = Color.Transparent,
		contentColor = colors.onSurface,
		modifier = Modifier
			.fillMaxWidth()
			.border(2.dp, colors.secondaryContainer, RoundedCornerShape(28.dp)),
	) {
		Column(
			modifier = Modifier
				.heightIn(min = TileHeight)
				.padding(12.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
		) {
			Icon(painterResource(R.drawable.ic_add), contentDescription = null, Modifier.size(34.dp))
			Text(stringResource(R.string.add_new_category), style = MaterialTheme.typography.labelLarge)
		}
	}
}

/** Covers in one category come from different sources, so each one is loaded with its own. */
@Composable
private fun CoverFan(covers: List<Cover>, coverWidth: Dp) {
	val sideShift = coverWidth * 0.48f
	Box(contentAlignment = Alignment.Center) {
		covers.getOrNull(1)?.let { FanCover(it, coverWidth, Modifier.offset(-sideShift, 4.dp).rotate(-SIDE_TILT)) }
		covers.getOrNull(2)?.let { FanCover(it, coverWidth, Modifier.offset(sideShift, 4.dp).rotate(SIDE_TILT)) }
		covers.firstOrNull()?.let { FanCover(it, coverWidth, Modifier) }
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
			.clip(RoundedCornerShape(10.dp))
			.background(MaterialTheme.colorScheme.secondaryContainer),
		contentScale = ContentScale.Crop,
	)
}
