package org.koitharu.kotatsu.settings

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.plus
import org.koitharu.kotatsu.core.db.MangaDatabase
import org.koitharu.kotatsu.core.db.entity.toMangaList
import org.koitharu.kotatsu.core.ui.BaseViewModel
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.scrobbling.common.domain.model.ScrobblerService
import javax.inject.Inject

private const val COVERS = 3

class TrackedSummary(
	val count: Int,
	val covers: List<Manga>,
)

@HiltViewModel
class ServicesSettingsViewModel @Inject constructor(
	db: MangaDatabase,
) : BaseViewModel() {

	/** From the database alone, because asking the trackers would need the network for every manga. */
	val tracked: StateFlow<Map<ScrobblerService, TrackedSummary>> = combine(
		ScrobblerService.entries.map { service ->
			val dao = db.getScrobblingDao()
			combine(dao.observeMangaCount(service.id), dao.observeTracked(service.id, COVERS)) { count, manga ->
				service to TrackedSummary(count, manga.toMangaList())
			}
		},
	) { it.toMap() }
		.withErrorHandling()
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.Eagerly, emptyMap())
}
