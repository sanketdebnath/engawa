package io.github.sanketdebnath.engawa.details.ui.dialog

import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.local.data.LocalMangaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runInterruptible
import org.koitharu.kotatsu.parsers.model.Manga
import java.io.File

private val ArchiveExtensions = setOf("cbz", "zip")

/** The archives of a manga that is saved on the device. */
data class SharedFiles(
	val files: List<File>,
	val size: Long,
)

open class ShareViewModel(manga: Manga, localMangaRepository: LocalMangaRepository) : BaseViewModel() {

	/** Null when there is nothing on the device to send. */
	val files = MutableStateFlow<SharedFiles?>(null)

	init {
		launchJob(Dispatchers.Default) {
			val saved = localMangaRepository.findSavedManga(manga, withDetails = false) ?: return@launchJob
			files.value = runInterruptible(Dispatchers.IO) {
				// A manga is one archive, or a folder with one for each chapter
				val archives = saved.file.walk()
					.filter { it.isFile && it.extension.lowercase() in ArchiveExtensions }
					.toList()
				archives.takeIf { it.isNotEmpty() }?.let { list -> SharedFiles(list, list.sumOf { it.length() }) }
			}
		}
	}
}
