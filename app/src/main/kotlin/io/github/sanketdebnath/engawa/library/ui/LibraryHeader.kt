package io.github.sanketdebnath.engawa.library.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.GlassSurface
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.shrinkToFit

/**
 * The header of a screen that was opened from another one. It has a way back, and no settings button.
 *
 * @param onSearch null for places without a search of their own
 */
@Immutable
data class PlaceHeader(
	val onBack: () -> Unit,
	val subtitle: String? = null,
	val onSearch: (() -> Unit)? = null,
	val onFilter: (() -> Unit)? = null,
	val isFiltered: Boolean = false,
)

/**
 * @param isGrid null for sections that have no grid
 * @param place null for the main sections
 */
@Composable
fun LibraryHeader(
	title: String,
	menu: List<LibraryMenuItem>,
	isGrid: Boolean?,
	listener: HeaderListener,
	modifier: Modifier = Modifier,
	place: PlaceHeader? = null,
) {
	Row(
		modifier = modifier
			.fillMaxWidth()
			.padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		if (place != null) {
			HeaderButton(R.drawable.ic_arrow_back, stringResource(R.string.back), onClick = place.onBack)
		}
		TitleMenu(title, place?.subtitle, menu, Modifier.weight(1f))
		val onSearch = if (place == null) listener::onSearchClick else place.onSearch
		if (onSearch != null) {
			HeaderButton(R.drawable.ic_search, stringResource(R.string.search_manga), onClick = onSearch)
		}
		if (isGrid != null) {
			HeaderButton(
				icon = if (isGrid) R.drawable.ic_view_carousel else R.drawable.ic_grid,
				label = stringResource(if (isGrid) R.string.deck_show_cards else R.string.deck_show_grid),
				onClick = listener::onGridToggle,
			)
		}
		if (place == null) {
			HeaderButton(
				icon = R.drawable.ic_settings,
				label = stringResource(R.string.settings),
				onClick = listener::onSettingsClick,
			)
		} else if (place.onFilter != null) {
			HeaderButton(
				icon = R.drawable.ic_tune,
				label = stringResource(R.string.filter),
				onClick = place.onFilter,
				isActive = place.isFiltered,
			)
		}
	}
}

@Composable
private fun TitleMenu(title: String, subtitle: String?, menu: List<LibraryMenuItem>, modifier: Modifier) {
	Box(modifier) {
		var isMenuOpen by remember { mutableStateOf(false) }
		PressableSurface(
			onClick = { isMenuOpen = true },
			corners = Corners(24.dp),
			color = Color.Transparent,
			isEnabled = menu.isNotEmpty(),
		) {
			Row(
				modifier = Modifier
					.heightIn(min = 48.dp)
					.padding(horizontal = 12.dp),
				horizontalArrangement = Arrangement.spacedBy(4.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				Column(Modifier.weight(1f, fill = false)) {
					Text(
						text = title,
						modifier = Modifier.semantics { heading() },
						autoSize = shrinkToFit(MaterialTheme.typography.titleLarge, smallest = 18.dp),
						style = MaterialTheme.typography.titleLarge,
						maxLines = 1,
						overflow = TextOverflow.Ellipsis,
					)
					if (subtitle != null) {
						Text(
							text = subtitle,
							style = MaterialTheme.typography.labelMedium,
							color = MaterialTheme.colorScheme.onSurfaceVariant,
							maxLines = 1,
							overflow = TextOverflow.Ellipsis,
						)
					}
				}
				if (menu.isNotEmpty()) {
					Icon(painterResource(R.drawable.ic_expand_more), contentDescription = null)
				}
			}
		}
		LibraryMenu(menu, isMenuOpen) { isMenuOpen = false }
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
		Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
			HeaderButton(R.drawable.ic_close, stringResource(R.string.deck_stop_selecting), onClick = onClose)
			Text(
				text = stringResource(R.string.deck_selected_count, count),
				modifier = Modifier.weight(1f),
				style = MaterialTheme.typography.titleMedium,
			)
			HeaderButton(
				icon = R.drawable.ic_select_group,
				label = stringResource(android.R.string.selectAll),
				onClick = onSelectAll,
			)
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

/** @param isActive marks a button whose choice is in effect, such as a filter */
@Composable
fun HeaderButton(
	@DrawableRes icon: Int,
	label: String,
	modifier: Modifier = Modifier,
	isActive: Boolean = false,
	onClick: () -> Unit,
) {
	val colors = MaterialTheme.colorScheme
	IconButton(
		onClick = onClick,
		modifier = modifier
			.size(48.dp)
			.semantics { selected = isActive },
		colors = if (isActive) {
			IconButtonDefaults.iconButtonColors(containerColor = colors.onSurface, contentColor = colors.surface)
		} else {
			IconButtonDefaults.iconButtonColors()
		},
	) {
		Icon(painterResource(icon), contentDescription = label)
	}
}

@Composable
fun LibraryMenu(items: List<LibraryMenuItem>, isOpen: Boolean, onDismiss: () -> Unit) {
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
				modifier = Modifier
					.padding(horizontal = 8.dp)
					.heightIn(min = 52.dp)
					.clip(RoundedCornerShape(20.dp))
					.background(if (item.isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
					.semantics { selected = item.isSelected },
				leadingIcon = if (item.icon != 0) {
					{ Icon(painterResource(item.icon), contentDescription = null) }
				} else {
					null
				},
				trailingIcon = item.count?.let { count ->
					{ Text(count.toString(), style = MaterialTheme.typography.labelLarge) }
				},
			)
		}
	}
}
