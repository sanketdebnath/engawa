package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.close
import io.github.sanketdebnath.engawa.favourites.ui.categories.select.KeepInGrid
import io.github.sanketdebnath.engawa.ui.resources.done
import io.github.sanketdebnath.engawa.ui.resources.sheet_keep_title
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.Manga
import io.github.sanketdebnath.engawa.ui.resources.Res as SharedRes

/** The categories that [manga] are in. Lies over the screen and dims the rest of it. */
@Composable
fun BoxScope.KeepInPane(manga: List<Manga>, library: Library, onClose: () -> Unit) {
	val model = screenViewModel(manga) { library.favoriteDialogViewModel(manga) }
	val categories by model.categories.collectAsState()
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
		Column(
			Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
			verticalArrangement = Arrangement.spacedBy(12.dp),
		) {
			Row(verticalAlignment = Alignment.CenterVertically) {
				Text(
					stringResource(SharedRes.string.sheet_keep_title),
					Modifier.weight(1f).semantics { heading() },
					style = MaterialTheme.typography.headlineSmall,
				)
				RoundButton(Icons.Close, stringResource(Res.string.close), onClose)
			}
			Box(Modifier.weight(1f)) {
				categories?.let { items ->
					KeepInGrid(
						manga = manga,
						titles = manga.joinToString { it.title },
						categories = items,
						// Taking part of the selection out would be a surprise, so a partial choice completes first
						onCategoryClick = { model.setChecked(it.category.id, it.state != ToggleableState.On) },
						onCreateClick = null,
					)
				}
			}
			PrimaryButton(stringResource(SharedRes.string.done), onClose, Modifier.fillMaxWidth())
		}
	}
}
