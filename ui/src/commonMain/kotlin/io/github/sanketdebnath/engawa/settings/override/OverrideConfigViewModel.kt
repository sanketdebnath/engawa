package io.github.sanketdebnath.engawa.settings.override

import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.core.ui.model.MangaOverride
import io.github.sanketdebnath.engawa.core.util.ext.MutableEventFlow
import io.github.sanketdebnath.engawa.core.util.ext.call
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import org.koitharu.kotatsu.parsers.model.ContentRating
import org.koitharu.kotatsu.parsers.model.Manga

/** @param storeCover keeps a picture that was chosen as the cover, and returns where it is from then on */
open class OverrideConfigViewModel(
	private val manga: Manga,
	private val dataRepository: MangaDataRepository,
	private val storeCover: suspend (String) -> String,
) : BaseViewModel() {

	val data = MutableStateFlow<Pair<Manga, MangaOverride>?>(null)
	val onSaved = MutableEventFlow<Unit>()

	init {
		launchLoadingJob(Dispatchers.Default) {
			data.value = manga to (dataRepository.getOverride(manga.id) ?: emptyOverride())
		}
	}

	fun save(title: String?) {
		launchLoadingJob(Dispatchers.Default) {
			val override = checkNotNull(data.value).second.let {
				it.copy(
					title = title,
					coverUrl = it.coverUrl?.let { url -> storeCover(url) },
				)
			}
			dataRepository.setOverride(manga, override)
			onSaved.call(Unit)
		}
	}

	fun updateCover(coverUri: String?) {
		val snapshot = data.value ?: return
		data.value = snapshot.first to snapshot.second.copy(
			coverUrl = coverUri,
		)
	}

	/** @param contentRating null follows the source */
	fun updateContentRating(contentRating: ContentRating?) {
		val snapshot = data.value ?: return
		data.value = snapshot.first to snapshot.second.copy(
			contentRating = contentRating,
		)
	}

	private fun emptyOverride() = MangaOverride(null, null, null)
}
