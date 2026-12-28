package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.alternatives.ui.AlternativesList
import io.github.sanketdebnath.engawa.alternatives.ui.AlternativesListener
import io.github.sanketdebnath.engawa.alternatives.ui.AlternativesViewModel
import io.github.sanketdebnath.engawa.core.ui.compose.OnEvent
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.Page
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.move_title
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaListFilter

/** The other sources that have a manga, to go on reading it there. */
@Composable
fun MoveScreen(page: Page.Move, library: Library, state: WindowState) {
	val model = page.models.viewModel("move") { library.discovery.alternativesViewModel(page.manga) }
	val shown by model.state.collectAsState()
	OnEvent(model.onMigrated) { target ->
		state.closePage()
		// The place in the old one is gone, so the way back must not lead there
		if ((state.page as? Page.Details)?.manga?.id == page.manga.id) state.closePage()
		state.openPage(Page.Details(target))
	}
	Box(Modifier.fillMaxSize()) {
		Column(Modifier.fillMaxSize().padding(start = RailWidth + 28.dp, top = TitleBarHeight + 16.dp, end = 36.dp)) {
			PageHeader(stringResource(Res.string.move_title), state)
			AlternativesList(
				manga = page.manga,
				state = shown,
				columns = GridCells.Adaptive(340.dp),
				padding = PaddingValues(top = 20.dp, bottom = 28.dp),
				listener = remember(model, state) { MoveActions(model, state) },
			)
		}
		Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp)) { Messages(null, model.onError) }
	}
}

private class MoveActions(private val model: AlternativesViewModel, private val state: WindowState) : AlternativesListener {

	override fun onOpenDetails(manga: Manga) = state.openPage(Page.Details(manga))

	override fun onSearchInSource(manga: Manga) =
		state.openPage(Page.Source(manga.source, MangaListFilter(query = model.manga.title)))

	override fun onMove(target: Manga) = model.migrate(target)

	override fun onSearchMore() = model.continueSearch()

	override fun onRetry() = model.retry()
}
