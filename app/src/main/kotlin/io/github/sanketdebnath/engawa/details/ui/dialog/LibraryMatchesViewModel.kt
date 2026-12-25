package io.github.sanketdebnath.engawa.details.ui.dialog

import androidx.lifecycle.SavedStateHandle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.core.util.ext.require
import io.github.sanketdebnath.engawa.favourites.domain.FavouritesRepository
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import org.koitharu.kotatsu.parsers.model.Manga
import io.github.sanketdebnath.engawa.search.domain.SearchKind
import javax.inject.Inject

private const val LIMIT = 200

/** Finds manga in the library with the same genre or author. */
@HiltViewModel
class LibraryMatchesViewModel @Inject constructor(
	savedStateHandle: SavedStateHandle,
	private val favouritesRepository: FavouritesRepository,
	private val historyRepository: HistoryRepository,
) : BaseViewModel() {

	private val query = savedStateHandle.require<String>(AppRouter.KEY_QUERY)
	private val kind = savedStateHandle.require<SearchKind>(AppRouter.KEY_KIND)

	val matches = MutableStateFlow<List<Manga>>(emptyList())

	init {
		launchJob(Dispatchers.Default) {
			val found = favouritesRepository.search(query, kind, LIMIT) + historyRepository.search(query, kind, LIMIT)
			matches.value = found.distinctBy { it.id }.filter { it.hasExactly(query, kind) }
		}
	}
}

/** The database also finds names that only contain [name], such as "School life" for "Life". */
fun Manga.hasExactly(name: String, kind: SearchKind): Boolean = when (kind) {
	SearchKind.TAG -> tags.any { it.title.equals(name, ignoreCase = true) }
	SearchKind.AUTHOR -> authors.any { it.equals(name, ignoreCase = true) }
	SearchKind.SIMPLE, SearchKind.TITLE -> title.equals(name, ignoreCase = true)
}
