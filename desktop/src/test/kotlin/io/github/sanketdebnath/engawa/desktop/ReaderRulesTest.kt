package io.github.sanketdebnath.engawa.desktop

import androidx.compose.ui.input.key.Key
import io.github.sanketdebnath.engawa.core.parser.builtInParsers
import io.github.sanketdebnath.engawa.core.prefs.ReaderMode
import io.github.sanketdebnath.engawa.desktop.network.SourceBitmap
import io.github.sanketdebnath.engawa.desktop.ui.plainText
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.koitharu.kotatsu.parsers.bitmap.Rect
import org.koitharu.kotatsu.parsers.model.MangaListFilter
import org.koitharu.kotatsu.parsers.model.SortOrder
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

class ReaderRulesTest {

	private val sources = SampleSources()

	@Test
	fun pagesPairLikeInABook() {
		assertEquals(listOf(0..0, 1..2, 3..4, 5..5), spreadsOf(6, wide = emptySet(), isDouble = true))
		assertEquals(listOf(0..0, 1..1, 2..2, 3..4), spreadsOf(5, wide = setOf(2), isDouble = true))
		assertEquals(listOf(0..0, 1..1), spreadsOf(2, wide = emptySet(), isDouble = false))
		assertTrue(spreadsOf(0, wide = emptySet(), isDouble = true).isEmpty())
	}

	@Test
	fun turningLeadsThroughTheChapters() {
		val reader = reader(startPage = 29)
		reader.press(Key.DirectionRight)
		assertEquals(31..31, reader.shown)
		reader.press(Key.DirectionRight)
		assertTrue(reader.isAtEnd)
		reader.press(Key.DirectionRight)
		assertEquals(1 to 0, reader.chapterIndex to reader.page)
		reader.load()
		reader.press(Key.DirectionLeft)
		reader.load()
		// Going back leads to the last page and not to the first
		assertEquals(0 to 31, reader.chapterIndex to reader.page)
	}

	@Test
	fun arrowsFollowTheReadingDirection() {
		val reader = reader(startPage = 1).apply { chooseMode(ReaderMode.REVERSED) }
		reader.press(Key.DirectionLeft)
		assertEquals(3..4, reader.shown)
		reader.press(Key.Spacebar)
		assertEquals(5..6, reader.shown)
		reader.press(Key.DirectionRight)
		assertEquals(3..4, reader.shown)
	}

	@Test
	fun lastPageOfTheLastChapterCompletesTheManga() {
		val reader = reader(startPage = 0)
		reader.openChapter(reader.chapters.lastIndex)
		reader.load()
		reader.press(Key.MoveEnd)
		assertEquals(1f, reader.progress, 0.0001f)
		reader.next()
		reader.next()
		assertEquals(reader.chapters.lastIndex, reader.chapterIndex)
		assertFalse(reader.nextChapter != null)
	}

	@Test
	fun tallPagesMakeAStripUnlessTheReaderChose() {
		val reader = reader(startPage = 0)
		reader.onShapeKnown(0, 3f)
		assertFalse(reader.isStrip)
		reader.onShapeKnown(12, 3f)
		assertTrue(reader.isStrip)
		reader.press(Key.D)
		assertFalse(reader.isStrip)
	}

	@Test
	fun escapeClosesTheReaderAndReturnsToTheSource() {
		val state = WindowState().apply { open(Section.EXPLORE) }
		state.openSource(SourceList(source, sources))
		state.read(reader(startPage = 0))
		assertTrue(state.onKey(Key.Escape, isCtrlPressed = false))
		assertEquals(null to source, state.reader to state.source?.source)
	}

	@Test
	fun descriptionsLoseTheirTags() {
		assertEquals("One\ntwo & three\n\nfour", plainText("<p>One<br>two &amp; <i>three</i></p><p>four</p>"))
		assertEquals("", plainText(null))
	}

	@Test
	fun scrambledPagesArePutTogether() {
		val halves = BufferedImage(20, 10, BufferedImage.TYPE_INT_RGB).apply {
			createGraphics().run {
				color = Color.RED
				fillRect(0, 0, 10, 10)
				color = Color.BLUE
				fillRect(10, 0, 10, 10)
			}
		}
		val bytes = ByteArrayOutputStream().also { ImageIO.write(halves, "png", it) }.toByteArray()
		val whole = SourceBitmap.create(20, 10)
		val scrambled = SourceBitmap.decode(bytes)
		whole.drawBitmap(scrambled, Rect(10, 0, 20, 10), Rect(0, 0, 10, 10))
		whole.drawBitmap(scrambled, Rect(0, 0, 10, 10), Rect(10, 0, 20, 10))
		val result = ImageIO.read(ByteArrayInputStream(whole.toPng()))
		assertArrayEquals(
			intArrayOf(Color.BLUE.rgb, Color.RED.rgb),
			intArrayOf(result.getRGB(5, 5), result.getRGB(15, 5)),
		)
	}

	private val source = builtInParsers.sources.first { it.name == "MANGADEX" }

	private fun reader(startPage: Int): ReaderState = runBlocking {
		val manga = sources.details(sources.list(source, 0, SortOrder.POPULARITY, MangaListFilter.EMPTY).first())
		ReaderState(manga, manga.chapters.orEmpty(), startChapterId = 1L, startPage).also { it.load() }
	}

	private fun ReaderState.load() = runBlocking { onPagesLoaded(sources.pages(chapter)) }

	private fun ReaderState.press(key: Key) = assertTrue(onKey(key, isCtrlPressed = false))
}
