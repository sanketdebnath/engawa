package io.github.sanketdebnath.engawa.explore.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.parser.external.ExternalMangaSource
import io.github.sanketdebnath.engawa.core.ui.compose.GlassSurface
import io.github.sanketdebnath.engawa.explore.data.SourceCard
import io.github.sanketdebnath.engawa.library.ui.HeaderButton

/** The bottom inset includes the main bar, and the selection bar takes that bar's place. */
val SourceSelectionBarHeight = 64.dp

/** What can be done with selected sources, in the order of the buttons. */
enum class SourceAction(@StringRes val title: Int, @DrawableRes val icon: Int) {
	DISABLE(R.string.disable, R.drawable.ic_eye_off),
	DELETE(R.string.delete, R.drawable.ic_delete),
	PIN(R.string.pin, R.drawable.ic_pin),
	UNPIN(R.string.unpin, R.drawable.ic_unpin),
	SHORTCUT(R.string.create_shortcut, R.drawable.ic_shortcut),
	SETTINGS(R.string.settings, R.drawable.ic_settings),
}

/** @param canRemove see [SourceCard.canRemove] */
data class SelectedSource(
	val isPinned: Boolean,
	val isExternal: Boolean,
	val canRemove: Boolean,
)

fun SourceCard.toSelected() = SelectedSource(
	isPinned = source.isPinned,
	isExternal = source.mangaSource is ExternalMangaSource,
	canRemove = canRemove,
)

/** An action is offered only when it applies to every selected source. */
fun sourceActions(selected: List<SelectedSource>): List<SourceAction> = if (selected.isEmpty()) {
	emptyList()
} else {
	SourceAction.entries.filter { action ->
		when (action) {
			// An external source belongs to another app, so it can only be uninstalled
			SourceAction.DISABLE -> selected.all { !it.isExternal && it.canRemove }
			SourceAction.DELETE -> selected.all { it.isExternal }
			SourceAction.PIN -> selected.none { it.isPinned }
			SourceAction.UNPIN -> selected.all { it.isPinned }
			SourceAction.SHORTCUT,
			SourceAction.SETTINGS -> selected.size == 1
		}
	}
}

@Composable
fun SourceSelectionBar(actions: List<SourceAction>, bottomPadding: Dp, onAction: (SourceAction) -> Unit) {
	Box(
		modifier = Modifier
			.fillMaxSize()
			.padding(horizontal = 24.dp)
			.padding(bottom = bottomPadding),
		contentAlignment = Alignment.BottomCenter,
	) {
		if (actions.isNotEmpty()) {
			GlassSurface(shape = CircleShape) {
				Row(
					modifier = Modifier
						.height(SourceSelectionBarHeight)
						.padding(horizontal = 16.dp),
					horizontalArrangement = Arrangement.spacedBy(16.dp),
					verticalAlignment = Alignment.CenterVertically,
				) {
					for (action in actions) {
						HeaderButton(action.icon, stringResource(action.title)) { onAction(action) }
					}
				}
			}
		}
	}
}
