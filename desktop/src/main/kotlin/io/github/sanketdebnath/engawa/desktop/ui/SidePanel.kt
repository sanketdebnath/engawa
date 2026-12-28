package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.Panel
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.close
import io.github.sanketdebnath.engawa.search.domain.SearchKind
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.MangaListFilter

/** Space between the edge of a panel and what is in it. */
val PanelPadding = 24.dp

@Composable
fun BoxScope.OpenPanel(library: Library, state: WindowState) {
	val panel = state.panel ?: return
	key(panel) {
		when (panel) {
			is Panel.KeepIn -> KeepInPanel(panel, library, state)
			is Panel.Category -> CategoryPanel(panel, library, state)
			is Panel.Share -> SharePanel(panel.manga, library, state)
			Panel.Import -> ImportPanel(library.importer, state)
			is Panel.Author -> MorePanel(
				title = panel.name,
				kind = SearchKind.AUTHOR,
				source = panel.source,
				filter = MangaListFilter(author = panel.name),
				library = library,
				state = state,
			)

			is Panel.Genre -> MorePanel(
				title = panel.tag.title,
				kind = SearchKind.TAG,
				source = panel.tag.source,
				filter = MangaListFilter(tags = setOf(panel.tag)),
				library = library,
				state = state,
			)

			is Panel.Filter -> FilterPanel(panel.filter, library, state)
			is Panel.CatalogueFilter -> CatalogueFilterPanel(panel.catalogue, state)
			is Panel.MangaStats -> MangaStatsPanel(panel.manga, library, state)
		}
	}
}

/** Lies over the screen and dims the rest of it. The content brings its own side padding, as it may scroll. */
@Composable
fun BoxScope.SidePanel(title: String, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
	CloseOnEscape(onClose)
	Box(
		Modifier
			.fillMaxSize()
			.background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f))
			.clickable(interactionSource = null, indication = null, onClick = onClose),
	)
	Surface(
		Modifier
			.align(Alignment.TopEnd)
			.padding(top = TitleBarHeight + 8.dp, end = PaneMargin, bottom = PaneMargin)
			.width(PaneWidth)
			.fillMaxHeight(),
		shape = RoundedCornerShape(32.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	) {
		Column(Modifier.padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
			Row(
				Modifier.padding(start = PanelPadding, end = 12.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				Text(
					title,
					Modifier.weight(1f).semantics { heading() },
					style = MaterialTheme.typography.headlineSmall,
					maxLines = 2,
					overflow = TextOverflow.Ellipsis,
				)
				RoundButton(Icons.Close, stringResource(Res.string.close), onClose)
			}
			content()
		}
	}
}
