package org.koitharu.kotatsu.scrobbling.common.ui.config

import androidx.compose.foundation.background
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.LocalCoverLoader
import org.koitharu.kotatsu.core.ui.compose.PressableSurface
import org.koitharu.kotatsu.core.ui.compose.SectionTitle
import org.koitharu.kotatsu.core.ui.compose.TonalButton
import org.koitharu.kotatsu.library.ui.EmptyDeck
import org.koitharu.kotatsu.library.ui.LoadingMark
import org.koitharu.kotatsu.list.ui.model.EmptyState
import org.koitharu.kotatsu.list.ui.model.ListModel
import org.koitharu.kotatsu.scrobbling.common.domain.model.ScrobblerService
import org.koitharu.kotatsu.scrobbling.common.domain.model.ScrobblerUser
import org.koitharu.kotatsu.scrobbling.common.domain.model.ScrobblingInfo
import org.koitharu.kotatsu.scrobbling.common.domain.model.ScrobblingStatus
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
	modifier: Modifier = Modifier,
) {
	val statuses = stringArrayResource(R.array.scrobbling_statuses)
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
		itemsIndexed(
			items = items,
			// The same title can be tracked by more than one record, so the position is part of the key
			key = { index, item -> if (item is ScrobblingInfo) "${item.mangaId}:${item.targetId}:$index" else "$index" },
			span = { _, item -> GridItemSpan(if (item is ScrobblingInfo) 1 else maxLineSpan) },
		) { _, item ->
			when (item) {
				is ScrobblingStatus -> SectionTitle(statuses.getOrElse(item.ordinal) { "" })
				is ScrobblingInfo -> TrackedManga(item) { onMangaClick(item) }
				// A grid item has no height of its own, and the card fills what it is given
				is EmptyState -> EmptyDeck(item, firstCoverAction = null, onAction = {}, modifier = Modifier.height(480.dp))
				else -> Unit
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
			Text(
				text = user?.let { stringResource(R.string.logged_in_as, it.nickname) }.orEmpty(),
				modifier = Modifier.weight(1f),
				style = MaterialTheme.typography.titleMedium,
			)
		}
	}
}

@Composable
private fun TrackedManga(item: ScrobblingInfo, onClick: () -> Unit) {
	PressableSurface(
		onClick = onClick,
		corners = Corners(24.dp),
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
			Text(
				text = item.title,
				style = MaterialTheme.typography.labelMedium,
				maxLines = 2,
				overflow = TextOverflow.Ellipsis,
			)
			Stars(item.rating)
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

