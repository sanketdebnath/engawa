package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.prefs.ReaderMode
import io.github.sanketdebnath.engawa.desktop.ReaderState
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.back_to_deck
import io.github.sanketdebnath.engawa.desktop.resources.back_to_details
import io.github.sanketdebnath.engawa.desktop.resources.chapter_number
import io.github.sanketdebnath.engawa.desktop.resources.chapter_unnumbered
import io.github.sanketdebnath.engawa.desktop.resources.chapters_key
import io.github.sanketdebnath.engawa.desktop.resources.finished_chapter
import io.github.sanketdebnath.engawa.desktop.resources.finished_manga
import io.github.sanketdebnath.engawa.desktop.resources.finished_manga_text
import io.github.sanketdebnath.engawa.desktop.resources.full_screen
import io.github.sanketdebnath.engawa.desktop.resources.mode_ltr
import io.github.sanketdebnath.engawa.desktop.resources.mode_rtl
import io.github.sanketdebnath.engawa.desktop.resources.mode_strip
import io.github.sanketdebnath.engawa.desktop.resources.next_chapter
import io.github.sanketdebnath.engawa.desktop.resources.next_is
import io.github.sanketdebnath.engawa.desktop.resources.page_of
import io.github.sanketdebnath.engawa.desktop.resources.page_position
import io.github.sanketdebnath.engawa.desktop.resources.pages_of
import io.github.sanketdebnath.engawa.desktop.resources.previous_chapter
import io.github.sanketdebnath.engawa.desktop.resources.read_chapter
import io.github.sanketdebnath.engawa.desktop.resources.reader_options
import io.github.sanketdebnath.engawa.desktop.resources.two_pages
import io.github.sanketdebnath.engawa.desktop.resources.zoom_in
import io.github.sanketdebnath.engawa.desktop.resources.zoom_out
import io.github.sanketdebnath.engawa.ui.resources.incognito_mode
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.MangaChapter
import io.github.sanketdebnath.engawa.ui.resources.Res as SharedRes
import kotlin.math.roundToInt

private val Modes: List<Pair<ReaderMode, StringResource>> = listOf(
	ReaderMode.STANDARD to Res.string.mode_ltr,
	ReaderMode.REVERSED to Res.string.mode_rtl,
	ReaderMode.WEBTOON to Res.string.mode_strip,
)

/** @param hover learns whether the mouse rests on a control, which then has to stay */
@Composable
fun ReaderControls(
	reader: ReaderState,
	hover: MutableInteractionSource,
	isFullscreen: Boolean,
	isMenuOpen: Boolean,
	onMenu: (Boolean) -> Unit,
	onFullscreen: () -> Unit,
	onClose: () -> Unit,
) = Box(Modifier.fillMaxSize()) {
	if (reader.isChapterListOpen) {
		ChapterPanel(reader, hover, Modifier.align(Alignment.CenterEnd).padding(top = TitleBarHeight))
		return@Box
	}
	Panel(24, hover, Modifier.padding(start = 40.dp, top = if (isFullscreen) 24.dp else TitleBarHeight + 24.dp)) {
		Row(verticalAlignment = Alignment.CenterVertically) {
			RoundButton(Icons.ArrowBack, stringResource(Res.string.back_to_details), onClose)
			if (reader.isIncognito) {
				Text(
					stringResource(SharedRes.string.incognito_mode),
					Modifier.padding(start = 4.dp, end = 20.dp),
					style = MaterialTheme.typography.labelLarge,
				)
			}
		}
	}
	Panel(32, hover, Modifier.align(Alignment.CenterEnd).padding(end = 32.dp)) {
		Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
			RoundButton(Icons.List, stringResource(Res.string.chapters_key), { reader.isChapterListOpen = true })
			RoundButton(
				Icons.TwoPages, stringResource(Res.string.two_pages), { reader.togglePair() },
				isOn = reader.isDouble && !reader.isStrip,
			)
			RoundButton(Icons.ZoomIn, stringResource(Res.string.zoom_in), { reader.changeZoom(1.25f) })
			RoundButton(Icons.ZoomOut, stringResource(Res.string.zoom_out), { reader.changeZoom(0.8f) })
			RoundButton(Icons.Fullscreen, stringResource(Res.string.full_screen), onFullscreen, isOn = isFullscreen)
			Box {
				RoundButton(Icons.Tune, stringResource(Res.string.reader_options), { onMenu(true) })
				ModeMenu(reader, isMenuOpen) { onMenu(false) }
			}
		}
	}
	reader.pages?.let { pages ->
		Panel(
			36,
			hover,
			Modifier.align(Alignment.BottomCenter).padding(horizontal = 24.dp).padding(bottom = 24.dp).widthIn(max = 860.dp),
		) { PositionBar(reader, pages.size) }
	}
}

@Composable
private fun Panel(
	corner: Int,
	hover: MutableInteractionSource,
	modifier: Modifier,
	content: @Composable () -> Unit,
) {
	Box(
		modifier
			.hoverable(hover)
			.clip(RoundedCornerShape(corner.dp))
			.background(MaterialTheme.colorScheme.surfaceContainerHigh)
			// A click between two buttons would turn the page behind them
			.pointerInput(Unit) { detectTapGestures {} },
	) { content() }
}

