package io.github.sanketdebnath.engawa.local.data.input

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toOkioPath
import okio.Path.Companion.toPath
import okio.openZip
import org.jetbrains.annotations.Blocking
import io.github.sanketdebnath.engawa.core.model.LocalMangaSource
import io.github.sanketdebnath.engawa.core.util.AlphanumComparator
import io.github.sanketdebnath.engawa.core.util.MimeTypes
import io.github.sanketdebnath.engawa.core.util.ext.isDirectory
import io.github.sanketdebnath.engawa.core.util.ext.isImage
import io.github.sanketdebnath.engawa.core.util.ext.isRegularFile
import io.github.sanketdebnath.engawa.core.util.ext.printStackTraceDebug
import io.github.sanketdebnath.engawa.core.util.ext.toFileNameSafe
import io.github.sanketdebnath.engawa.local.data.LocalAddress
import io.github.sanketdebnath.engawa.local.data.MangaIndex
import io.github.sanketdebnath.engawa.local.data.hasZipExtension
import io.github.sanketdebnath.engawa.local.data.isZipArchive
import io.github.sanketdebnath.engawa.local.data.output.LocalMangaOutput.Companion.ENTRY_NAME_INDEX
import io.github.sanketdebnath.engawa.local.data.withForwardSlashes
import io.github.sanketdebnath.engawa.local.domain.model.LocalManga
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaChapter
import org.koitharu.kotatsu.parsers.model.MangaPage
import org.koitharu.kotatsu.parsers.util.longHashCode
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import org.koitharu.kotatsu.parsers.util.toTitleCase
import java.io.File

/** Okio's own separator is a backslash on Windows, but archives have forward slashes everywhere. */
private const val ZIP_ROOT = "/"

/**
 * Manga root {dir or zip file}
 * |--- index.json (optional)
 * |--- Page 1.png
 * |--- Page 2.png
 * |---Chapter 1/(dir or zip, optional)
 * |------Page 1.1.png
 * :
 * L--- Page x.png
 */
class LocalMangaParser private constructor(private val address: LocalAddress) {

	constructor(file: File) : this(LocalAddress(file))

	constructor(url: String) : this(LocalAddress.parse(url))

	private val rootFile: File = address.file

	suspend fun getManga(withDetails: Boolean): LocalManga = runInterruptible(Dispatchers.IO) {
		address.resolveFsAndPath().use { (fileSystem, rootPath) ->
			val index = MangaIndex.read(fileSystem, rootPath / ENTRY_NAME_INDEX)
			val mangaInfo = index?.getMangaInfo()
			val rootUrl = LocalAddress(rootFile).toString()
			if (mangaInfo != null) {
				val coverEntry: Path? = index.getCoverEntry()?.let { rootPath / it }?.takeIf {
					fileSystem.exists(it)
				}
				mangaInfo.copy(
					source = LocalMangaSource,
					url = rootUrl,
					coverUrl = (coverEntry?.let { address.child(it, resolve = true) }
						?: fileSystem.findFirstImage(rootPath))?.toString(),
					largeCoverUrl = null,
					chapters = if (withDetails) {
						mangaInfo.chapters?.mapNotNull { c ->
							val path = index.getChapterFileName(c.id)?.toPath()
							if (path != null && !fileSystem.exists(rootPath / path)) {
								null
							} else {
								c.copy(
									url = (path?.let { address.child(it, resolve = false) } ?: address).toString(),
									source = LocalMangaSource,
								)
							}
						}
					} else {
						null
					},
				)
			} else {
				val title = rootFile.name.fileNameToTitle()
				Manga(
					id = rootFile.absolutePath.longHashCode(),
					title = title,
					url = rootUrl,
					publicUrl = rootUrl,
					source = LocalMangaSource,
					coverUrl = fileSystem.findFirstImage(rootPath)?.toString(),
					chapters = if (withDetails) {
						fileSystem.findChapters(rootPath)
					} else {
						null
					},
					altTitles = emptySet(),
					rating = -1f,
					contentRating = null,
					tags = emptySet(),
					state = null,
					authors = emptySet(),
					largeCoverUrl = null,
					description = null,
				)
			}.let { LocalManga(it, rootFile) }
		}
	}

	suspend fun getMangaInfo(): Manga? = runInterruptible(Dispatchers.IO) {
		address.resolveFsAndPath().use { (fileSystem, rootPath) ->
			val index = MangaIndex.read(fileSystem, rootPath / ENTRY_NAME_INDEX)
			index?.getMangaInfo()
		}
	}

	suspend fun getPages(chapter: MangaChapter): List<MangaPage> = runInterruptible(Dispatchers.IO) {
		val chapterAddress = LocalAddress.parse(chapter.url).resolve()
		chapterAddress.resolveFsAndPath().use { (fileSystem, rootPath) ->
			val index = MangaIndex.read(fileSystem, rootPath / ENTRY_NAME_INDEX)
			val entries = fileSystem.listRecursively(rootPath)
				.filter { fileSystem.isRegularFile(it) }
			if (index != null) {
				val pattern = index.getChapterNamesPattern(chapter)
				entries.filter { x -> x.name.substringBefore('.').matches(pattern) }
			} else {
				entries.filter { x -> x.isImage() && x.parent == rootPath }
			}.toMutableList()
				.apply { sortWith(compareBy(AlphanumComparator()) { x -> x.toString() }) }
				.map { x ->
					val url = chapterAddress.child(x, resolve = true).toString()
					MangaPage(
						id = url.longHashCode(),
						url = url,
						preview = null,
						source = LocalMangaSource,
					)
				}
		}
	}

