package io.github.sanketdebnath.engawa.settings.sources.manage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.model.displayTitle
import io.github.sanketdebnath.engawa.core.model.summary
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.keepWordsWhole
import io.github.sanketdebnath.engawa.explore.ui.FannedCovers
import io.github.sanketdebnath.engawa.explore.ui.SourceMark
import io.github.sanketdebnath.engawa.explore.ui.cardColor
import io.github.sanketdebnath.engawa.library.ui.LibraryMenu
import io.github.sanketdebnath.engawa.library.ui.LibraryMenuItem
import io.github.sanketdebnath.engawa.settings.sources.model.SourceConfigItem
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.arrange_move_earlier
import io.github.sanketdebnath.engawa.ui.resources.arrange_move_later
import io.github.sanketdebnath.engawa.ui.resources.arrange_options
import io.github.sanketdebnath.engawa.ui.resources.create_shortcut
import io.github.sanketdebnath.engawa.ui.resources.ic_disable
import io.github.sanketdebnath.engawa.ui.resources.ic_expand_less
import io.github.sanketdebnath.engawa.ui.resources.ic_expand_more
import io.github.sanketdebnath.engawa.ui.resources.ic_more_vert
import io.github.sanketdebnath.engawa.ui.resources.ic_pin
import io.github.sanketdebnath.engawa.ui.resources.ic_reorder_handle
import io.github.sanketdebnath.engawa.ui.resources.ic_settings
import io.github.sanketdebnath.engawa.ui.resources.ic_shortcut
import io.github.sanketdebnath.engawa.ui.resources.ic_sort_asc
import io.github.sanketdebnath.engawa.ui.resources.ic_unpin
import io.github.sanketdebnath.engawa.ui.resources.settings
import io.github.sanketdebnath.engawa.ui.resources.source_kept_front
import io.github.sanketdebnath.engawa.ui.resources.source_pin
import io.github.sanketdebnath.engawa.ui.resources.source_remove
import io.github.sanketdebnath.engawa.ui.resources.source_unpin
import io.github.sanketdebnath.engawa.ui.resources.to_top
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

val ArrangeCardShape = RoundedCornerShape(32.dp)

/** Hold to drag, tap for the options. The options also hold the moves, for people who cannot drag. */
@Composable
fun ArrangeCard(
	item: SourceConfigItem,
	covers: List<String>,
	canMoveEarlier: Boolean,
	canMoveLater: Boolean,
	canReorder: Boolean,
	canRemove: Boolean,
	canCreateShortcut: Boolean,
	canOpenSettings: Boolean,
	listener: SourcesManageListener,
	modifier: Modifier = Modifier,
) {
	val source = item.source
	val title = source.displayTitle()
	var isMenuOpen by remember { mutableStateOf(false) }
	val optionsLabel = stringResource(Res.string.arrange_options, title)
	val moves = listOfNotNull(
		if (canMoveEarlier) {
			LibraryMenuItem(stringResource(Res.string.arrange_move_earlier), Res.drawable.ic_expand_less) {
				listener.onMove(source, -1)
			}
		} else {
			null
		},
		if (canMoveLater) {
			LibraryMenuItem(stringResource(Res.string.arrange_move_later), Res.drawable.ic_expand_more) {
				listener.onMove(source, 1)
			}
		} else {
			null
		},
	)
	PressableSurface(
		onClick = { isMenuOpen = true },
		corners = Corners(32.dp),
		color = source.cardColor(),
		contentColor = Color.White,
		modifier = modifier.semantics {
			onClick(label = optionsLabel) {
				isMenuOpen = true
				true
			}
			customActions = moves.map { move ->
				CustomAccessibilityAction(move.title) {
					move.onClick()
					true
				}
			}
		},
	) {
		Column {
			CardCovers(item, covers)
			Row(
				modifier = Modifier.padding(start = 14.dp, end = 12.dp, top = 4.dp, bottom = 12.dp),
				horizontalArrangement = Arrangement.spacedBy(6.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				Column(Modifier.weight(1f)) {
					Text(
						text = title,
						autoSize = keepWordsWhole(MaterialTheme.typography.titleSmall),
						style = MaterialTheme.typography.titleSmall,
						maxLines = 2,
						overflow = TextOverflow.Ellipsis,
					)
					Text(
						text = source.summary().orEmpty(),
						style = MaterialTheme.typography.bodySmall,
						maxLines = 2,
						overflow = TextOverflow.Ellipsis,
					)
				}
				Icon(
					painter = painterResource(
						when {
							item.isPinned -> Res.drawable.ic_pin
							canReorder -> Res.drawable.ic_reorder_handle
							else -> Res.drawable.ic_more_vert
						},
					),
					contentDescription = if (item.isPinned) stringResource(Res.string.source_kept_front) else null,
				)
			}
			LibraryMenu(
				items = moves + otherOptions(item, canReorder, canRemove, canCreateShortcut, canOpenSettings, listener),
				isOpen = isMenuOpen,
				onDismiss = { isMenuOpen = false },
			)
		}
	}
}

@Composable
private fun CardCovers(item: SourceConfigItem, covers: List<String>) {
	Box(
		modifier = Modifier
			.fillMaxWidth()
			.height(124.dp),
		contentAlignment = Alignment.Center,
	) {
		if (covers.isEmpty()) {
			SourceMark(item.source, 64.dp, background = Color.White.copy(alpha = 0.14f))
		} else {
			FannedCovers(item.source, covers, coverWidth = 66.dp)
		}
	}
}

@Composable
private fun otherOptions(
	item: SourceConfigItem,
	canReorder: Boolean,
	canRemove: Boolean,
	canCreateShortcut: Boolean,
	canOpenSettings: Boolean,
	listener: SourcesManageListener,
): List<LibraryMenuItem> {
	val source = item.source
	return buildList {
		if (canReorder) {
			add(
				LibraryMenuItem(stringResource(Res.string.to_top), Res.drawable.ic_sort_asc) {
					listener.onMoveToTop(source)
				},
			)
		}
		add(
			LibraryMenuItem(
				title = stringResource(if (item.isPinned) Res.string.source_unpin else Res.string.source_pin),
				icon = if (item.isPinned) Res.drawable.ic_unpin else Res.drawable.ic_pin,
			) { listener.onPinClick(item) },
		)
		if (canOpenSettings) {
			add(
				LibraryMenuItem(stringResource(Res.string.settings), Res.drawable.ic_settings) {
					listener.onSettingsClick(source)
				},
			)
		}
		if (canCreateShortcut) {
			add(
				LibraryMenuItem(stringResource(Res.string.create_shortcut), Res.drawable.ic_shortcut) {
					listener.onShortcutClick(source)
				},
			)
		}
		if (canRemove) {
			add(
				LibraryMenuItem(stringResource(Res.string.source_remove), Res.drawable.ic_disable) {
					listener.onRemoveClick(source)
				},
			)
		}
	}
}
