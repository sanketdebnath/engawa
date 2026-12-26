package io.github.sanketdebnath.engawa.core.db

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class MoveOldDatabaseTest {

	@get:Rule
	val folder = TemporaryFolder()

	private val old get() = File(folder.root, "old")
	private val new get() = File(folder.root, "new")

	@Test
	fun movesTheUnsavedChangesToo() {
		old.writeText("main")
		File(old.path + "-wal").writeText("changes")

		moveOldDatabase(old, new)

		assertEquals("main", new.readText())
		assertEquals("changes", File(new.path + "-wal").readText())
		assertFalse(old.exists())
	}

	@Test
	fun continuesAMoveThatWasCutOff() {
		old.writeText("main")
		File(new.path + "-wal").writeText("changes")

		moveOldDatabase(old, new)

		assertEquals("main", new.readText())
		assertEquals("changes", File(new.path + "-wal").readText())
	}

	@Test
	fun neverReplacesANewDatabase() {
		old.writeText("old library")
		new.writeText("new library")

		moveOldDatabase(old, new)

		assertEquals("new library", new.readText())
	}
}
