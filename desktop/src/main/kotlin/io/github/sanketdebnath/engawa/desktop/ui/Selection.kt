package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.DialogButton
import io.github.sanketdebnath.engawa.core.ui.compose.EngawaDialog
import io.github.sanketdebnath.engawa.core.ui.compose.cancelText
import io.github.sanketdebnath.engawa.desktop.Panel
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.close
import io.github.sanketdebnath.engawa.desktop.resources.copy_links
import io.github.sanketdebnath.engawa.desktop.resources.keep_in_favourites
import io.github.sanketdebnath.engawa.desktop.resources.select_all
import io.github.sanketdebnath.engawa.desktop.resources.show_actions
import io.github.sanketdebnath.engawa.desktop.resources.stop_selecting
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import io.github.sanketdebnath.engawa.ui.resources.deck_selected_count
import io.github.sanketdebnath.engawa.ui.resources.mark_as_completed
import io.github.sanketdebnath.engawa.ui.resources.mark_as_completed_prompt
import io.github.sanketdebnath.engawa.ui.resources.mark_as_read
import io.github.sanketdebnath.engawa.ui.resources.sheet_keep_count
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import io.github.sanketdebnath.engawa.ui.resources.Res as SharedRes

private val CoverWidth = 132.dp

/** How far each cover reaches out from under the one before it. */
private val CoverStep = 88.dp
private const val MAX_COVERS = 4

/** Takes the place of the header while covers are selected. */
@Composable
fun SelectionBar(count: Int, all: List<MangaListModel>, state: WindowState, hasPane: Boolean) {
	val colors = MaterialTheme.colorScheme
	Surface(
		Modifier
			.fillMaxWidth()
			.padding(start = 20.dp, top = TitleBarHeight + 12.dp, end = 20.dp)
			.border(1.dp, colors.outlineVariant, CircleShape),
		shape = CircleShape,
		color = colors.surfaceContainerLow,
	) {
		// As high as the header, so that the covers stay where they are
		Row(
			Modifier.height(52.dp).padding(horizontal = 6.dp),
			horizontalArrangement = Arrangement.spacedBy(6.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			RoundButton(Icons.Close, stringResource(Res.string.stop_selecting), state::stopSelecting)
			Text(
				stringResource(SharedRes.string.deck_selected_count, count),
				Modifier.weight(1f),
				style = MaterialTheme.typography.titleLarge,
			)
			RoundButton(
				Icons.SelectAll,
				stringResource(Res.string.select_all),
				onClick = { all.forEach { state.select(it.id) } },
			)
			if (!hasPane) {
				RoundButton(Icons.List, stringResource(Res.string.show_actions), onClick = { state.isPaneOpen = true })
			}
		}
	}
}

/** @param onClose given where the pane lies over the grid */
@Composable
fun SelectionPane(
	selected: List<MangaListModel>,
	actions: MangaActions,
	state: WindowState,
	onClose: (() -> Unit)?,
	modifier: Modifier = Modifier,
) {
	var isConfirming by remember { mutableStateOf(false) }
	val manga = selected.map { it.manga }
	Surface(modifier, shape = RoundedCornerShape(32.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
		Column(
			Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 28.dp),
			verticalArrangement = Arrangement.spacedBy(18.dp),
		) {
			Row {
				Box(Modifier.weight(1f)) { OverlappingCovers(selected.take(MAX_COVERS)) }
				onClose?.let { RoundButton(Icons.Close, stringResource(Res.string.close), it) }
			}
			Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
				Text(
					pluralStringResource(SharedRes.plurals.sheet_keep_count, selected.size, selected.size),
					Modifier.semantics { heading() },
					style = MaterialTheme.typography.headlineMedium,
				)
				Text(
					selected.joinToString { it.title },
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					style = MaterialTheme.typography.bodyLarge,
					maxLines = 3,
					overflow = TextOverflow.Ellipsis,
				)
			}
			val rows = buildList {
				add(
					PaneAction(stringResource(Res.string.keep_in_favourites), Icons.HeartOutline) {
						state.panel = Panel.KeepIn(manga)
						state.stopSelecting()
					},
				)
				if (actions.markAsRead != null) {
					add(PaneAction(stringResource(SharedRes.string.mark_as_read), Icons.MarkRead) { isConfirming = true })
				}
				add(
					PaneAction(stringResource(Res.string.copy_links), Icons.Share) {
						copyText(manga.joinToString("\n") { "${it.title} - ${it.publicUrl}" })
						state.stopSelecting()
					},
				)
				actions.removal?.let { removal ->
					add(
						PaneAction(
							stringResource(removal.title),
							Icons.Delete,
							removal.support?.let { stringResource(it) },
						) {
							removal.remove(manga.mapTo(HashSet()) { it.id })
							state.stopSelecting()
						},
					)
				}
			}
			Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
				rows.forEachIndexed { index, row ->
					ActionRow(
						title = row.title,
						corners = Corners.column(index, rows.size, 26.dp),
						onClick = row.onClick,
						support = row.support,
						leading = { Icon(row.icon, contentDescription = null) },
					)
				}
			}
		}
	}
	if (isConfirming) {
		MarkAsReadDialog(onDismiss = { isConfirming = false }) {
			isConfirming = false
			actions.markAsRead?.invoke(manga.toSet())
			state.stopSelecting()
		}
	}
}

private class PaneAction(
	val title: String,
	val icon: ImageVector,
	val support: String? = null,
	val onClick: () -> Unit,
)

@Composable
private fun OverlappingCovers(manga: List<MangaListModel>) {
	val ground = MaterialTheme.colorScheme.surfaceContainerLow
	for ((index, item) in manga.withIndex()) {
		val shape = RoundedCornerShape(22.dp)
		Cover(
			item.toMangaWithOverride(),
			Modifier
				.offset(x = CoverStep * index)
				.border(4.dp, ground, shape)
				.padding(4.dp)
				.size(CoverWidth, CoverWidth / COVER_RATIO)
				.clip(RoundedCornerShape(18.dp)),
			hasTitle = false,
		)
	}
}

@Composable
private fun MarkAsReadDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
	CloseOnEscape(onDismiss)
	EngawaDialog(
		title = stringResource(SharedRes.string.mark_as_completed),
		onDismiss = onDismiss,
		buttons = {
			DialogButton(cancelText(), onDismiss)
			DialogButton(stringResource(SharedRes.string.mark_as_read), onConfirm, isPrimary = true)
		},
	) {
		Text(
			stringResource(SharedRes.string.mark_as_completed_prompt),
			style = MaterialTheme.typography.bodyLarge,
		)
	}
}