	private fun FileSystem.findChapters(rootPath: Path): List<MangaChapter> = listRecursively(rootPath)
		.mapNotNullTo(HashSet()) { path ->
			when {
				!isRegularFile(path) -> null
				path.isImage() -> path.parent
				hasZipExtension(path.name) -> path
				else -> null
			}
		}.sortedWith(compareBy(AlphanumComparator()) { x -> x.toString() })
		.mapIndexed { i, path ->
			val relativePath = path.relativeTo(rootPath).toString().withForwardSlashes()
			MangaChapter(
				id = "$i$relativePath".longHashCode(),
				title = path.userFriendlyName(),
				number = 0f,
				volume = 0,
				source = LocalMangaSource,
				uploadDate = 0L,
				url = address.child(relativePath.toPath(), resolve = false).toString(),
				scanlator = null,
				branch = null,
			)
		}

	private fun LocalAddress.child(path: Path, resolve: Boolean): LocalAddress {
		val isInZip = isZip || file.isZipArchive
		return if (isInZip || !resolve) {
			inside(path.toString().withForwardSlashes().removePrefix(ZIP_ROOT), isInZip)
		} else {
			child(path.relativeTo(file.toOkioPath()).toString())
		}
	}

	private fun FileSystem.findFirstImage(rootPath: Path): LocalAddress? = runCatchingCancellable {
		val path = findFirstImage(rootPath, recursive = false)
		path?.drop(1)?.fold(address.child(path.first(), resolve = true)) { archive, entry ->
			archive.child(entry, resolve = false)
		}
	}.onFailure { e ->
		e.printStackTraceDebug()
	}.getOrNull()

	/** @return the image, after the archives it is in */
	private fun FileSystem.findFirstImage(rootPath: Path, recursive: Boolean): List<Path>? {
		for (file in list(rootPath).sortedWith(compareBy(AlphanumComparator()) { x -> x.name })) {
			if (isRegularFile(file)) {
				if (file.isImage()) {
					return listOf(file)
				}
				if (recursive && file.isZip()) {
					openZip(file).use { zip -> zip.findFirstImage(ZIP_ROOT.toPath(), recursive = false) }
						?.let { return listOf(file) + it }
				}
			} else if (recursive && isDirectory(file)) {
				findFirstImage(file, recursive = true)?.let { return it }
			}
		}
		return if (recursive) null else findFirstImage(rootPath, recursive = true)
	}

	private fun Path.userFriendlyName(): String = name.substringBeforeLast('.')
		.replace('_', ' ')
		.toTitleCase()

	private class FsAndPath(
		val fileSystem: FileSystem,
		val path: Path,
		private val isCloseable: Boolean,
	) : AutoCloseable {

		override fun close() {
			if (isCloseable) {
				fileSystem.close()
			}
		}

		operator fun component1() = fileSystem

		operator fun component2() = path
	}

	companion object {

		@Blocking
		fun getOrNull(file: File): LocalMangaParser? = if ((file.isDirectory || file.isZipArchive) && file.canRead()) {
			LocalMangaParser(file)
		} else {
			null
		}

		suspend fun find(roots: Iterable<File>, manga: Manga): LocalMangaParser? = channelFlow {
			val fileName = manga.title.toFileNameSafe()
			for (root in roots) {
				launch {
					val parser = getOrNull(File(root, fileName)) ?: getOrNull(File(root, "$fileName.cbz"))
					val info = runCatchingCancellable { parser?.getMangaInfo() }.getOrNull()
					if (info?.id == manga.id) {
						send(parser)
					}
				}
			}
		}.flowOn(Dispatchers.Default).firstOrNull()

		private fun Path.isImage(): Boolean = MimeTypes.getMimeTypeFromExtension(name)?.isImage == true

		private fun Path.isZip(): Boolean = hasZipExtension(name)

		private fun LocalAddress.resolve(): LocalAddress = if (isFile && file.isDirectory) {
			LocalAddress(file.resolve(fragment.orEmpty()))
		} else {
			this
		}

		@Blocking
		private fun LocalAddress.resolveFsAndPath(): FsAndPath {
			val resolved = resolve()
			return when {
				resolved.isZip || resolved.isFile && resolved.file.isZipArchive -> FsAndPath(
					FileSystem.SYSTEM.openZip(resolved.file.toOkioPath()),
					(ZIP_ROOT + resolved.fragment.orEmpty().removePrefix(ZIP_ROOT)).toPath(),
					isCloseable = true,
				)

				resolved.isFile -> FsAndPath(FileSystem.SYSTEM, resolved.file.toOkioPath(), isCloseable = false)
				else -> throw IllegalArgumentException("Unsupported uri $resolved")
			}
		}

		private fun String.fileNameToTitle() = substringBeforeLast('.')
			.replace('_', ' ')
			.replaceFirstChar { it.uppercase() }
	}
}
