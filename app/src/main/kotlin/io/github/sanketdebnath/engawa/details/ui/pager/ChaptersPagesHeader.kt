package io.github.sanketdebnath.engawa.details.ui.pager

import androidx.annotation.DrawableRes
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.ChoiceChip
import io.github.sanketdebnath.engawa.core.ui.compose.SegmentedRow
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.library.ui.LibraryMenu
import io.github.sanketdebnath.engawa.library.ui.LibraryMenuItem
import kotlin.math.abs
import kotlin.math.roundToInt

private const val MIN_GRID_SIZE = 50f
private const val MAX_GRID_SIZE = 150f
private const val GRID_SIZE_STEPS = 19
private val SwipeDistance = 64.dp

/** Something to do with what is selected in the open tab. */
class SelectionAction(
	val title: String,
	@DrawableRes val icon: Int,
	val onClick: () -> Unit,
)

@Composable
fun SheetTabs(
	tabs: List<SheetTab>,
	selected: SheetTab,
	newChaptersCount: Int,
	onSelect: (SheetTab) -> Unit,
) {
	SegmentedRow(
		items = tabs,
		isSelected = { it == selected },
		nameOf = { tab ->
			val title = stringResource(tab.title)
			if (tab == SheetTab.CHAPTERS && newChaptersCount > 0) {
				stringResource(R.string.deck_position_new, title, newChaptersCount)
			} else {
				title
			}
		},
		onClick = onSelect,
	)
}

/** A sideways swipe moves to the tab beside the open one. */
@Composable
fun Modifier.swipeTabs(isEnabled: Boolean, onSwipe: (Int) -> Unit): Modifier {
	if (!isEnabled) {
		return this
	}
	val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
	val latestOnSwipe by rememberUpdatedState(onSwipe)
	return pointerInput(isRtl) {
		var distance = 0f
		detectHorizontalDragGestures(
			onDragStart = { distance = 0f },
			onDragEnd = { latestOnSwipe(swipeStep(distance, SwipeDistance.toPx(), isRtl)) },
		) { _, amount -> distance += amount }
	}
}

/** @return how many tabs to move on: the next one comes in from the end side */
internal fun swipeStep(distance: Float, threshold: Float, isRtl: Boolean): Int = when {
	abs(distance) < threshold -> 0
	(distance < 0) != isRtl -> 1
	else -> -1
}

@Composable
fun ChapterTools(count: Int, menu: List<LibraryMenuItem>, isFiltered: Boolean, onSearchClick: () -> Unit) {
	Row(verticalAlignment = Alignment.CenterVertically) {
		Text(
			text = if (count > 0) pluralStringResource(R.plurals.chapters, count, count) else "",
			modifier = Modifier
				.weight(1f)
				.padding(start = 2.dp),
			style = MaterialTheme.typography.titleSmall,
		)
		HeaderButton(R.drawable.ic_search, stringResource(R.string.search_chapters), onClick = onSearchClick)
		Box {
			var isMenuOpen by remember { mutableStateOf(false) }
			HeaderButton(
				icon = R.drawable.ic_tune,
				label = stringResource(R.string.details_chapter_options),
				isActive = isFiltered,
			) { isMenuOpen = true }
			LibraryMenu(menu, isMenuOpen) { isMenuOpen = false }
		}
	}
}

@Composable
fun GridSizeSlider(size: Int, onChange: (Int) -> Unit) {
	val colors = MaterialTheme.colorScheme
	// The setting answers a moment later, which would make the handle jump back while it is dragged
	var current by remember { mutableIntStateOf(size) }
	val label = stringResource(R.string.grid_size)
	val percent = stringResource(R.string.percent_string_pattern, current.toString())
	Row(
		horizontalArrangement = Arrangement.spacedBy(14.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		Icon(painterResource(R.drawable.ic_size_large), contentDescription = null)
		Slider(
			value = current.toFloat().coerceIn(MIN_GRID_SIZE, MAX_GRID_SIZE),
			onValueChange = { value ->
				val newSize = value.roundToInt()
				if (newSize != current) {
					current = newSize
					onChange(newSize)
				}
			},
			modifier = Modifier
				.weight(1f)
				.semantics {
					contentDescription = label
					stateDescription = percent
				},
			valueRange = MIN_GRID_SIZE..MAX_GRID_SIZE,
			steps = GRID_SIZE_STEPS,
			colors = SliderDefaults.colors(
				thumbColor = colors.onSurface,
				activeTrackColor = colors.onSurface,
				activeTickColor = Color.Transparent,
				inactiveTrackColor = colors.secondaryContainer,
				inactiveTickColor = Color.Transparent,
			),
		)
	}
}

@Composable
fun SelectionActions(actions: List<SelectionAction>) {
	FlowRow(
		modifier = Modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.spacedBy(6.dp),
		verticalArrangement = Arrangement.spacedBy(6.dp),
	) {
		for (action in actions) {
			ChoiceChip(action.title, isSelected = null, onClick = action.onClick, icon = action.icon)
		}
	}
}
