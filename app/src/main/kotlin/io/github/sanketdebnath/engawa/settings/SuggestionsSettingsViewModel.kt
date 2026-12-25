package io.github.sanketdebnath.engawa.settings

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.plus
import io.github.sanketdebnath.engawa.core.model.distinctById
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.observeAsFlow
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.core.util.ext.takeMostFrequent
import io.github.sanketdebnath.engawa.favourites.domain.FavouritesRepository
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import org.koitharu.kotatsu.parsers.model.Manga
import javax.inject.Inject

// The same seed as SuggestionsWorker takes, so that the page describes what really happens
private const val SEED_LIMIT = 20
private const val SEED_TAGS = 10
private const val NAMED_GENRES = 2
private const val COVERS = 3

class SuggestionSources(
	val covers: List<Manga>,
	/** The most frequent first, without the excluded ones. */
	val genres: List<String>,
)

@HiltViewModel
class SuggestionsSettingsViewModel @Inject constructor(
	settings: AppSettings,
	historyRepository: HistoryRepository,
	favouritesRepository: FavouritesRepository,
) : BaseViewModel() {

	/** Null while loading, and when there is nothing to suggest from. */
	val sources: StateFlow<SuggestionSources?> = combine(
		flow {
			emit((historyRepository.getList(0, SEED_LIMIT) + favouritesRepository.getLastManga(SEED_LIMIT)).distinctById())
		},
		settings.observeAsFlow(AppSettings.KEY_SUGGESTIONS_EXCLUDE_TAGS) { suggestionsTagsBlacklist },
	) { seed, excluded ->
		if (seed.isEmpty()) {
			null
		} else {
			val genres = seed.flatMap { manga -> manga.tags.map { it.title } }
				.takeMostFrequent(SEED_TAGS)
				.filterNot { genre -> excluded.any { it.equals(genre, ignoreCase = true) } }
				// The same genre comes from several sources, in other letters or with spaces around it
				.distinctBy { it.trim().lowercase() }
			SuggestionSources(seed.take(COVERS), genres.take(NAMED_GENRES))
		}
	}.withErrorHandling()
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.Eagerly, null)
}
