package io.github.sanketdebnath.engawa.settings.nav

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.prefs.NavItem
import io.github.sanketdebnath.engawa.core.prefs.title
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.RowTitleStyle
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.main.ui.barIcon

/** The sections of the bar, which can be removed and dragged into another order. */
@Composable
fun NavSections(items: List<NavItem>, viewModel: NavConfigViewModel, modifier: Modifier = Modifier) {
	Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
		SectionTitle(
			stringResource(R.string.settings_in_bar, items.size, viewModel.maxCount),
			Modifier.padding(bottom = 7.dp),
		)
		items.forEachIndexed { index, item ->
			// The row keeps its drag gesture while it changes places
			key(item) {
				SectionRow(item, Corners.column(index, items.size, 26.dp), viewModel)
			}
		}
	}
}

@Composable
private fun SectionRow(item: NavItem, corners: Corners, viewModel: NavConfigViewModel) {
	var height by remember { mutableIntStateOf(0) }
	val hint = viewModel.getUnavailabilityHint(item)
	val title = stringResource(item.title)
	Surface(
		modifier = Modifier
			.fillMaxWidth()
			.onSizeChanged { height = it.height },
		shape = corners.toShape(),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	) {
		Row(
			modifier = Modifier
				.heightIn(min = 60.dp)
				.padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
			horizontalArrangement = Arrangement.spacedBy(14.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Icon(painterResource(item.barIcon(isSelected = false)), contentDescription = null)
			Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
				Text(title, style = RowTitleStyle)
				if (hint != 0) {
					Text(
						text = stringResource(hint),
						style = MaterialTheme.typography.bodyMedium,
						color = MaterialTheme.colorScheme.onSurfaceVariant,
					)
				}
			}
			HeaderButton(R.drawable.ic_delete, stringResource(R.string.remove) + " " + title) {
				viewModel.removeItem(item)
			}
			DragHandle(item, title, viewModel) { height }
		}
	}
}

@Composable
private fun DragHandle(item: NavItem, title: String, viewModel: NavConfigViewModel, rowHeight: () -> Int) {
	var dragged by remember { mutableFloatStateOf(0f) }
	val label = stringResource(R.string.reorder) + " " + title
	val moveUp = stringResource(R.string.settings_move_up)
	val moveDown = stringResource(R.string.settings_move_down)
	fun move(by: Int): Boolean {
		val from = viewModel.items.value.indexOf(item)
		val to = from + by
		if (from < 0 || to !in viewModel.items.value.indices) {
			return false
		}
		viewModel.reorder(from, to)
		return true
	}
	Box(
		modifier = Modifier
			.size(48.dp)
			.semantics {
				contentDescription = label
				customActions = listOf(
					CustomAccessibilityAction(moveUp) { move(-1) },
					CustomAccessibilityAction(moveDown) { move(1) },
				)
			}
			.pointerInput(item) {
				detectVerticalDragGestures(
					onDragStart = { dragged = 0f },
					onVerticalDrag = { change, amount ->
						change.consume()
						dragged += amount
						val step = rowHeight()
						if (step > 0 && dragged >= step && move(1)) {
							dragged -= step
						} else if (step > 0 && dragged <= -step && move(-1)) {
							dragged += step
						}
					},
				)
			},
		contentAlignment = Alignment.Center,
	) {
		Icon(painterResource(R.drawable.ic_reorder_handle), contentDescription = null)
	}
}
