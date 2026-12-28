package io.github.sanketdebnath.engawa.details.ui.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.getTitle
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.SheetScaffold
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.util.ext.require
import io.github.sanketdebnath.engawa.favourites.domain.FavouritesRepository
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import io.github.sanketdebnath.engawa.search.domain.SearchKind
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaSource
import javax.inject.Inject

/** What to do with a genre or an author: look in the same source, or everywhere. */
@Composable
fun SearchChoices(
	title: String,
	kind: SearchKind,
	source: MangaSource,
	matches: List<Manga>,
	onSourceClick: () -> Unit,
	onEverywhereClick: () -> Unit,
) {
	SheetScaffold(title = title) {
		LibraryMatches(matches, kind, source)
		Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
			PrimaryButton(
				title = stringResource(R.string.sheet_more_on, source.getTitle(LocalContext.current)),
				onClick = onSourceClick,
				modifier = Modifier.fillMaxWidth(),
			)
			TonalButton(
				title = stringResource(R.string.sheet_search_all_sources),
				onClick = onEverywhereClick,
				modifier = Modifier.fillMaxWidth(),
			)
		}
	}
}

@HiltViewModel
class LibraryMatchesHiltViewModel @Inject constructor(
	savedStateHandle: SavedStateHandle,
	favouritesRepository: FavouritesRepository,
	historyRepository: HistoryRepository,
) : LibraryMatchesViewModel(
	query = savedStateHandle.require(AppRouter.KEY_QUERY),
	kind = savedStateHandle.require(AppRouter.KEY_KIND),
	favouritesRepository = favouritesRepository,
	historyRepository = historyRepository,
)
