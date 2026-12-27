package io.github.sanketdebnath.engawa.core.prefs

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FileStoreTest {

	@get:Rule
	val folder = TemporaryFolder()

	private val file by lazy { File(folder.root, "new/settings.json") }

	@Test
	fun valuesSurviveARestart() {
		val settings = AppSettings(FileStore(file))
		settings.gridSize = 80
		settings.readerAutoscrollSpeed = 1f
		settings.isLibraryGrid = true
		settings.mainNavItems = listOf(NavItem.EXPLORE, NavItem.HISTORY)
		settings.closeTip("welcome")

		val restarted = AppSettings(FileStore(file))
		assertEquals(80, restarted.gridSize)
		assertEquals(1f, restarted.readerAutoscrollSpeed)
		assertTrue(restarted.isLibraryGrid)
		assertEquals(listOf(NavItem.EXPLORE, NavItem.HISTORY), restarted.mainNavItems)
		assertEquals(false, restarted.isTipEnabled("welcome"))
	}

	@Test
	fun onlyRealChangesAreReported() = runTest(UnconfinedTestDispatcher()) {
		val store = FileStore(file)
		val changes = ArrayList<String?>()
		val job = launch { store.changes.toList(changes) }
		store.edit { putInt("size", 1) }
		store.edit { putInt("size", 1) }
		store.edit {
			putBoolean("other", true)
			clear()
		}
		assertEquals(listOf("size", null, "size", "other"), changes)
		assertEquals(mapOf("other" to true), store.all)
		job.cancel()
	}

	@Test
	fun brokenFileIsKeptAside() {
		file.parentFile.mkdirs()
		file.writeText("{ half")
		assertNull(FileStore(file).getString("any", null))
		assertEquals("{ half", File(file.path + ".broken").readText())
	}

	/** JSON has neither sets nor a difference between 1 and 1.0. */
	@Test
	fun backupBringsBackEveryType() {
		val settings = AppSettings(FileStore(file))
		settings.appPassword = "of this device"
		settings.restoreBackupValues(
			mapOf(
				AppSettings.KEY_READER_AUTOSCROLL_SPEED to 1,
				AppSettings.KEY_CF_CONTRAST to 0.25,
				AppSettings.KEY_READER_CROP to listOf("2"),
				AppSettings.KEY_GRID_SIZE to 120,
				AppSettings.KEY_APP_PASSWORD to "of the backup",
			),
		)
		assertEquals(1f, settings.readerAutoscrollSpeed)
		assertEquals(0.25f, settings.readerColorFilter?.contrast)
		assertTrue(settings.isPagesCropEnabled(ReaderMode.WEBTOON))
		assertEquals(120, settings.gridSize)
		assertEquals("of this device", settings.appPassword)
	}
}
