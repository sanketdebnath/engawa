package io.github.sanketdebnath.engawa.core.db

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MangaDatabaseTest {

	@get:Rule
	val helper: MigrationTestHelper = MigrationTestHelper(
		InstrumentationRegistry.getInstrumentation(),
		MangaDatabase::class.java,
	)

	private val migrations = getDatabaseMigrations(InstrumentationRegistry.getInstrumentation().targetContext)

	@Test
	fun versions() {
		val upgrades = migrations.filter { it.endVersion > it.startVersion }
		upgrades.forEachIndexed { i, migration ->
			assertEquals(i + 1, migration.startVersion)
			assertEquals(i + 2, migration.endVersion)
		}
		assertEquals(DATABASE_VERSION, upgrades.last().endVersion)
	}

	@Test
	fun prePopulate() = runTest {
		val database = Room.inMemoryDatabaseBuilder<MangaDatabase>(InstrumentationRegistry.getInstrumentation().targetContext)
			.addCallback(DatabasePrePopulateCallback("Read later"))
			.build()
		try {
			assertEquals("Read later", database.getFavouriteCategoriesDao().findAll().single().title)
		} finally {
			database.close()
		}
	}
}
