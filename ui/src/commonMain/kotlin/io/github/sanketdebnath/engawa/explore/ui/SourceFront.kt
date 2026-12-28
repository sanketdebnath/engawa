package io.github.sanketdebnath.engawa.explore.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.ic_add
import io.github.sanketdebnath.engawa.ui.resources.source_add_hint
import io.github.sanketdebnath.engawa.ui.resources.source_available
import io.github.sanketdebnath.engawa.ui.resources.source_browse
import io.github.sanketdebnath.engawa.ui.resources.source_caption_used
import io.github.sanketdebnath.engawa.ui.resources.source_check_hint
import io.github.sanketdebnath.engawa.ui.resources.source_do_check
import io.github.sanketdebnath.engawa.ui.resources.source_kept_front
import io.github.sanketdebnath.engawa.ui.resources.source_move_hint
import io.github.sanketdebnath.engawa.ui.resources.source_move_manga
import io.github.sanketdebnath.engawa.ui.resources.source_needs_check
import io.github.sanketdebnath.engawa.ui.resources.source_not_opened
import io.github.sanketdebnath.engawa.ui.resources.source_not_working
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The front of a source in the Deck. The [modifier] brings its shape and what a click does. */
@Composable
fun SourceFront(item: SourceDeckItem, coverWidth: Dp, modifier: Modifier = Modifier) {
	Box(modifier.background(item.color())) {
		when (item) {
			is SourceDeckItem.Add -> {
				Icon(
					painter = painterResource(Res.drawable.ic_add),
					contentDescription = null,
					modifier = Modifier
						.align(Alignment.Center)
						.size(96.dp),
					tint = Color.White,
				)
				if (item.hasNewSources) {
					NewSourcesDot(
						Modifier
							.align(Alignment.TopEnd)
							.padding(28.dp),
					)
				}
			}

			is SourceDeckItem.Source -> if (item.card.covers.isEmpty()) {
				SourceMark(
					source = item.card.source,
					size = 128.dp,
					modifier = Modifier.align(Alignment.Center),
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
						.padding(top = 44.dp, bottom = 36.dp),
				)
			}
		}
		Row(
			modifier = Modifier
				.align(Alignment.BottomStart)
				.fillMaxWidth()
				// Large text reaches up to the covers
				.background(Brush.verticalGradient(0f to Color.Transparent, 0.25f to item.color()))
				.padding(20.dp),
			horizontalArrangement = Arrangement.spacedBy(12.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			if (item is SourceDeckItem.Source && item.card.covers.isNotEmpty()) {
				SourceMark(
					source = item.card.source,
					size = 52.dp,
					background = Color.White.copy(alpha = 0.94f),
					textColor = item.color(),
				)
			}
			Text(
				text = item.state(),
				style = MaterialTheme.typography.labelLarge,
				color = Color.White,
				maxLines = 2,
				overflow = TextOverflow.Ellipsis,
			)
		}
	}
}

@Composable
private fun SourceDeckItem.state(): String = when (this) {
	is SourceDeckItem.Add -> stringResource(Res.string.source_available, "%,d".format(availableCount))
	is SourceDeckItem.Source -> when {
		card.isBroken -> stringResource(Res.string.source_not_working)
		card.needsCheck -> stringResource(Res.string.source_needs_check)
		card.source.isPinned -> stringResource(Res.string.source_kept_front)
		card.libraryCount == 0 && card.lastUsedAt == 0L -> stringResource(Res.string.source_not_opened)
		else -> libraryText(card)
	}
}

/** What stands under the name of the card. */
@Composable
fun SourceDeckItem.caption(): String = when (this) {
	is SourceDeckItem.Add -> stringResource(Res.string.source_add_hint)
	is SourceDeckItem.Source -> when {
		card.isBroken -> stringResource(Res.string.source_move_hint)
		card.needsCheck -> stringResource(Res.string.source_check_hint)
		card.lastUsedAt > 0L -> stringResource(
			Res.string.source_caption_used,
			card.source.languageName(),
			lastUsedText(card).replaceFirstChar { it.lowercase() },
		)

		else -> card.source.languageName()
	}
}

@Composable
fun SourceDeckItem.Source.mainActionLabel(): String = when {
	card.isBroken -> stringResource(Res.string.source_move_manga)
	card.needsCheck -> stringResource(Res.string.source_do_check)
	else -> stringResource(Res.string.source_browse, title())
}
