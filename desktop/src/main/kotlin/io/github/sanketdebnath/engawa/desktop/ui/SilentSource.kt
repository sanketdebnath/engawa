package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import io.github.sanketdebnath.engawa.core.model.displayTitle
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.Page
import io.github.sanketdebnath.engawa.desktop.Section
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.open_website
import io.github.sanketdebnath.engawa.desktop.resources.source_failed
import io.github.sanketdebnath.engawa.desktop.resources.source_needs_browser
import io.github.sanketdebnath.engawa.desktop.resources.try_again
import io.github.sanketdebnath.engawa.explore.ui.FannedCovers
import io.github.sanketdebnath.engawa.explore.ui.SourceMark
import io.github.sanketdebnath.engawa.explore.ui.cardColor
import io.github.sanketdebnath.engawa.remotelist.ui.RemoteListViewModel
import io.github.sanketdebnath.engawa.ui.resources.offline_read_saved
import io.github.sanketdebnath.engawa.ui.resources.offline_saved_count
import io.github.sanketdebnath.engawa.ui.resources.offline_title
import io.github.sanketdebnath.engawa.ui.resources.source_find_elsewhere
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.MangaSource
import io.github.sanketdebnath.engawa.ui.resources.Res as SharedRes

private val ProblemTextWidth = 320.dp
private val GrayFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/** A button under a problem. The first one of a problem is the way out of it. */
class WayOut(val title: String, val icon: ImageVector? = null, val onClick: () -> Unit)

/**
 * Why the source gave no manga, and what can be done about it.
 *
 * @param query what was searched there, which other sources may have
 */
@Composable
fun SilentSource(list: RemoteListViewModel, error: Throwable, query: String, library: Library, state: WindowState) {
	val covers by list.covers.collectAsState()
	val saved by produceState<Int?>(null, error) { value = library.savedWhileOffline() }
	val source = list.source
	val retry = WayOut(stringResource(Res.string.try_again), onClick = list::onRetry)
	val savedCount = saved
	if (savedCount != null) {
		val readSaved = WayOut(stringResource(SharedRes.string.offline_read_saved)) { state.open(Section.ON_DEVICE) }
		SourceProblem(
			// No connection says nothing about the source, so its card keeps its colour
			card = { height -> SourceCovers(source, covers, height) },
			title = stringResource(SharedRes.string.offline_title),
			text = if (savedCount == 0) {
				null
			} else {
				pluralStringResource(SharedRes.plurals.offline_saved_count, savedCount, savedCount)
			},
			actions = if (savedCount == 0) listOf(retry) else listOf(readSaved, retry),
		)
		return
	}
	val needsBrowser = error.needsBrowser()
	val website = list.website?.let(::webAddress)?.let { address ->
		WayOut(stringResource(Res.string.open_website), Icons.OpenExternal) { openWebsite(address) }
	}
	val elsewhere = query.takeIf { it.isNotEmpty() }?.let {
		WayOut(stringResource(SharedRes.string.source_find_elsewhere), Icons.Search) { state.openPage(Page.Search(it)) }
	}
	SourceProblem(
		card = { height ->
			SourceCovers(source, covers, height, Modifier.graphicsLayer { colorFilter = GrayFilter })
		},
		title = stringResource(
			if (needsBrowser) Res.string.source_needs_browser else Res.string.source_failed,
			source.displayTitle(),
		),
		text = failureText(error),
		actions = if (needsBrowser) listOfNotNull(website, retry, elsewhere) else listOfNotNull(retry, website, elsewhere),
	)
}

/** @param card gets its height */
@Composable
fun SourceProblem(card: @Composable (Dp) -> Unit, title: String, text: String?, actions: List<WayOut>) {
	BoxWithConstraints(Modifier.fillMaxSize().padding(top = TitleBarHeight + 80.dp, bottom = 40.dp), Alignment.Center) {
		val height = min(473.dp, maxHeight - 40.dp)
		val gap = height * 0.34f
		val hasCard = maxWidth >= height * COVER_RATIO + gap + ProblemTextWidth + 48.dp
		Row(
			horizontalArrangement = Arrangement.spacedBy(gap),
			verticalAlignment = Alignment.CenterVertically,
		) {
			if (hasCard) {
				Box {
					CardOutline(height)
					card(height)
				}
			}
			Column(Modifier.width(ProblemTextWidth)) {
				Text(title, style = MaterialTheme.typography.headlineLarge)
				text?.let {
					Text(
						it,
						modifier = Modifier.padding(top = 12.dp),
						color = MaterialTheme.colorScheme.onSurfaceVariant,
						style = MaterialTheme.typography.bodyLarge,
					)
				}
				actions.firstOrNull()?.let {
					PrimaryButton(it.title, it.onClick, Modifier.fillMaxWidth().padding(top = 24.dp), it.icon)
				}
				for (action in actions.drop(1)) {
					TonalButton(
						action.title, action.icon, action.onClick,
						Modifier.fillMaxWidth().padding(top = 14.dp).height(56.dp),
					)
				}
			}
		}
	}
}

/** The colour of the source, with the covers it showed last time. */
@Composable
fun SourceCovers(source: MangaSource, covers: List<String>, height: Dp, modifier: Modifier = Modifier) {
	val width = height * COVER_RATIO
	Box(
		modifier
			.size(width, height)
			.clip(RoundedCornerShape(40.dp))
			.background(source.cardColor()),
		contentAlignment = Alignment.Center,
	) {
		if (covers.isEmpty()) {
			SourceMark(source, 96.dp, background = Color.White.copy(alpha = 0.14f))
		} else {
			FannedCovers(source, covers, width * 0.5f)
		}
	}
}
