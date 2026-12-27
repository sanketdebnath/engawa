package io.github.sanketdebnath.engawa.scrobbling.common.ui.config

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.LocalCoverLoader
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.library.ui.Cover
import io.github.sanketdebnath.engawa.library.ui.EmptyDeck
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.list.ui.model.ListModel
import org.koitharu.kotatsu.parsers.model.Manga
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.ScrobblerService
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.ScrobblerUser
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.ScrobblingInfo
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.ScrobblingStatus
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.iconResId
import kotlin.math.roundToInt

private const val STARS = 5

/** Each service has its own colour, with white on it. */
val ScrobblerService.brandColor: Color
	get() = when (this) {
		ScrobblerService.MAL -> Color(0xFF2B4A86)
		ScrobblerService.ANILIST -> Color(0xFF1F6F9C)
		ScrobblerService.KITSU -> Color(0xFFA4502F)
		ScrobblerService.SHIKIMORI -> Color(0xFF4A4A55)
	}

/** @param items statuses as headers with their manga below, or one [EmptyState] */
@Composable
fun ScrobblerAccountContent(
	service: ScrobblerService,
	user: ScrobblerUser?,
	items: List<ListModel>,
	isLoading: Boolean,
	onAccountClick: () -> Unit,
	onLogoutClick: () -> Unit,
	onMangaClick: (ScrobblingInfo) -> Unit,
	untracked: List<Manga>,
	chapterTotals: Map<Long, Int>,
	onTrackClick: (Manga) -> Unit,
	modifier: Modifier = Modifier,
) {
	val statuses = stringArrayResource(R.array.scrobbling_statuses)
	// With manga waiting to be matched, the big empty card would only push them off the screen
	val shown = if (untracked.isEmpty()) items else items.filterNot { it is EmptyState }
	val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
	LazyVerticalGrid(
		columns = GridCells.Adaptive(104.dp),
		modifier = modifier.fillMaxSize(),
		contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp + bottomInset),
		horizontalArrangement = Arrangement.spacedBy(10.dp),
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		item(key = "account", span = { GridItemSpan(maxLineSpan) }) {
			AccountCard(service, user, onAccountClick)
		}
		if (isLoading) {
			item(key = "loading", span = { GridItemSpan(maxLineSpan) }) {
				LoadingMark(Modifier.fillMaxWidth())
			}
		}
		// Links without a status come first and have no status header of their own
		if (shown.firstOrNull() is ScrobblingInfo) {
			item(key = "tracked", span = { GridItemSpan(maxLineSpan) }) {
				SectionTitle(stringResource(R.string.tracker_tracked_manga))
			}
		}
		itemsIndexed(
			items = shown,
			// The same title can be tracked by more than one record, so the position is part of the key
			key = { index, item -> if (item is ScrobblingInfo) "${item.mangaId}:${item.targetId}:$index" else "$index" },
			span = { _, item -> GridItemSpan(if (item is ScrobblingInfo) 1 else maxLineSpan) },
		) { _, item ->
			when (item) {
				is ScrobblingStatus -> SectionTitle(statuses.getOrElse(item.ordinal) { "" })
				is ScrobblingInfo -> TrackedManga(item, chapterTotals[item.mangaId]) { onMangaClick(item) }
				// A grid item has no height of its own, and the card fills what it is given
				is EmptyState -> EmptyDeck(item, firstCoverAction = null, onAction = {}, modifier = Modifier.height(480.dp))
				else -> Unit
			}
		}
		if (untracked.isNotEmpty()) {
			item(key = "untracked", span = { GridItemSpan(maxLineSpan) }) {
				NotTracked(untracked, onTrackClick)
			}
		}
		item(key = "logout", span = { GridItemSpan(maxLineSpan) }) {
			TonalButton(
				title = stringResource(R.string.logout),
				onClick = onLogoutClick,
				modifier = Modifier.fillMaxWidth(),
			)
		}
	}
}

