package io.github.sanketdebnath.engawa.alternatives.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.library.ui.hasRoomForPane
import io.github.sanketdebnath.engawa.settings.sources.catalog.SourceScreen
import org.koitharu.kotatsu.parsers.model.Manga

private val CardWidth = 360.dp

@Composable
fun AlternativesScreen(manga: Manga, state: AlternativesState, onBack: () -> Unit, listener: AlternativesListener) {
	SourceScreen(title = stringResource(R.string.move_title), onBack = onBack) {
		val bottomInset = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding()
		val window = LocalConfiguration.current
		AlternativesList(
			manga = manga,
			state = state,
			columns = if (hasRoomForPane(window.screenWidthDp, window.screenHeightDp)) {
				GridCells.Adaptive(CardWidth)
			} else {
				GridCells.Fixed(1)
			},
			padding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomInset + 24.dp),
			listener = listener,
		)
	}
}
