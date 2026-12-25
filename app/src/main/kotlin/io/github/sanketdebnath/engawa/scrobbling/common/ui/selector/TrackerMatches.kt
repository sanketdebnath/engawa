package io.github.sanketdebnath.engawa.scrobbling.common.ui.selector

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.launch
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.rememberCardFling
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.ScrobblerManga
import kotlin.math.absoluteValue

val MatchesHeight = 256.dp
private const val SIDE_SCALE = 0.68f
private const val PAGES_BEFORE_END = 4
private val MatchWidth = 178.dp
private val SheetMargin = 20.dp

/** Covers to swipe through. The one in the middle is the choice. */
@Composable
fun TrackerMatches(
	matches: List<ScrobblerManga>,
	linkedId: Long,
	onCurrentChange: (ScrobblerManga) -> Unit,
	onReachEnd: () -> Unit,
) {
	// The pager can ask for a page before a longer list was passed down again
	val latest by rememberUpdatedState(matches)
	val pagerState = rememberPagerState(
		initialPage = matches.indexOfFirst { it.id == linkedId }.coerceAtLeast(0),
	) { latest.size }
	val scope = rememberCoroutineScope()
	val reachEnd by rememberUpdatedState(onReachEnd)
	val changeCurrent by rememberUpdatedState(onCurrentChange)
	LaunchedEffect(pagerState) {
		snapshotFlow { pagerState.currentPage to latest }.collect { (page, list) ->
			list.getOrNull(page)?.let(changeCurrent)
			if (page >= list.size - PAGES_BEFORE_END) {
				reachEnd()
			}
		}
	}
	Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
		BoxWithConstraints(Modifier.fillMaxWidth()) {
			// Reaches over the margins of the sheet, so that the next cover runs off its edge
			val rowWidth = maxWidth + SheetMargin * 2
			HorizontalPager(
				state = pagerState,
				modifier = Modifier
					.requiredWidth(rowWidth)
					.height(MatchesHeight),
				contentPadding = PaddingValues(horizontal = ((rowWidth - MatchWidth) / 2).coerceAtLeast(0.dp)),
				pageSize = PageSize.Fixed(MatchWidth),
				flingBehavior = rememberCardFling(pagerState),
				verticalAlignment = Alignment.CenterVertically,
				key = { index -> latest[index].id },
			) { page ->
				val item = latest.getOrNull(page) ?: return@HorizontalPager
				TrackerCover(
					url = item.cover,
					title = item.name,
					modifier = Modifier
						.size(MatchWidth, MatchesHeight)
						.graphicsLayer {
							val position = pagerState.currentPage + pagerState.currentPageOffsetFraction
							val scale = lerp(1f, SIDE_SCALE, (position - page).absoluteValue.coerceAtMost(1f))
							scaleX = scale
							scaleY = scale
						}
						.clip(RoundedCornerShape(36.dp))
						.clickable { scope.launch { pagerState.animateScrollToPage(page) } }
						.semantics { contentDescription = item.name },
				)
			}
		}
		matches.getOrNull(pagerState.currentPage)?.let { MatchCaption(it, isLinked = it.id == linkedId) }
	}
}

@Composable
private fun MatchCaption(item: ScrobblerManga, isLinked: Boolean) {
	val support = listOfNotNull(
		item.altName?.takeIf { it.isNotBlank() },
		when {
			isLinked -> stringResource(R.string.sheet_track_linked)
			item.isBestMatch -> stringResource(R.string.sheet_track_best_match)
			else -> null
		},
	)
	Column(
		modifier = Modifier.fillMaxWidth(),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(4.dp),
	) {
		Text(
			text = item.name,
			style = MaterialTheme.typography.headlineSmall.copy(fontSize = 23.sp, lineHeight = 28.sp),
			textAlign = TextAlign.Center,
		)
		for (line in support) {
			Text(
				text = line,
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				textAlign = TextAlign.Center,
			)
		}
	}
}
