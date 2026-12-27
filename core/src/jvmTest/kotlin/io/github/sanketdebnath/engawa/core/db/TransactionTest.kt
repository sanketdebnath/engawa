package io.github.sanketdebnath.engawa.core.db

import io.github.sanketdebnath.engawa.core.model.TestMangaSource
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.prefs.ReaderMode
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.koitharu.kotatsu.parsers.model.Manga
import java.io.File

class TransactionTest {

	@get:Rule
	val folder = TemporaryFolder()

	private val db by lazy { MangaDatabase(File(folder.root, "test-db"), "Read later") }
	private val repository by lazy { MangaDataRepository(db) }
	private val manga = Manga(
		id = 1L,
		title = "Kept",
		altTitles = emptySet(),
		url = "/kept",
		publicUrl = "https://example.org/kept",
		rating = 0f,
		contentRating = null,
		coverUrl = null,
		tags = emptySet(),
		state = null,
		authors = emptySet(),
		source = TestMangaSource,
	)

	@After
	fun tearDown() = db.close()

	@Test
	fun innerTransactionIsPartOfTheOuterOne() = runTest {
		repository.saveReaderMode(manga, ReaderMode.WEBTOON)
		assertEquals(ReaderMode.WEBTOON, repository.getReaderMode(manga.id))
		assertNotNull(repository.findMangaById(manga.id, withChapters = false))
	}

	@Test
	fun failureTakesTheInnerTransactionBack() = runTest {
		runCatching {
			db.inTransaction {
				repository.storeManga(manga, replaceExisting = true)
				error("Stopped")
			}
		}
		assertNull(repository.findMangaById(manga.id, withChapters = false))
	}
}
