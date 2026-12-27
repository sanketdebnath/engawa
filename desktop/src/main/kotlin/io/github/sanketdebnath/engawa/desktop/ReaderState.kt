package io.github.sanketdebnath.engawa.desktop

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import io.github.sanketdebnath.engawa.core.prefs.ReaderMode
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import org.koitharu.kotatsu.parsers.model.ContentType
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaChapter
import org.koitharu.kotatsu.parsers.model.MangaPage
import org.koitharu.kotatsu.parsers.model.ParserMangaSource

/** The Android app takes a page of this shape for a part of a strip as well. */
private const val STRIP_RATIO = 1.8f

private const val MAX_ZOOM = 4f

private val StripGenres = listOf("webtoon", "long strip", "manhwa", "manhua")

/**
 * A chapter that lies open.
 *
 * @param chapters of one translation, first to last
 * @param isIncognito leaves the history and the statistics as they are
 */
class ReaderState(
	val manga: Manga,
	val chapters: List<MangaChapter>,
	startChapterId: Long,
	startPage: Int,
	val isIncognito: Boolean = false,
) {

	var chapterIndex by mutableIntStateOf(chapters.indexOfFirst { it.id == startChapterId }.coerceAtLeast(0))
		private set
	var pages by mutableStateOf<List<MangaPage>?>(null)
		private set

	/** The first page on the screen, counted from 0. */
	var page by mutableIntStateOf(startPage)
		private set
	var isAtEnd by mutableStateOf(false)
		private set
	var zoom by mutableFloatStateOf(1f)
		private set
	var isChapterListOpen by mutableStateOf(false)
	var isDouble by mutableStateOf(true)
		private set

	/** What the reader chose for this manga. Until then its look decides. */
	var chosenMode by mutableStateOf<ReaderMode?>(null)
	private var looksLikeStrip by mutableStateOf(manga.isProbablyStrip())

	/** A small window has no room for two pages, whatever the reader prefers. */
	var hasRoomForTwo by mutableStateOf(true)

	/** Height by width of the pages that have arrived. */
	private val shapes = mutableStateMapOf<Int, Float>()

	/** Asks a strip to move, by parts of the window. */
	val scrolls = MutableSharedFlow<Float>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

	/** Asks a strip to show a page. */
	val jumps = MutableSharedFlow<Int>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

	val isStrip: Boolean
		get() = chosenMode?.let { it == ReaderMode.WEBTOON } ?: looksLikeStrip
	val isRightToLeft: Boolean
		get() = chosenMode == ReaderMode.REVERSED
	val chapter: MangaChapter
		get() = chapters[chapterIndex]
	val nextChapter: MangaChapter?
		get() = chapters.getOrNull(chapterIndex + 1)

	private val spreads by derivedStateOf {
		val wide = shapes.filterValues { it < 1f }.keys
		spreadsOf(pages?.size ?: 0, wide, isDouble && hasRoomForTwo)
	}

	/** The pages that are on the screen together. */
	val shown: IntRange
		get() = if (isStrip) page..page else spreads.find { page in it } ?: page..page

	/** How much of the manga has been read, the way the Android app counts it. */
	val progress: Float
		get() {
			val pageCount = pages?.size?.takeIf { it > 0 } ?: return 0f
			return (chapterIndex + (shown.last + 1f) / pageCount) / chapters.size
		}

	fun onPagesLoaded(loaded: List<MangaPage>) {
		page = page.coerceIn(0, loaded.lastIndex.coerceAtLeast(0))
		pages = loaded
	}

	fun onShapeKnown(index: Int, ratio: Float) {
		shapes[index] = ratio
		// The first pages are often a cover or a notice of another shape
		if (ratio > STRIP_RATIO && index >= (pages?.size ?: 0) * 0.3f) {
			looksLikeStrip = true
		}
	}

	fun shapeOf(index: Int): Float? = shapes[index]

	/** Where the reader has scrolled to in a strip. */
	fun onScrolledTo(index: Int) {
		page = index.coerceIn(0, pages?.lastIndex?.coerceAtLeast(0) ?: return)
	}

	fun chooseMode(mode: ReaderMode) {
		chosenMode = mode
		isAtEnd = false
		zoom = 1f
	}

	fun changeZoom(factor: Float) {
		zoom = (zoom * factor).coerceIn(if (isStrip) 0.5f else 1f, MAX_ZOOM)
	}

	fun next() {
		val after = shown.last + 1
		when {
			isAtEnd -> openChapter(chapterIndex + 1)
			after < (pages?.size ?: return) -> page = after
			else -> isAtEnd = true
		}
	}

	fun previous() {
		val before = shown.first - 1
		when {
			isAtEnd -> isAtEnd = false
			before >= 0 -> page = spreads.find { before in it }?.first ?: before
			chapterIndex > 0 -> openChapter(chapterIndex - 1, atPage = Int.MAX_VALUE)
		}
	}

	fun show(index: Int) {
		val last = pages?.lastIndex ?: return
		isAtEnd = false
		page = index.coerceIn(0, last.coerceAtLeast(0))
		jumps.tryEmit(page)
	}

	fun openChapter(index: Int, atPage: Int = 0) {
		if (index !in chapters.indices) {
			return
		}
		chapterIndex = index
		pages = null
		shapes.clear()
		page = atPage
		isAtEnd = false
	}

	fun togglePair() {
		if (isStrip) {
			chooseMode(ReaderMode.STANDARD)
			isDouble = true
		} else {
			isDouble = !isDouble
		}
	}

	/** @return whether the key did something */
	fun onKey(key: Key, isCtrlPressed: Boolean): Boolean {
		if (isCtrlPressed) {
			when (key) {
				Key.Equals, Key.Plus, Key.NumPadAdd -> changeZoom(1.25f)
				Key.Minus, Key.NumPadSubtract -> changeZoom(0.8f)
				Key.Zero, Key.NumPad0 -> zoom = 1f
				else -> return false
			}
			return true
		}
		when (key) {
			Key.DirectionRight -> if (isRightToLeft) turn(-1) else turn(1)
			Key.DirectionLeft -> if (isRightToLeft) turn(1) else turn(-1)
			Key.PageDown, Key.Spacebar -> turn(1)
			Key.PageUp -> turn(-1)
			Key.DirectionDown -> if (isStrip) scrolls.tryEmit(0.25f) else next()
			Key.DirectionUp -> if (isStrip) scrolls.tryEmit(-0.25f) else previous()
			Key.MoveHome -> show(0)
			Key.MoveEnd -> show(Int.MAX_VALUE)
			Key.N -> openChapter(chapterIndex + 1)
			Key.P -> openChapter(chapterIndex - 1)
			Key.D -> togglePair()
			Key.C -> isChapterListOpen = !isChapterListOpen
			else -> return false
		}
		return true
	}

	private fun turn(direction: Int) {
		when {
			isStrip -> scrolls.tryEmit(0.9f * direction)
			direction > 0 -> next()
			else -> previous()
		}
	}
}

/**
 * Which pages lie side by side. The cover stands alone, as in a printed book, so that a picture over two pages
 * meets in the middle. A page that is wide already stands alone too.
 */
internal fun spreadsOf(count: Int, wide: Set<Int>, isDouble: Boolean): List<IntRange> = buildList {
	var index = 0
	while (index < count) {
		val hasPartner = isDouble && index > 0 && index + 1 < count && index !in wide && index + 1 !in wide
		val last = if (hasPartner) index + 1 else index
		add(index..last)
		index = last + 1
	}
}

private fun Manga.isProbablyStrip(): Boolean {
	val type = (source as? ParserMangaSource)?.contentType
	return type == ContentType.MANHWA || type == ContentType.MANHUA ||
		tags.any { tag -> StripGenres.any { tag.title.equals(it, ignoreCase = true) } }
}
