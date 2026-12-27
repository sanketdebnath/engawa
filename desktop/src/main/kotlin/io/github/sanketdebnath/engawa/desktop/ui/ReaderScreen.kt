package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.ui.compose.LocalCoverLoader
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.ReaderState
import io.github.sanketdebnath.engawa.desktop.network.Sources
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.chapter_failed
import io.github.sanketdebnath.engawa.desktop.resources.loading
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okio.IOException
import org.jetbrains.compose.resources.stringResource

private const val CONTROLS_SHOWN_MS = 2_500L
private const val PAGES_AHEAD = 3

/** The open chapter. Moving the mouse brings up the controls. */
@Composable
fun ReaderScreen(
	reader: ReaderState,
	library: Library,
	sources: Sources,
	isFullscreen: Boolean,
	onFullscreen: () -> Unit,
	onClose: () -> Unit,
) {
	var attempt by remember { mutableIntStateOf(0) }
	var error by remember { mutableStateOf<IOException?>(null) }
	LaunchedEffect(reader, reader.chapterIndex, attempt) {
		error = null
		try {
			val pages = sources.pages(reader.chapter)
			if (pages.isEmpty()) {
				throw IOException("The chapter has no pages")
			}
			reader.onPagesLoaded(pages)
		} catch (e: IOException) {
			error = e
		}
	}
	KeepProgress(reader, library)
	if (!reader.isIncognito) CountTime(reader, library)
	LoadAhead(reader, sources)

	var areControlsShown by remember { mutableStateOf(true) }
	var isMenuOpen by remember { mutableStateOf(false) }
	var movements by remember { mutableIntStateOf(0) }
	val controls = remember { MutableInteractionSource() }
	val isOnControls by controls.collectIsHoveredAsState()
	LaunchedEffect(movements, isOnControls, isMenuOpen) {
		if (!isOnControls && !isMenuOpen) {
			delay(CONTROLS_SHOWN_MS)
			areControlsShown = false
		}
	}
	BoxWithConstraints(
		Modifier
			.fillMaxSize()
			.background(MaterialTheme.colorScheme.surface)
			.onPointerEvent(PointerEventType.Move) { event ->
				val change = event.changes.first()
				// A new layout under a mouse that rests sends this event too
				if (change.position != change.previousPosition) {
					areControlsShown = true
					movements++
				}
			}
			.onPointerEvent(PointerEventType.Scroll, PointerEventPass.Initial) { event ->
				if (event.keyboardModifiers.isCtrlPressed) {
					val change = event.changes.first()
					reader.changeZoom(if (change.scrollDelta.y > 0) 0.9f else 1.11f)
					change.consume()
				}
			}
			.pointerInput(reader) {
				detectTapGestures { place ->
					val third = size.width / 3
					when {
						reader.isStrip || place.x.toInt() in third..third * 2 -> areControlsShown = !areControlsShown
						(place.x > third) != reader.isRightToLeft -> reader.next()
						else -> reader.previous()
					}
				}
			},
	) {
		val hasRoomForTwo = maxWidth > maxHeight * 1.05f
		SideEffect { reader.hasRoomForTwo = hasRoomForTwo }
		val content = Modifier.padding(top = if (isFullscreen) 0.dp else TitleBarHeight)
		val failure = error
		when {
			failure != null -> Box(Modifier.fillMaxSize(), Alignment.Center) {
				PageProblem(stringResource(Res.string.chapter_failed, chapterName(reader.chapter)), failure) { attempt++ }
			}

			reader.pages == null -> Box(Modifier.fillMaxSize(), Alignment.Center) {
				PageProgress(stringResource(Res.string.loading, chapterName(reader.chapter)))
			}

			reader.isStrip -> key(reader.chapterIndex) {
				PageStrip(reader, sources, content) { ChapterEnd(reader, onClose, it) }
			}

			reader.isAtEnd -> ChapterEnd(reader, onClose, Modifier.fillMaxSize())
			else -> Spread(reader, sources, content)
		}
		AnimatedVisibility(areControlsShown || reader.isChapterListOpen, enter = fadeIn(), exit = fadeOut()) {
			ReaderControls(
				reader = reader,
				hover = controls,
				isFullscreen = isFullscreen,
				isMenuOpen = isMenuOpen,
				onMenu = { isMenuOpen = it },
				onFullscreen = onFullscreen,
				onClose = onClose,
			)
		}
	}
}

@Composable
private fun KeepProgress(reader: ReaderState, library: Library) = LaunchedEffect(reader) {
	library.store(reader.manga)
	launch {
		reader.chosenMode = reader.chosenMode ?: library.readerMode(reader.manga)
		snapshotFlow { reader.chosenMode }.filterNotNull().collect { library.saveReaderMode(reader.manga, it) }
	}
	if (reader.isIncognito) return@LaunchedEffect
	snapshotFlow { if (reader.pages == null) null else reader.chapterIndex to reader.shown }
		.filterNotNull()
		.conflate()
		// Closing the reader right after a turn must not lose that page
		.collect { withContext(NonCancellable) { library.saveProgress(reader) } }
}

/** A window in the background stays open for hours, which is not reading. */
@Composable
private fun CountTime(reader: ReaderState, library: Library) {
	val window = LocalWindowInfo.current
	val mangaId = reader.manga.id
	LaunchedEffect(reader, window) {
		snapshotFlow { Triple(window.isWindowFocused, reader.chapter.id, reader.shown.first.takeIf { reader.pages != null }) }
			.collect { (isFocused, chapterId, page) ->
				when {
					!isFocused -> library.statsCollector.onPause(mangaId)
					page != null -> library.statsCollector.onStateChanged(mangaId, chapterId, page)
				}
			}
	}
	DisposableEffect(reader) { onDispose { library.statsCollector.onPause(mangaId) } }
}

/** Fetches the next pages, so that a turn does not have to wait. */
@Composable
private fun LoadAhead(reader: ReaderState, sources: Sources) {
	val loader = LocalCoverLoader.current
	val pages = reader.pages ?: return
	LaunchedEffect(pages, reader.shown.last) {
		for (index in reader.shown.last + 1..reader.shown.last + PAGES_AHEAD) {
			val page = pages.getOrNull(index) ?: break
			val url = try {
				sources.pageUrl(page)
			} catch (_: IOException) {
				// The page says so itself once the reader gets there
				break
			}
			val request = pageRequest(url, page).newBuilder()
				.listener(onSuccess = { _, result ->
					if (reader.pages === pages) {
						reader.onShapeKnown(index, result.image.height.toFloat() / result.image.width)
					}
				})
				.build()
			loader.execute(request)
		}
	}
}
