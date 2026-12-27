package io.github.sanketdebnath.engawa.desktop

import androidx.compose.ui.input.key.Key
import io.github.sanketdebnath.engawa.desktop.ui.webAddress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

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
}
