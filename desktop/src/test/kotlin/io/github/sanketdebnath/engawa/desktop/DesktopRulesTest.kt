package io.github.sanketdebnath.engawa.desktop

import androidx.compose.ui.input.key.Key
import io.github.sanketdebnath.engawa.core.model.LocalMangaSource
import io.github.sanketdebnath.engawa.desktop.ui.webAddress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.koitharu.kotatsu.parsers.model.MangaChapter
import java.io.File
import java.util.Locale

class DesktopRulesTest {

	private val home = File("home").absoluteFile

	@Test
	fun dataFolderFollowsTheSystem() {
		val local = File(home, "local")
		val shared = File(home, "shared")
		assertEquals(File(local, "Engawa"), folder("Windows 11") { local.path })
		assertEquals(File(shared, "engawa"), folder("Linux") { shared.path })
		assertEquals(File(home, ".local/share/engawa"), folder("Linux") { null })
		assertEquals(File(home, ".local/share/engawa"), folder("Linux") { "relative" })
		assertEquals(File("there"), folder("Linux", "--data=there") { null })
	}

	@Test
	fun onlyWebAddressesOpen() {
		assertNotNull(webAddress("https://example.org/manga"))
		for (address in listOf("file:///C:/Windows/notepad.exe", "ms-settings:", "javascript:alert(1)", "https:", "", "a b")) {
			assertNull(address, webAddress(address))
		}
	}

	@Test
	fun chaptersComeFromOneTranslation() {
		val chapters = listOf(chapter(1, "A"), chapter(2, "B"), chapter(3, "B"))
		assertEquals(listOf(1L), chaptersOfOneBranch(chapters, currentId = 1L).map { it.id })
		assertEquals(listOf(2L, 3L), chaptersOfOneBranch(chapters, currentId = null).map { it.id })
		assertTrue(chaptersOfOneBranch(emptyList(), currentId = 1L).isEmpty())
	}

	@Test
	fun translationInTheReadersLanguageComesFirst() {
		val chapters = listOf(chapter(1, "English (Group)"), chapter(2, "Français"), chapter(3, "Français"))
		assertEquals(listOf(1L), chaptersOfOneBranch(chapters, null, Locale.UK).map { it.id })
		assertEquals(listOf(2L, 3L), chaptersOfOneBranch(chapters, null, Locale.FRANCE).map { it.id })
		assertEquals(listOf(2L, 3L), chaptersOfOneBranch(chapters, null, Locale.JAPAN).map { it.id })
	}

	@Test
	fun lettersStayWithTheSearch() {
		val state = WindowState().apply { isSearchFocused = true }
		assertFalse(state.onKey(Key.G, isCtrlPressed = false))
		assertFalse(state.isGrid)
		state.isSearchFocused = false
		assertTrue(state.onKey(Key.G, isCtrlPressed = false))
		assertTrue(state.isGrid)
	}

	@Test
	fun keysWorkAgainAfterLeavingASearch() {
		val state = WindowState().apply { isSearchFocused = true }
		state.open(Section.FAVOURITES)
		assertTrue(state.onKey(Key.G, isCtrlPressed = false))
	}

	@Test
	fun escapeClearsTheSearchBeforeItClosesThePane() {
		val state = WindowState().apply {
			query = "ferry"
			isPaneOpen = true
		}
		assertTrue(state.onKey(Key.Escape, isCtrlPressed = false))
		assertEquals("" to true, state.query to state.isPaneOpen)
		assertTrue(state.onKey(Key.Escape, isCtrlPressed = false))
		assertFalse(state.isPaneOpen)
		assertFalse(state.onKey(Key.Escape, isCtrlPressed = false))
	}

	private fun folder(system: String, vararg arguments: String, environment: (String) -> String?) =
		dataFolder(arrayOf(*arguments), system, home, environment)

	private fun chapter(id: Long, branch: String) = MangaChapter(
		id = id,
		title = null,
		number = id.toFloat(),
		volume = 0,
		url = "",
		scanlator = null,
		uploadDate = 0L,
		branch = branch,
		source = LocalMangaSource,
	)
}
