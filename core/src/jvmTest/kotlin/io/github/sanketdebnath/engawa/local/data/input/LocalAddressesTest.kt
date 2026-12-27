package io.github.sanketdebnath.engawa.local.data.input

import io.github.sanketdebnath.engawa.core.model.TestMangaSource
import io.github.sanketdebnath.engawa.core.prefs.DownloadFormat
import io.github.sanketdebnath.engawa.core.util.ext.MimeType
import io.github.sanketdebnath.engawa.local.data.LocalAddress
import io.github.sanketdebnath.engawa.local.data.localFileOf
import io.github.sanketdebnath.engawa.local.data.output.LocalMangaOutput
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaChapter
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** History and bookmarks refer to local pages by these addresses, or by numbers made from them. */
class LocalAddressesTest {

	@get:Rule
	val folder = TemporaryFolder()

	private val root: File
		get() = folder.root

	@Test
	fun unusualNames() = runTest {
		val names = listOf("100% #1.png", "a%20b.png", "what?.png".takeIf { File.separatorChar == '/' }).filterNotNull()
		val manga = File(root, "50% [#2]").apply { names.forEach { page(it) } }
		val parser = LocalMangaParser(manga)
		val pages = parser.getPages(parser.getManga(withDetails = true).manga.chapters!!.single())
		assertEquals(names.toSet(), pages.mapTo(HashSet()) { localFileOf(it.url).readText() })
	}

	@Test
	fun addressesOfOlderVersions() = runTest {
		archive("a b.cbz", "1.png")
		val path = LocalAddress(root).toString().removePrefix("file://")
		for (address in listOf("cbz:$path/a b.cbz", "zip://$path/a b.cbz", "file+zip://$path/a%20b.cbz", "file://$path/a b.cbz")) {
			assertEquals("a b", LocalMangaParser(address).getManga(withDetails = false).manga.title.lowercase())
		}
	}

	/** The expected text comes from Android's own Uri, which wrote these addresses before. */
	@Test
	fun addresses() = runTest {
		File(root, "Plain & folder").apply {
			page("Page 1.png")
			page("Page 10.png")
			page("Page 2.png")
			page("It's a+b é ü 漫画.jpg")
		}
		File(root, "Chapter folders").apply {
			page("Chapter 1/01.png")
			page("Chapter 1/02.png")
			page("Chapter 2 é/a b.png")
			archive("Chapter 3 +x.cbz", "p 1.png", "p 2.png")
		}
		File(root, "Archives only").apply {
			mkdirs()
			archive("Ch 1 é.cbz", "in a folder/p 1.png")
		}
		archive("Single 'archive' é.cbz", "Ch 1/1.png", "Ch 1/2 b.png", "Ch 2/1.png")
		archive("Flat.zip", "1.png", "2.png")
		download(DownloadFormat.SINGLE_CBZ, "One file")
		download(DownloadFormat.MULTIPLE_CBZ, "Many files")

		val described = root.listFiles().orEmpty().sortedBy { it.name }.flatMap { describe(it) }
		assertEquals(EXPECTED, described.joinToString("\n"))
	}

	private suspend fun describe(file: File): List<String> {
		val parser = checkNotNull(LocalMangaParser.getOrNull(file))
		val manga = parser.getManga(withDetails = true).manga
		return buildList {
			add("${manga.title}: ${manga.url.short()} ${manga.coverUrl?.short()}")
			for (chapter in manga.chapters.orEmpty()) {
				add("  ${chapter.id} ${chapter.title}: ${chapter.url.short()}")
				parser.getPages(chapter).mapTo(this) { "    ${it.url.short()}" }
			}
		}
	}

	private fun String.short() = replace(LocalAddress(root).toString().removePrefix("file://"), "ROOT")

	private fun File.page(name: String) = File(this, name).run {
		parentFile?.mkdirs()
		writeText(name)
	}

	private fun archive(name: String, vararg entries: String) = root.archive(name, *entries)

	private fun File.archive(name: String, vararg entries: String) {
		ZipOutputStream(File(this, name).outputStream()).use { zip ->
			for (entry in entries) {
				zip.putNextEntry(ZipEntry(entry))
				zip.write(1)
				zip.closeEntry()
			}
		}
	}

