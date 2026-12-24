package org.koitharu.kotatsu.main.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.prefs.NavItem
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.GlassSurface
import org.koitharu.kotatsu.core.ui.compose.PressableSurface
import org.koitharu.kotatsu.core.ui.compose.asFixedText
import org.koitharu.kotatsu.core.ui.compose.shrinkToFit

private const val MAX_LABEL_FONT_SCALE = 1.5f
private val BarHeight = 64.dp

@Immutable
data class MainBarState(
	val items: List<NavItem> = emptyList(),
	val selected: NavItem? = null,
	val feedCount: Int = 0,
	val isVisible: Boolean = true,
	val isScrolledAway: Boolean = false,
)

/** The floating bar of main sections. Only the open section shows its name. */
@Composable
fun MainBar(state: MainBarState, onClick: (NavItem) -> Unit) {
	// Snackbars are anchored to this view, so it keeps its height while the bar is away
	Box(Modifier.height(BarHeight)) {
		SlidingBar(state, onClick)
	}
}

@Composable
private fun SlidingBar(state: MainBarState, onClick: (NavItem) -> Unit) {
	AnimatedVisibility(
		visible = state.isVisible && !state.isScrolledAway,
		enter = slideInVertically { it * 2 },
		exit = slideOutVertically { it * 2 },
	) {
		GlassSurface(shape = CircleShape, modifier = Modifier.padding(horizontal = 24.dp)) {
			Row(
				modifier = Modifier
					.fillMaxWidth()
					.height(BarHeight)
					.padding(horizontal = 8.dp),
				horizontalArrangement = Arrangement.SpaceBetween,
				verticalAlignment = Alignment.CenterVertically,
			) {
				for (item in state.items) {
					MainBarItem(
						item = item,
						isSelected = item == state.selected,
						count = if (item == NavItem.FEED) state.feedCount else 0,
						onClick = { onClick(item) },
						// Measured last, so that the open section's name takes only what the other items leave
						modifier = if (item == state.selected) Modifier.weight(1f, fill = false) else Modifier,
					)
				}
			}
		}
	}
}

@Composable
private fun MainBarItem(
	item: NavItem,
	isSelected: Boolean,
	count: Int,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val title = stringResource(item.title)
	PressableSurface(
		onClick = onClick,
		corners = Corners(24.dp),
		color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
		contentColor = MaterialTheme.colorScheme.onSurface,
		modifier = modifier
			.height(48.dp)
			.widthIn(min = 52.dp)
			.semantics {
				selected = isSelected
				contentDescription = title
			},
	) {
		Row(
			modifier = Modifier
				.animateContentSize()
				.padding(horizontal = 14.dp),
			horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
			verticalAlignment = Alignment.CenterVertically,
		) {
			CountBadge(count) { Icon(painterResource(item.barIcon(isSelected)), contentDescription = null) }
			// Large letters would be cut off here, and the title of the section says the same
			if (isSelected && LocalDensity.current.fontScale <= MAX_LABEL_FONT_SCALE) {
				Text(
					text = title,
					autoSize = shrinkToFit(MaterialTheme.typography.labelMedium),
					style = MaterialTheme.typography.labelMedium,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
				)
			}
		}
	}
}

@Composable
fun CountBadge(count: Int, icon: @Composable () -> Unit) = BadgedBox(
	badge = {
		if (count > 0) {
			Badge(
				containerColor = MaterialTheme.colorScheme.onSurface,
				contentColor = MaterialTheme.colorScheme.surface,
			) {
				// The badge cannot grow with large text, it would cover the icon
				Text(count.toString(), fontSize = 11.dp.asFixedText(), lineHeight = 16.dp.asFixedText())
			}
		}
	},
) {
	icon()
}

/** Compose cannot load the animated selectors that [NavItem.icon] points to. */
@DrawableRes
fun NavItem.barIcon(isSelected: Boolean): Int = when (this) {
	NavItem.HISTORY -> R.drawable.ic_history
	NavItem.FAVORITES -> if (isSelected) R.drawable.ic_heart else R.drawable.ic_heart_outline
	NavItem.LOCAL -> if (isSelected) R.drawable.ic_storage_checked else R.drawable.ic_storage
	NavItem.EXPLORE -> if (isSelected) R.drawable.ic_explore_checked else R.drawable.ic_explore_normal
	NavItem.SUGGESTIONS -> if (isSelected) R.drawable.ic_suggestion_checked else R.drawable.ic_suggestion
	NavItem.FEED -> R.drawable.ic_feed
	NavItem.UPDATED -> if (isSelected) R.drawable.ic_updated_checked else R.drawable.ic_updated
	NavItem.BOOKMARKS -> if (isSelected) R.drawable.ic_bookmark_checked else R.drawable.ic_bookmark
}
