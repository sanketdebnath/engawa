package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.read_chapter
import io.github.sanketdebnath.engawa.desktop.resources.try_again
import io.github.sanketdebnath.engawa.library.ui.DeckBack
import io.github.sanketdebnath.engawa.library.ui.DeckProgress
import io.github.sanketdebnath.engawa.library.ui.deckReadLabel
import io.github.sanketdebnath.engawa.library.ui.positionText
import io.github.sanketdebnath.engawa.list.domain.ReadingProgress
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource

/**
 * The manga as large covers.
 *
 * @param caption stands under the current cover, in place of where the reader stopped
 * @param entriesOf see [MangaMenu]
 */
@Composable
fun Deck(
	items: List<MangaListModel>,
	current: MangaListModel,
	caption: String?,
	entriesOf: @Composable (MangaListModel) -> List<MenuEntry>,
	progress: DeckProgress?,
	back: DeckBack,
	steps: Flow<Int>,
	isCompact: Boolean,
	onChoose: (MangaListModel) -> Unit,
	onShowDetails: () -> Unit,
	onNearEnd: () -> Unit,
	onRead: () -> Unit,
	onRetry: () -> Unit,
) = CardDeck(
	items = items,
	current = current,
	keyOf = { it.id },
	titleOf = { it.title },
	steps = steps,
	isCompact = isCompact,
	onChoose = onChoose,
	onOpen = onShowDetails,
	card = { item, modifier -> MangaMenu(item.manga, { entriesOf(item) }) { Cover(item.toMangaWithOverride(), modifier) } },
	thumbnail = { item, isCurrent -> Box { Thumbnail(item, isCurrent) } },
	onNearEnd = onNearEnd,
) {
	Caption(current, caption, progress, back, onRead, onRetry)
}

@Composable
private fun Caption(
	item: MangaListModel,
	caption: String?,
	progress: DeckProgress?,
	back: DeckBack,
	onRead: () -> Unit,
	onRetry: () -> Unit,
) {
	val text = if (back is DeckBack.Failed) failureText(back.error) else caption ?: positionText(item, progress)
	Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 2)
	progress?.percent?.takeIf(ReadingProgress::isValid)?.let { ProgressWave(it) }
	val button = Modifier.fillMaxWidth().padding(top = 4.dp)
	if (back is DeckBack.Failed) {
		PrimaryButton(stringResource(Res.string.try_again), onRetry, button)
	} else {
		PrimaryButton(
			label = readLabel(item, progress),
			onClick = onRead,
			modifier = button,
			icon = Icons.Play,
			isEnabled = back is DeckBack.Ready && back.chapters.isNotEmpty(),
		)
	}
}

/** Names the chapter where the reader waits for the start of a new one. */
@Composable
private fun readLabel(item: MangaListModel, progress: DeckProgress?): String {
	val next = progress?.chapter?.takeIf { item.counter > 0 && progress.page == 1 && !progress.isCompleted }
	return if (next == null) {
		stringResource(deckReadLabel(progress))
	} else {
		stringResource(Res.string.read_chapter, chapterName(next))
	}
}

@Composable
private fun ProgressWave(progress: Float) {
	val color = MaterialTheme.colorScheme.onSurface
	Canvas(Modifier.fillMaxWidth().height(12.dp)) {
		val half = 6.dp.toPx()
		val inset = 2.dp.toPx()
		val middle = size.height / 2
		val end = size.width * progress
		val stroke = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
		var x = inset
		var isUp = true
		val wave = Path().apply { moveTo(x, middle) }
		while (x + half <= end) {
			wave.relativeQuadraticTo(half / 2, if (isUp) -half else half, half, 0f)
			x += half
			isUp = !isUp
		}
		drawPath(wave, color, style = stroke)
		val rest = x + 8.dp.toPx()
		if (rest < size.width - inset) {
			drawLine(
				color, Offset(rest, middle), Offset(size.width - inset, middle), stroke.width, StrokeCap.Round,
				alpha = 0.3f,
			)
		}
	}
}

@Composable
private fun BoxScope.Thumbnail(item: MangaListModel, isCurrent: Boolean) {
	val colors = MaterialTheme.colorScheme
	if (isCurrent) {
		Box(
			Modifier
				.align(Alignment.Center)
				.size(46.dp, 64.dp)
				.border(3.dp, colors.onSurface, RoundedCornerShape(16.dp)),
		)
	}
	Cover(
		item.toMangaWithOverride(),
		Modifier
			.align(Alignment.Center)
			.size(if (isCurrent) 40.dp else 32.dp, if (isCurrent) 58.dp else 46.dp)
			.alpha(if (isCurrent) 1f else 0.7f)
			.clip(RoundedCornerShape(if (isCurrent) 13.dp else 10.dp)),
		hasTitle = false,
	)
	if (item.counter > 0) {
		Box(
			Modifier
				.align(Alignment.TopEnd)
				.offset(x = if (isCurrent) 1.dp else 8.dp, y = if (isCurrent) 1.dp else (-8).dp)
				.background(colors.surface, CircleShape)
				.padding(3.dp)
				.size(10.dp)
				.background(colors.onSurface, CircleShape),
		)
	}
}