	private suspend fun download(format: DownloadFormat, title: String) {
		val chapters = listOf("First & last", "Second é").mapIndexed { i, name ->
			MangaChapter(
				id = i + 1L,
				title = name,
				number = i + 1f,
				volume = 0,
				url = "/chapter/$i",
				scanlator = null,
				uploadDate = 0L,
				branch = null,
				source = TestMangaSource,
			)
		}
		val manga = Manga(
			id = title.length.toLong(),
			title = title,
			altTitles = emptySet(),
			url = "/$title",
			publicUrl = "https://example.org",
			rating = -1f,
			contentRating = null,
			coverUrl = null,
			tags = emptySet(),
			state = null,
			authors = emptySet(),
			chapters = chapters,
			source = TestMangaSource,
		)
		val image = File(root, "image").apply { writeText("image") }
		LocalMangaOutput.getOrCreate(root, manga, format).use { output ->
			output.addCover(image, MimeType("image/png"))
			for (chapter in chapters.withIndex()) {
				repeat(2) { output.addPage(chapter, image, it, MimeType("image/png")) }
				output.flushChapter(chapter.value)
			}
			output.finish()
		}
		image.delete()
	}

	private companion object {

		val EXPECTED = """
			Archives only: file://ROOT/Archives%20only file+zip://ROOT/Archives%20only/Ch 1 é.cbz#in%20a%20folder%2Fp%201.png
			  -8320085302997247145 Ch 1 é: file://ROOT/Archives%20only#Ch%201%20%C3%A9.cbz
			Chapter folders: file://ROOT/Chapter%20folders file://ROOT/Chapter%20folders/Chapter 1/01.png
			  -3838727351572161421 Chapter 1: file://ROOT/Chapter%20folders#Chapter%201
			    file://ROOT/Chapter%20folders/Chapter%201/01.png
			    file://ROOT/Chapter%20folders/Chapter%201/02.png
			  357238357959604636 Chapter 2 é: file://ROOT/Chapter%20folders#Chapter%202%20%C3%A9
			    file://ROOT/Chapter%20folders/Chapter%202%20%C3%A9/a b.png
			  -3207824668687345081 Chapter 3 +x: file://ROOT/Chapter%20folders#Chapter%203%20%2Bx.cbz
			    file+zip://ROOT/Chapter%20folders/Chapter%203%20%2Bx.cbz#p%201.png
			    file+zip://ROOT/Chapter%20folders/Chapter%203%20%2Bx.cbz#p%202.png
			Flat: file://ROOT/Flat.zip file+zip://ROOT/Flat.zip#1.png
			  1081989810475737251 : file+zip://ROOT/Flat.zip#.
			    file+zip://ROOT/Flat.zip#1.png
			    file+zip://ROOT/Flat.zip#2.png
			Many files: file://ROOT/Many_files file://ROOT/Many_files/cover.png
			  1 First & last: file://ROOT/Many_files#0_First_last.cbz
			    file+zip://ROOT/Many_files/0_First_last.cbz#00000000_00010000.png
			    file+zip://ROOT/Many_files/0_First_last.cbz#00000000_00010001.png
			  2 Second é: file://ROOT/Many_files#1_Second_.cbz
			    file+zip://ROOT/Many_files/1_Second_.cbz#00000000_00020000.png
			    file+zip://ROOT/Many_files/1_Second_.cbz#00000000_00020001.png
			One file: file://ROOT/One_file.cbz file+zip://ROOT/One_file.cbz#00000000_00000000.png
			  1 First & last: file://ROOT/One_file.cbz
			    file+zip://ROOT/One_file.cbz#00000000_00010000.png
			    file+zip://ROOT/One_file.cbz#00000000_00010001.png
			  2 Second é: file://ROOT/One_file.cbz
			    file+zip://ROOT/One_file.cbz#00000000_00020000.png
			    file+zip://ROOT/One_file.cbz#00000000_00020001.png
			Plain & folder: file://ROOT/Plain%20%26%20folder file://ROOT/Plain%20%26%20folder/It's a+b é ü 漫画.jpg
			  1081989810475737251 Plain & folder: file://ROOT/Plain%20%26%20folder#.
			    file://ROOT/Plain%20%26%20folder/./It's a+b é ü 漫画.jpg
			    file://ROOT/Plain%20%26%20folder/./Page 1.png
			    file://ROOT/Plain%20%26%20folder/./Page 2.png
			    file://ROOT/Plain%20%26%20folder/./Page 10.png
			Single 'archive' é: file://ROOT/Single%20'archive'%20%C3%A9.cbz file+zip://ROOT/Single%20'archive'%20%C3%A9.cbz#Ch%201%2F1.png
			  7096547112102497985 Ch 1: file+zip://ROOT/Single%20'archive'%20%C3%A9.cbz#Ch%201
			    file+zip://ROOT/Single%20'archive'%20%C3%A9.cbz#Ch%201%2F1.png
			    file+zip://ROOT/Single%20'archive'%20%C3%A9.cbz#Ch%201%2F2%20b.png
			  7096547112103421507 Ch 2: file+zip://ROOT/Single%20'archive'%20%C3%A9.cbz#Ch%202
			    file+zip://ROOT/Single%20'archive'%20%C3%A9.cbz#Ch%202%2F1.png
		""".trimIndent()
	}
}
