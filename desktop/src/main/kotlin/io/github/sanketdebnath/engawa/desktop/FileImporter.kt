package io.github.sanketdebnath.engawa.desktop

import io.github.sanketdebnath.engawa.core.exceptions.UnsupportedFileException
import io.github.sanketdebnath.engawa.local.data.input.LocalMangaParser
import io.github.sanketdebnath.engawa.local.data.isZipArchive
import io.github.sanketdebnath.engawa.local.domain.model.LocalManga
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.runInterruptible
import okio.IOException
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Copies the reader's own files and folders to where the downloads are, as Android does.
 *
 * @param scope outlives the panel that starts it
 */
class FileImporter(
	private val scope: CoroutineScope,
	private val folder: File,
	private val changes: MutableSharedFlow<LocalManga?>,
) {

	/** @return why some of the [files] could not be brought in */
	fun start(files: List<File>): Deferred<List<Throwable>> = scope.async {
		files.mapNotNull { file -> runCatchingCancellable { import(file.absoluteFile) }.exceptionOrNull() }
	}

	private suspend fun import(file: File) {
		val target = File(folder, file.name)
		if (file != target) {
			runInterruptible(Dispatchers.IO) {
				when {
					// It would be copied into itself without end
					folder.startsWith(file) -> throw IOException("$file holds the manga of Engawa")
					file.isDirectory -> copyFolder(file, target)
					file.isZipArchive -> copyArchive(file, target)
					else -> throw UnsupportedFileException("Unsupported file $file")
				}
			}
		}
		changes.emit(LocalMangaParser(target).getManga(withDetails = false))
	}

	private fun copyFolder(source: File, target: File) {
		val isNew = !target.exists()
		try {
			source.copyRecursively(target, overwrite = true)
		} catch (e: IOException) {
			if (isNew) target.deleteRecursively()
			throw e
		}
	}

	private fun copyArchive(source: File, target: File) {
		folder.mkdirs()
		// Half a file under the real name would be taken for a manga
		val unfinished = File(folder, "${source.name}.tmp")
		try {
			source.copyTo(unfinished, overwrite = true)
			Files.move(unfinished.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
		} finally {
			unfinished.delete()
		}
	}
}
