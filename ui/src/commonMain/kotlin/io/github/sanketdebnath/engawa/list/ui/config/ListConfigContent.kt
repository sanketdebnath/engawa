package io.github.sanketdebnath.engawa.list.ui.config

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.model.titleRes
import io.github.sanketdebnath.engawa.core.ui.compose.ChoiceChip
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.compose.SegmentedRow
import io.github.sanketdebnath.engawa.core.ui.compose.SwitchRow
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.library.ui.InkSlider
import io.github.sanketdebnath.engawa.list.domain.ListSortOrder
import io.github.sanketdebnath.engawa.ui.resources.browse_cover_size
import io.github.sanketdebnath.engawa.ui.resources.browse_group_by_date
import io.github.sanketdebnath.engawa.ui.resources.browse_order
import io.github.sanketdebnath.engawa.ui.resources.by_name
import io.github.sanketdebnath.engawa.ui.resources.last_read
import io.github.sanketdebnath.engawa.ui.resources.list_more_orders
import io.github.sanketdebnath.engawa.ui.resources.list_order_new
import io.github.sanketdebnath.engawa.ui.resources.percent_string_pattern
import io.github.sanketdebnath.engawa.ui.resources.progress
import io.github.sanketdebnath.engawa.ui.resources.show_quick_filters
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt
import io.github.sanketdebnath.engawa.ui.resources.Res as R

private val UsualOrders = listOf(
	ListSortOrder.LAST_READ to R.string.last_read,
	ListSortOrder.ALPHABETIC to R.string.by_name,
	ListSortOrder.NEW_CHAPTERS to R.string.list_order_new,
	ListSortOrder.PROGRESS to R.string.progress,
)

private val GridSizes = 50f..150f

/** One stop for every 5 percent. */
private const val GRID_SIZE_STEPS = 19

/** The options of a list one below the other. The caller puts them into a column and names them. */
@Composable
fun ListConfigContent(viewModel: ListConfigViewModel) {
	val state by viewModel.state.collectAsState()
	Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
		for (looks in ListLook.entries.chunked(2)) {
			Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
				for (look in looks) {
					LookTile(look, look == state.look, Modifier.weight(1f)) { viewModel.setLook(look) }
				}
			}
		}
	}
	if (state.look == ListLook.GRID) {
		Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
			val label = stringResource(R.string.browse_cover_size)
			SectionTitle(label)
			InkSlider(
				value = state.gridSize.toFloat().coerceIn(GridSizes),
				range = GridSizes,
				label = label,
				valueText = stringResource(R.string.percent_string_pattern, state.gridSize.toString()),
				onChange = { viewModel.setGridSize(it.roundToInt()) },
				steps = GRID_SIZE_STEPS,
			)
		}
	}
	if (viewModel.sortOrders.isNotEmpty()) {
		OrderSection(viewModel.sortOrders, state.sortOrder, viewModel::setSortOrder)
	}
	val isGrouped = state.isGrouped
	val isQuickFilter = state.isQuickFilter
	val switchCount = listOfNotNull(isGrouped, isQuickFilter).size
	if (switchCount > 0) {
		Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
			if (isGrouped != null) {
				SwitchRow(
					title = stringResource(R.string.browse_group_by_date),
					isChecked = isGrouped && state.isGroupingAvailable,
					corners = Corners.column(0, switchCount, 26.dp),
					onChange = viewModel::setGrouped,
					isEnabled = state.isGroupingAvailable,
				)
			}
			if (isQuickFilter != null) {
				SwitchRow(
					title = stringResource(R.string.show_quick_filters),
					isChecked = isQuickFilter,
					corners = Corners.column(switchCount - 1, switchCount, 26.dp),
					onChange = viewModel::setQuickFilter,
				)
			}
		}
	}
}

/** The four usual orders side by side, and the rest behind a button so that the sheet stays short. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OrderSection(
	sortOrders: List<ListSortOrder>,
	selected: ListSortOrder?,
	onSortOrderChange: (ListSortOrder) -> Unit,
) {
	val usual = UsualOrders.filter { it.first in sortOrders }
	val rest = sortOrders.filterNot { order -> usual.any { it.first == order } }
	var isExpanded by rememberSaveable { mutableStateOf(false) }
	Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
		SectionTitle(stringResource(R.string.browse_order))
		SegmentedRow(
			items = usual,
			isSelected = { it.first == selected },
			nameOf = { stringResource(it.second) },
			onClick = { onSortOrderChange(it.first) },
		)
		// An order chosen from the rest has to stay visible
		if (isExpanded || selected in rest) {
			FlowRow(
				horizontalArrangement = Arrangement.spacedBy(6.dp),
				verticalArrangement = Arrangement.spacedBy(6.dp),
			) {
				for (order in rest) {
					ChoiceChip(
						title = stringResource(order.titleRes),
						isSelected = order == selected,
						onClick = { onSortOrderChange(order) },
					)
				}
			}
		} else if (rest.isNotEmpty()) {
			TonalButton(stringResource(R.string.list_more_orders), { isExpanded = true })
		}
	}
}

@Composable
private fun LookTile(look: ListLook, isSelected: Boolean, modifier: Modifier, onClick: () -> Unit) {
	val colors = MaterialTheme.colorScheme
	val corner = if (isSelected) 40.dp else 26.dp
	PressableSurface(
		onClick = onClick,
		corners = Corners(corner),
		color = colors.surfaceContainerHigh,
		contentColor = colors.onSurface,
		modifier = modifier
			.then(
				if (isSelected) {
					Modifier.border(3.dp, colors.onSurface, RoundedCornerShape(corner))
				} else {
					Modifier
				},
			)
			.semantics { selected = isSelected },
	) {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.heightIn(min = 150.dp)
				.padding(14.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Bottom),
		) {
			Box(Modifier.height(86.dp), contentAlignment = Alignment.Center) {
				when (look) {
					ListLook.DECK -> DeckSketch()
					ListLook.GRID -> GridSketch()
					ListLook.LIST -> ListSketch()
					ListLook.DETAILS -> DetailsSketch()
				}
			}
			Text(stringResource(look.title), style = MaterialTheme.typography.labelLarge)
		}
	}
}

@Composable
private fun DeckSketch() {
	val colors = MaterialTheme.colorScheme
	Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
		Block(16.dp, 54.dp, 6.dp, colors.secondaryContainer)
		Block(56.dp, 82.dp, 14.dp, colors.onSurface)
		Block(16.dp, 54.dp, 6.dp, colors.secondaryContainer)
	}
}

@Composable
private fun GridSketch() {
	Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
		repeat(2) {
			Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
				repeat(3) { Block(26.dp, 38.dp, 7.dp) }
			}
		}
	}
}

@Composable
private fun ListSketch() {
	Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
		repeat(3) {
			Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
				Block(16.dp, 23.dp, 5.dp)
				Block(74.dp, 8.dp, 4.dp)
			}
		}
	}
}

@Composable
private fun DetailsSketch() {
	Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
		repeat(2) {
			Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
				Block(26.dp, 38.dp, 7.dp)
				Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
					Block(66.dp, 8.dp, 4.dp)
					Block(48.dp, 6.dp, 3.dp, MaterialTheme.colorScheme.secondaryContainer)
				}
			}
		}
	}
}

@Composable
private fun Block(
	width: Dp,
	height: Dp,
	corner: Dp,
	color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
	Box(
		Modifier
			.size(width, height)
			.background(color, RoundedCornerShape(corner)),
	)
}