@Composable
private fun AccountCard(service: ScrobblerService, user: ScrobblerUser?, onClick: () -> Unit) {
	PressableSurface(
		onClick = onClick,
		corners = Corners(38.dp),
		color = service.brandColor,
		contentColor = Color.White,
		modifier = Modifier.fillMaxWidth(),
	) {
		Row(
			modifier = Modifier.padding(20.dp),
			horizontalArrangement = Arrangement.spacedBy(14.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Box(
				modifier = Modifier
					.size(56.dp)
					.clip(RoundedCornerShape(20.dp))
					.background(Color.White),
				contentAlignment = Alignment.Center,
			) {
				Icon(painterResource(service.iconResId), contentDescription = null, tint = service.brandColor)
				AsyncImage(
					model = user?.avatar,
					contentDescription = null,
					imageLoader = LocalCoverLoader.current,
					modifier = Modifier.fillMaxSize(),
					contentScale = ContentScale.Crop,
				)
			}
			Column(Modifier.weight(1f)) {
				if (user != null) {
					Text(stringResource(R.string.tracker_connected), style = MaterialTheme.typography.titleMedium)
					Text(
						text = stringResource(R.string.logged_in_as, user.nickname),
						style = MaterialTheme.typography.bodyMedium,
					)
					Text(
						text = stringResource(R.string.tracker_updated_as_you_read),
						style = MaterialTheme.typography.bodyMedium,
					)
				}
			}
		}
	}
}

@Composable
private fun NotTracked(manga: List<Manga>, onClick: (Manga) -> Unit) {
	Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
		SectionTitle(stringResource(R.string.tracker_not_tracked_yet))
		LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
			items(manga, key = { it.id }) { item ->
				Cover(
					manga = item,
					coverUrl = item.coverUrl,
					modifier = Modifier
						.size(58.dp, 92.dp)
						.clip(RoundedCornerShape(18.dp))
						.clickable { onClick(item) }
						.semantics { contentDescription = item.title },
				)
			}
		}
		TonalButton(
			title = stringResource(R.string.tracker_match_them),
			onClick = { onClick(manga.first()) },
			modifier = Modifier.fillMaxWidth(),
		)
	}
}

@Composable
private fun TrackedManga(item: ScrobblingInfo, totalChapters: Int?, onClick: () -> Unit) {
	PressableSurface(
		onClick = onClick,
		// Round at the bottom would cut the first star
		corners = Corners(topStart = 24.dp, topEnd = 24.dp, bottomEnd = 4.dp, bottomStart = 4.dp),
		color = Color.Transparent,
		contentColor = MaterialTheme.colorScheme.onSurface,
	) {
		Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
			AsyncImage(
				model = item.coverUrl,
				contentDescription = null,
				imageLoader = LocalCoverLoader.current,
				modifier = Modifier
					.fillMaxWidth()
					.aspectRatio(30f / 43f)
					.clip(RoundedCornerShape(24.dp))
					.background(MaterialTheme.colorScheme.surfaceContainerHigh),
				contentScale = ContentScale.Crop,
			)
			if (item.chapter > 0) {
				Text(
					text = if (totalChapters != null && totalChapters >= item.chapter) {
						stringResource(R.string.tracker_chapter_of, item.chapter, totalChapters)
					} else {
						stringResource(R.string.chapter_number, item.chapter.toString())
					},
					style = MaterialTheme.typography.labelLarge,
				)
			}
			Text(
				text = item.title,
				style = MaterialTheme.typography.labelMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				maxLines = 2,
				overflow = TextOverflow.Ellipsis,
			)
			if (item.rating > 0f) {
				Stars(item.rating)
			}
		}
	}
}

/** @param rating from 0 to 1 */
@Composable
private fun Stars(rating: Float) {
	val description = "${stringResource(R.string.rating)} ${(rating * STARS * 10).roundToInt() / 10f}"
	Box(Modifier.clearAndSetSemantics { contentDescription = description }) {
		StarRow(MaterialTheme.colorScheme.outlineVariant)
		StarRow(
			color = MaterialTheme.colorScheme.onSurface,
			modifier = Modifier.drawWithContent {
				val filled = size.width * rating.coerceIn(0f, 1f)
				val isRtl = layoutDirection == LayoutDirection.Rtl
				clipRect(left = if (isRtl) size.width - filled else 0f, right = if (isRtl) size.width else filled) {
					this@drawWithContent.drawContent()
				}
			},
		)
	}
}

@Composable
private fun StarRow(color: Color, modifier: Modifier = Modifier) {
	Row(modifier) {
		repeat(STARS) {
			Icon(painterResource(R.drawable.ic_star), contentDescription = null, Modifier.size(14.dp), tint = color)
		}
	}
}

