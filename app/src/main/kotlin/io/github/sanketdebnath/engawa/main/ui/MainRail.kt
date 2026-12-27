package io.github.sanketdebnath.engawa.main.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.prefs.NavItem
import io.github.sanketdebnath.engawa.core.prefs.title
import io.github.sanketdebnath.engawa.core.ui.compose.keepWordsWhole
import io.github.sanketdebnath.engawa.library.ui.HeaderButton

/** A section with its name and the gap below it. */
private val RoomyItemHeight = 78.dp

/** The button to continue reading and the space above and below the sections. */
private val RoomyExtraHeight = 100.dp

/**
 * The main sections beside the content, on wide screens.
 *
 * @param onContinue opens the last manga, or null when there is none to continue
 */
@Composable
fun MainRail(
	state: MainBarState,
	hasLabels: Boolean,
	onContinue: (() -> Unit)?,
	onClick: (NavItem) -> Unit,
) {
	Surface(
		Modifier.fillMaxHeight(),
		color = MaterialTheme.colorScheme.surface,
		contentColor = MaterialTheme.colorScheme.onSurface,
	) {
		BoxWithConstraints(
			Modifier.windowInsetsPadding(
				WindowInsets.systemBars.union(WindowInsets.displayCutout)
					.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical),
			),
		) {
			// On a phone on its side the full rail would cut a section in half
			val isCompact = maxHeight < RoomyItemHeight * state.items.size + RoomyExtraHeight
			Column(
				modifier = Modifier
					.width(96.dp)
					.verticalScroll(rememberScrollState())
					.padding(vertical = if (isCompact) 6.dp else 22.dp),
				horizontalAlignment = Alignment.CenterHorizontally,
				verticalArrangement = Arrangement.spacedBy(if (isCompact) 2.dp else 8.dp),
			) {
				if (onContinue != null) {
					ContinueButton(onContinue)
				}
				for (item in state.items) {
					val isSelected = item == state.selected
					RailItem(
						item = item,
						isSelected = isSelected,
						count = if (item == NavItem.FEED) state.feedCount else 0,
						// Like the bar of a phone, a compact rail names only the open section
						hasLabel = hasLabels && (isSelected || !isCompact),
						onClick = { onClick(item) },
					)
				}
			}
		}
	}
}

/** Opens the last manga. */
@Composable
fun ContinueButton(onClick: () -> Unit) {
	Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
		HeaderButton(R.drawable.ic_play, stringResource(R.string._continue), onClick = onClick)
	}
}

@Composable
private fun RailItem(item: NavItem, isSelected: Boolean, count: Int, hasLabel: Boolean, onClick: () -> Unit) {
	val title = stringResource(item.title)
	Column(
		modifier = Modifier
			.width(88.dp)
			.clip(RoundedCornerShape(20.dp))
			.selectable(selected = isSelected, role = Role.Tab, onClick = onClick)
			.semantics { contentDescription = title }
			.padding(vertical = 6.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(5.dp),
	) {
		Surface(
			modifier = Modifier.size(60.dp, 36.dp),
			shape = CircleShape,
			color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
			contentColor = MaterialTheme.colorScheme.onSurface,
		) {
			Box(contentAlignment = Alignment.Center) {
				CountBadge(count) { Icon(painterResource(item.barIcon(isSelected)), contentDescription = null) }
			}
		}
		if (hasLabel) {
			Text(
				text = title,
				modifier = Modifier.fillMaxWidth(),
				autoSize = keepWordsWhole(MaterialTheme.typography.labelSmall),
				style = MaterialTheme.typography.labelSmall,
				textAlign = TextAlign.Center,
				maxLines = 2,
				overflow = TextOverflow.Ellipsis,
			)
		}
	}
}
