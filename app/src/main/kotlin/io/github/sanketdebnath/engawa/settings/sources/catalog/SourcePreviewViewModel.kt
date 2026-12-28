package io.github.sanketdebnath.engawa.settings.sources.catalog

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.plus
import io.github.sanketdebnath.engawa.core.model.MangaSource
import io.github.sanketdebnath.engawa.core.parser.MangaRepository
import io.github.sanketdebnath.engawa.core.parser.ParserMangaRepository
import org.koitharu.kotatsu.parsers.model.MangaSource
import javax.inject.Inject

/** The site that is looked into. Kept in the saved state, so it stays open over a rotation. */
@HiltViewModel
class SourcePreviewViewModel @Inject constructor(
	private val savedStateHandle: SavedStateHandle,
	private val repositoryFactory: MangaRepository.Factory,
) : ViewModel() {

	val siteId: StateFlow<SiteId?> = combine(
		savedStateHandle.getStateFlow<String?>(KEY_NAME, null),
		savedStateHandle.getStateFlow<String?>(KEY_TITLE, null),
	) { name, title ->
		if (name != null && title != null) SiteId(name, title) else null
	}.stateIn(viewModelScope + Dispatchers.Main.immediate, SharingStarted.Eagerly, null)

	/** The name of the chosen language version. */
	val versionName: StateFlow<String?> = savedStateHandle.getStateFlow(KEY_VERSION, null)

	@OptIn(ExperimentalCoroutinesApi::class)
	val preview: StateFlow<SourcePreview> = versionName
		.flatMapLatest { name -> load(name) }
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.WhileSubscribed(5000), SourcePreview(null))

	fun open(site: CatalogSite, version: CatalogSource) {
		savedStateHandle[KEY_NAME] = site.id.name
		savedStateHandle[KEY_VERSION] = version.source.name
		savedStateHandle[KEY_TITLE] = site.id.title
	}

	fun choose(version: CatalogSource) {
		savedStateHandle[KEY_VERSION] = version.source.name
	}

	fun close() {
		savedStateHandle[KEY_NAME] = null
		savedStateHandle[KEY_VERSION] = null
	}

	fun websiteOf(source: MangaSource): String? =
		(repositoryFactory.create(source) as? ParserMangaRepository)?.let { "https://${it.domain}" }

	private fun load(name: String?): Flow<SourcePreview> = flow {
		emit(SourcePreview(null))
		if (name != null) {
			emit(repositoryFactory.create(MangaSource(name)).loadPreview())
		}
	}

	private companion object {

		const val KEY_NAME = "preview_name"
		const val KEY_TITLE = "preview_title"
		const val KEY_VERSION = "preview_version"
	}
}