@Composable
private fun ModeMenu(reader: ReaderState, isOpen: Boolean, onClose: () -> Unit) {
	val current = when {
		reader.isStrip -> ReaderMode.WEBTOON
		reader.isRightToLeft -> ReaderMode.REVERSED
		else -> ReaderMode.STANDARD
	}
	DropdownMenu(isOpen, onClose) {
		for ((mode, title) in Modes) {
			DropdownMenuItem(
				text = { Text(stringResource(title)) },
				onClick = {
					reader.chooseMode(mode)
					onClose()
				},
				leadingIcon = { if (mode == current) Icon(Icons.Check, contentDescription = null) },
			)
		}
	}
}

@Composable
private fun PositionBar(reader: ReaderState, pageCount: Int) {
	// Every page on the way would otherwise start to load
	var dragged by remember { mutableStateOf<Int?>(null) }
	val first = dragged ?: reader.shown.first
	val last = dragged ?: reader.shown.last
	Row(
		Modifier.height(72.dp).padding(horizontal = 12.dp),
		horizontalArrangement = Arrangement.spacedBy(14.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		RoundButton(
			Icons.PreviousChapter, stringResource(Res.string.previous_chapter),
			{ reader.openChapter(reader.chapterIndex - 1) },
			isEnabled = reader.chapterIndex > 0,
		)
		Text(
			if (first == last) {
				stringResource(Res.string.page_of, first + 1, pageCount)
			} else {
				stringResource(Res.string.pages_of, first + 1, last + 1, pageCount)
			},
			modifier = Modifier.width(150.dp),
			style = MaterialTheme.typography.labelLarge,
			textAlign = TextAlign.Center,
			maxLines = 1,
		)
		val colors = MaterialTheme.colorScheme
		val label = stringResource(Res.string.page_position)
		Slider(
			value = first.toFloat(),
			onValueChange = { dragged = it.roundToInt() },
			modifier = Modifier.weight(1f).semantics { contentDescription = label },
			onValueChangeFinished = {
				dragged?.let(reader::show)
				dragged = null
			},
			valueRange = 0f..(pageCount - 1).coerceAtLeast(1).toFloat(),
			colors = SliderDefaults.colors(
				thumbColor = colors.onSurface,
				activeTrackColor = colors.onSurface,
				inactiveTrackColor = colors.surfaceContainerHighest,
			),
		)
		RoundButton(
			Icons.NextChapter, stringResource(Res.string.next_chapter),
			{ reader.openChapter(reader.chapterIndex + 1) },
			isEnabled = reader.nextChapter != null,
		)
	}
}

@Composable
private fun ChapterPanel(reader: ReaderState, hover: MutableInteractionSource, modifier: Modifier) {
	Surface(
		modifier
			.padding(16.dp)
			.width(420.dp)
			.fillMaxHeight()
			.hoverable(hover)
			.pointerInput(Unit) { detectTapGestures {} },
		shape = RoundedCornerShape(32.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	) {
		Column(Modifier.padding(start = 24.dp, top = 20.dp, end = 24.dp), Arrangement.spacedBy(12.dp)) {
			Row(verticalAlignment = Alignment.CenterVertically) {
				Text(
					reader.manga.title,
					Modifier.weight(1f),
					style = MaterialTheme.typography.titleLarge,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
				)
				RoundButton(Icons.Close, stringResource(Res.string.chapters_key), { reader.isChapterListOpen = false })
			}
			ChapterList(reader.chapters, reader.chapter.id, reader.page) { chapter ->
				reader.isChapterListOpen = false
				reader.openChapter(reader.chapters.indexOf(chapter))
			}
		}
	}
}

/** What comes after the last page. */
@Composable
fun ChapterEnd(reader: ReaderState, onClose: () -> Unit, modifier: Modifier) {
	val next = reader.nextChapter
	Box(modifier) {
		Backdrop(reader.manga)
		Row(
			Modifier.align(Alignment.Center).padding(horizontal = 40.dp),
			horizontalArrangement = Arrangement.spacedBy(56.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Cover(reader.manga, Modifier.size(300.dp, 430.dp).clip(RoundedCornerShape(40.dp)))
			Column(Modifier.width(544.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
				Text(
					if (next == null) {
						stringResource(Res.string.finished_manga)
					} else {
						val names = listOfNotNull(chapterName(reader.chapter), reader.chapter.title).distinct()
						stringResource(Res.string.finished_chapter, names.joinToString())
					},
					style = MaterialTheme.typography.bodyLarge,
				)
				Text(
					if (next == null) {
						stringResource(Res.string.finished_manga_text)
					} else {
						stringResource(Res.string.next_is, next.title ?: chapterName(next))
					},
					style = MaterialTheme.typography.headlineLarge,
				)
				if (next != null) {
					PrimaryButton(
						stringResource(Res.string.read_chapter, chapterName(next)),
						{ reader.openChapter(reader.chapterIndex + 1) },
						Modifier.fillMaxWidth().padding(top = 12.dp).height(56.dp),
						Icons.Play,
					)
				}
				TonalButton(
					stringResource(Res.string.back_to_deck),
					icon = null,
					onClose,
					Modifier.fillMaxWidth().height(56.dp),
				)
			}
		}
	}
}

/** “chapter 43”, or its title where it has no number. */
@Composable
fun chapterName(chapter: MangaChapter): String {
	val number = chapter.numberString()
	return when {
		number != null -> stringResource(Res.string.chapter_number, number)
		else -> chapter.title?.ifBlank { null } ?: stringResource(Res.string.chapter_unnumbered)
	}
}
