package io.github.sanketdebnath.engawa.desktop

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.request.SuccessResult
import io.github.sanketdebnath.engawa.core.exceptions.UnsupportedFileException
import io.github.sanketdebnath.engawa.desktop.network.ArchiveImages
import io.github.sanketdebnath.engawa.desktop.network.imageRequest
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.awt.image.BufferedImage
import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.imageio.ImageIO

class ImportTest : WindowTest() {

	private val downloads get() = File(folder.root, "manga")
	private val images = ImageLoader.Builder(PlatformContext.INSTANCE).components { add(ArchiveImages.Factory) }.build()

	/** Signs that end an address or stand for others in one. */
	private val archive by lazy {
		File(folder.newFolder("own"), "Low Tide #1 50%.cbz").also { file ->
			ZipOutputStream(file.outputStream()).use { zip ->
				zip.putNextEntry(ZipEntry("page #1.png"))
				ImageIO.write(BufferedImage(20, 30, BufferedImage.TYPE_INT_RGB), "png", zip)
			}
		}
	}

	private fun import(vararg files: File): List<Throwable> = runBlocking {
		withTimeout(10_000) { library.importer.start(files.toList()).await() }
	}

	@Test
	fun archivesAndFoldersAreReadFromTheirCopies() = runBlocking {
		val comic = folder.newFolder("Night Bus")
		File(comic, "Chapter 1").mkdir()
		ImageIO.write(BufferedImage(20, 30, BufferedImage.TYPE_INT_RGB), "png", File(comic, "Chapter 1/1.png"))
		assertEquals(emptyList<Throwable>(), import(archive, comic))
		assertTrue("The own file stays", archive.exists())
		archive.delete()
		comic.deleteRecursively()

		val sources = library.withSaved(web)
		val list = library.discovery.onDeviceViewModel()
		val saved = withTimeout(10_000) {
			list.content.map { it.filterIsInstance<MangaListModel>() }.first { it.size == 2 }
		}
		for (item in saved) {
			val chapter = sources.details(item.manga).chapters.orEmpty().single()
			val page = sources.pages(chapter).single()
			for (address in listOf(sources.pageUrl(page), item.manga.coverUrl)) {
				val result = images.execute(imageRequest(address, item.manga.source))
				assertTrue("$address: $result", result is SuccessResult)
			}
		}
	}

	@Test
	fun whatCannotBeReadIsRefusedAndLeavesNothing() {
		val text = folder.newFile("notes.txt")
		assertTrue(import(text).single() is UnsupportedFileException)
		downloads.mkdirs()
		assertTrue("Copying it would never end", import(folder.root).single() is IOException)
		assertFalse(File(downloads, "notes.txt").exists())
		assertEquals(0, downloads.list()?.size)
	}

	@Test
	fun fileThatIsAlreadyThereIsKept() {
		import(archive)
		val copy = File(downloads, archive.name)
		assertEquals(emptyList<Throwable>(), import(copy))
		assertTrue(copy.length() > 0)
	}

	@Test
	fun importPanelFitsTheWindow() {
		val state = WindowState(settings).apply {
			open(Section.ON_DEVICE)
			panel = Panel.Import
		}
		draw("import", state)
		draw("import-light", state, isDark = false)
		draw("import-small", state, width = 900, height = 600)
	}
}
