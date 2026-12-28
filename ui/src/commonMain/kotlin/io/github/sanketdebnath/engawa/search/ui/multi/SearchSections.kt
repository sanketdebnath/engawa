package io.github.sanketdebnath.engawa.search.ui.multi

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.model.UnknownMangaSource
import io.github.sanketdebnath.engawa.core.model.displayTitle
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.explore.ui.SourceMark
import io.github.sanketdebnath.engawa.library.ui.LibraryMenu
import io.github.sanketdebnath.engawa.library.ui.LibraryMenuItem
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import io.github.sanketdebnath.engawa.search.ui.FoundCover
import io.github.sanketdebnath.engawa.ui.resources.favourites
import io.github.sanketdebnath.engawa.ui.resources.ic_chevron_right
import io.github.sanketdebnath.engawa.ui.resources.ic_heart
import io.github.sanketdebnath.engawa.ui.resources.ic_history
import io.github.sanketdebnath.engawa.ui.resources.search_no_answer
import io.github.sanketdebnath.engawa.ui.resources.search_open_source
import io.github.sanketdebnath.engawa.ui.resources.search_shown_above
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import io.github.sanketdebnath.engawa.ui.resources.Res as R

private val GrayFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/** Only the history and favourites have no source of their own, and so no list to open. */
val SourceResult.hasList: Boolean
	get() = source != UnknownMangaSource

/**
 * What one source found. Its name opens the full list on that source.
 *
 * @param onVersionClick opens one version of a manga that is on several sources, while none is selected
 */
@Composable
fun GroupPanel(
	group: ResultGroup,
	selectedIds: Set<Long>,
	onOpenList: () -> Unit,
	onMangaClick: (MergedManga) -> Unit,
	onVersionClick: (MangaListModel) -> Unit,
	onLongClick: ((MergedManga) -> Unit)?,
) {
	if (group.manga.isEmpty()) {
		if (group.result.hasList) {
			ActionRow(
				title = group.result.displayTitle(),
				corners = Corners(26.dp),
				onClick = onOpenList,
				support = stringResource(R.string.search_shown_above),
				color = MaterialTheme.colorScheme.surfaceContainerLow,
				leading = { PlaceMark(group.result, 40.dp) },
				trailing = { Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null) },
			)
		}
		return
	}
	Surface(
		shape = RoundedCornerShape(32.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
		contentColor = MaterialTheme.colorScheme.onSurface,
	) {
		Row(Modifier.padding(vertical = 12.dp)) {
			PlaceColumn(group.result, onOpenList)
			LazyRow(
				contentPadding = PaddingValues(start = 6.dp, end = 12.dp),
				horizontalArrangement = Arrangement.spacedBy(12.dp),
			) {
				items(group.manga, key = { it.id }) { manga ->
					GroupCover(
						manga = manga,
						isSelected = manga.id in selectedIds,
						isSelecting = selectedIds.isNotEmpty(),
						onClick = { onMangaClick(manga) },
						onVersionClick = onVersionClick,
						onLongClick = onLongClick?.let { { it(manga) } },
					)
				}
			}
		}
	}
}

/** A manga on several sources asks which one to open. */
@Composable
private fun GroupCover(
	manga: MergedManga,
	isSelected: Boolean,
	isSelecting: Boolean,
	onClick: () -> Unit,
	onVersionClick: (MangaListModel) -> Unit,
	onLongClick: (() -> Unit)?,
) {
	var isMenuOpen by remember { mutableStateOf(false) }
	val hasSeveral = manga.versions.size > 1
	Box {
		FoundCover(
			item = manga.lead,
			onClick = { if (hasSeveral && !isSelecting) isMenuOpen = true else onClick() },
			support = if (hasSeveral) sourceCount(manga) else null,
			isSelected = isSelected,
			onLongClick = onLongClick,
		)
		LibraryMenu(
			items = manga.versions.map { version ->
				LibraryMenuItem(version.source.displayTitle()) { onVersionClick(version) }
			},
			isOpen = isMenuOpen,
			onDismiss = { isMenuOpen = false },
		)
	}
}

@Composable
private fun PlaceColumn(result: SourceResult, onOpenList: () -> Unit) {
	val title = result.displayTitle()
	Column(
		modifier = Modifier
			.padding(start = 6.dp)
			.width(84.dp)
			.clip(RoundedCornerShape(20.dp))
			.then(
				if (result.hasList) {
					Modifier.clickable(
						onClickLabel = stringResource(R.string.search_open_source, title),
						role = Role.Button,
						onClick = onOpenList,
					)
				} else {
					Modifier
				},
			)
			.padding(6.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(7.dp),
	) {
		PlaceMark(result, 52.dp)
		Text(
			text = title,
			style = MaterialTheme.typography.labelSmall,
			textAlign = TextAlign.Center,
			maxLines = 3,
			overflow = TextOverflow.Ellipsis,
		)
		if (result.hasList) {
			Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, Modifier.size(20.dp))
		}
	}
}

@Composable
private fun PlaceMark(result: SourceResult, size: Dp) {
	if (result.hasList) {
		SourceMark(result.source, size)
		return
	}
	Box(
		modifier = Modifier
			.size(size)
			.clip(RoundedCornerShape(size * 0.37f))
			.background(MaterialTheme.colorScheme.secondaryContainer),
		contentAlignment = Alignment.Center,
	) {
		Icon(
			painter = painterResource(
				if (result.titleRes == R.string.favourites) R.drawable.ic_heart else R.drawable.ic_history,
			),
			contentDescription = null,
		)
	}
}

/**
 * @param reason in plain words, because the message of an exception is often the text of a stack trace
 * @param action what the button does about it
 */
@Composable
fun FailedRow(result: SourceResult, corners: Corners, reason: String, action: String, onAction: () -> Unit) {
	val colors = MaterialTheme.colorScheme
	val title = result.displayTitle()
	Surface(
		shape = corners.toShape(),
		color = colors.surfaceContainerLow,
		contentColor = colors.onSurface,
	) {
		Row(
			modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
			horizontalArrangement = Arrangement.spacedBy(14.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			if (result.hasList) {
				// A source that did not answer loses its colour
				Box(Modifier.graphicsLayer { colorFilter = GrayFilter }) {
					SourceMark(result.source, 48.dp)
				}
			}
			Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
				Text(stringResource(R.string.search_no_answer, title), style = MaterialTheme.typography.titleSmall)
				Text(
					text = reason,
					style = MaterialTheme.typography.bodyMedium,
					color = colors.onSurfaceVariant,
					maxLines = 4,
					overflow = TextOverflow.Ellipsis,
				)
			}
			PressableSurface(onClick = onAction, corners = Corners(24.dp), color = colors.secondaryContainer) {
				Box(
					modifier = Modifier
						.heightIn(min = 48.dp)
						.padding(horizontal = 16.dp),
					contentAlignment = Alignment.Center,
				) {
					Text(action, style = MaterialTheme.typography.labelLarge)
				}
			}
		}
	}
}
