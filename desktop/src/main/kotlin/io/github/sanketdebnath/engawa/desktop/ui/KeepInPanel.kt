package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.Page
import io.github.sanketdebnath.engawa.desktop.Panel
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.favourites.ui.categories.select.KeepInGrid
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.done
import io.github.sanketdebnath.engawa.ui.resources.manage
import io.github.sanketdebnath.engawa.ui.resources.sheet_keep_title
import org.jetbrains.compose.resources.stringResource

/** The categories that the manga of [panel] are in. */
@Composable
fun BoxScope.KeepInPanel(panel: Panel.KeepIn, library: Library, state: WindowState) {
	val manga = panel.manga
	val model = screenViewModel(manga) { library.favoriteDialogViewModel(manga) }
	val categories by model.categories.collectAsState()
	val close = { state.panel = null }
	SidePanel(stringResource(Res.string.sheet_keep_title), close) {
		Box(Modifier.weight(1f).padding(horizontal = PanelPadding)) {
			categories?.let { items ->
				KeepInGrid(
					manga = manga,
					titles = manga.joinToString { it.title },
					categories = items,
					// Taking part of the selection out would be a surprise, so a partial choice completes first
					onCategoryClick = { model.setChecked(it.category.id, it.state != ToggleableState.On) },
					onCreateClick = { state.panel = Panel.Category(id = null, from = panel) },
				)
			}
		}
		Row(Modifier.padding(horizontal = PanelPadding), Arrangement.spacedBy(6.dp)) {
			TonalButton(
				stringResource(Res.string.manage),
				icon = null,
				onClick = { state.openPage(Page.Categories()) },
				modifier = Modifier.height(64.dp),
			)
			PrimaryButton(stringResource(Res.string.done), close, Modifier.weight(1f))
		}
	}
}
