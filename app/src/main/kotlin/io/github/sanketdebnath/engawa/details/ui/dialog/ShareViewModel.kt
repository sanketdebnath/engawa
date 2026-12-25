package io.github.sanketdebnath.engawa.details.ui.dialog

import androidx.lifecycle.SavedStateHandle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runInterruptible
import io.github.sanketdebnath.engawa.core.model.parcelable.ParcelableManga
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.core.util.ext.require
import io.github.sanketdebnath.engawa.local.data.LocalMangaRepository
import java.io.File
import javax.inject.Inject

private val ArchiveExtensions = setOf("cbz", "zip")

/** The archives of a manga that is saved on the device. */
data class SharedFiles(
	val files: List<File>,
	val size: Long,
)

@HiltViewModel
class ShareViewModel @Inject constructor(
	savedStateHandle: SavedStateHandle,
	private val localMangaRepository: LocalMangaRepository,
) : BaseViewModel() {

	private val manga = savedStateHandle.require<ParcelableManga>(AppRouter.KEY_MANGA).manga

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
