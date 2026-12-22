package org.koitharu.kotatsu.library.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.GlassSurface
import org.koitharu.kotatsu.core.ui.compose.PressableSurface

/** @param isGrid null for sections that have no grid */
@Composable
fun LibraryHeader(
	title: String,
	menu: List<LibraryMenuItem>,
	isGrid: Boolean?,
	listener: HeaderListener,
	modifier: Modifier = Modifier,
) {
	Row(
		modifier = modifier
			.fillMaxWidth()
			.padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		Box(Modifier.weight(1f)) {
			var isMenuOpen by remember { mutableStateOf(false) }
			PressableSurface(onClick = { isMenuOpen = true }, corners = Corners(24.dp), color = Color.Transparent) {
				Row(
					modifier = Modifier
						.heightIn(min = 48.dp)
						.padding(horizontal = 12.dp),
					horizontalArrangement = Arrangement.spacedBy(4.dp),
					verticalAlignment = Alignment.CenterVertically,
				) {
					Text(
						text = title,
						modifier = Modifier
							.weight(1f, fill = false)
							.semantics { heading() },
						style = MaterialTheme.typography.titleLarge,
						maxLines = 1,
						overflow = TextOverflow.Ellipsis,
					)
					Icon(painterResource(R.drawable.ic_expand_more), contentDescription = null)
				}
			}
			LibraryMenu(menu, isMenuOpen) { isMenuOpen = false }
		}
		HeaderButton(R.drawable.ic_search, stringResource(R.string.search_manga), listener::onSearchClick)
		if (isGrid != null) {
			HeaderButton(
				icon = if (isGrid) R.drawable.ic_view_carousel else R.drawable.ic_grid,
				label = stringResource(if (isGrid) R.string.deck_show_cards else R.string.deck_show_grid),
				onClick = listener::onGridToggle,
			)
		}
		HeaderButton(R.drawable.ic_settings, stringResource(R.string.settings), listener::onSettingsClick)
	}
}

@Composable
fun SelectionHeader(
	count: Int,
	overflow: List<LibraryMenuItem>,
	onClose: () -> Unit,
	onSelectAll: () -> Unit,
	modifier: Modifier = Modifier,
) {
	// Solid, because the list scrolls below this bar and not behind it
	Surface(
		modifier = modifier
			.fillMaxWidth()
			.padding(horizontal = 12.dp),
		shape = CircleShape,
		color = MaterialTheme.colorScheme.surfaceContainerHigh,
		contentColor = MaterialTheme.colorScheme.onSurface,
	) {
		Row(Modifier.padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
			HeaderButton(R.drawable.ic_close, stringResource(R.string.deck_stop_selecting), onClose)
			Text(
				text = stringResource(R.string.deck_selected_count, count),
				modifier = Modifier.weight(1f),
				style = MaterialTheme.typography.titleMedium,
			)
			HeaderButton(R.drawable.ic_select_group, stringResource(android.R.string.selectAll), onSelectAll)
			if (overflow.isNotEmpty()) {
				Box {
					var isMenuOpen by remember { mutableStateOf(false) }
					HeaderButton(R.drawable.ic_expand_more, stringResource(R.string.more)) { isMenuOpen = true }
					LibraryMenu(overflow, isMenuOpen) { isMenuOpen = false }
				}
			}
		}
	}
}

@Composable
fun SelectionBar(
	actions: List<LibraryAction>,
	onAction: (LibraryAction) -> Unit,
	modifier: Modifier = Modifier,
) {
	GlassSurface(shape = CircleShape, modifier = modifier) {
		Row(
			modifier = Modifier
				.fillMaxWidth()
				.height(64.dp)
				.padding(horizontal = 10.dp),
			horizontalArrangement = Arrangement.SpaceBetween,
			verticalAlignment = Alignment.CenterVertically,
		) {
			for (action in actions) {
				HeaderButton(action.icon, stringResource(action.title)) { onAction(action) }
			}
		}
	}
}

@Composable
private fun HeaderButton(@DrawableRes icon: Int, label: String, onClick: () -> Unit) {
	IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
		Icon(painterResource(icon), contentDescription = label)
	}
}

@Composable
private fun LibraryMenu(items: List<LibraryMenuItem>, isOpen: Boolean, onDismiss: () -> Unit) {
	DropdownMenu(
		expanded = isOpen,
		onDismissRequest = onDismiss,
		shape = RoundedCornerShape(28.dp),
		containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
	) {
		for (item in items) {
			DropdownMenuItem(
				text = { Text(item.title, style = MaterialTheme.typography.labelLarge) },
				onClick = {
					onDismiss()
					item.onClick()
				},
				modifier = Modifier.heightIn(min = 52.dp),
				leadingIcon = if (item.icon != 0) {
					{ Icon(painterResource(item.icon), contentDescription = null) }
				} else {
					null
				},
				trailingIcon = if (item.isSelected) {
					{ Icon(painterResource(R.drawable.ic_check), contentDescription = null) }
				} else {
					null
				},
			)
		}
	}
}
