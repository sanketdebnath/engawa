package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.Page
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.resources.back
import io.github.sanketdebnath.engawa.desktop.resources.try_again
import io.github.sanketdebnath.engawa.library.ui.LibraryContent
import io.github.sanketdebnath.engawa.library.ui.toLibraryState
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.deck_load_failed
import io.github.sanketdebnath.engawa.ui.resources.details_more_like_this
import io.github.sanketdebnath.engawa.ui.resources.loading_
import org.jetbrains.compose.resources.stringResource
import io.github.sanketdebnath.engawa.desktop.resources.Res as DesktopRes

/** All that the source knows to be like one manga. */
@Composable
fun RelatedScreen(page: Page.Related, library: Library, state: WindowState) {
	val list = page.models.viewModel("related") { library.relatedViewModel(page.manga) }
	val content by list.content.collectAsState()
	val loaded = remember(content) { content.toLibraryState() }
	DeckScreen(
		items = (loaded.content as? LibraryContent.Covers)?.manga.orEmpty(),
		chosen = page.chosen,
		cards = page.models.viewModel("cards") { library.cardViewModel() },
		library = library,
		state = state,
		onChoose = { page.chosen = it.id },
		onNearEnd = {},
		caption = { sharedWith(it.manga, page.manga) },
		emptyContent = {
			when (val shown = loaded.content) {
				is LibraryContent.Failed -> Notice(
					stringResource(Res.string.deck_load_failed),
					failureText(shown.state.exception),
				) { TonalButton(stringResource(DesktopRes.string.try_again), icon = null, list::onRetry) }

				is LibraryContent.Empty -> EmptyDeck(shown.state) {}
				else -> Notice(stringResource(Res.string.loading_), text = null)
			}
		},
	) { tools ->
		DeckHeader(state, searchHint = null, tools) {
			RoundButton(
				Icons.ArrowBack, stringResource(DesktopRes.string.back), { state.goBack() }, Modifier.offset(x = (-12).dp),
			)
			ScreenTitle(stringResource(Res.string.details_more_like_this))
		}
	}
}
