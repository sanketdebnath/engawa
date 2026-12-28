package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.ui.model.titleRes
import io.github.sanketdebnath.engawa.desktop.Panel
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.back
import io.github.sanketdebnath.engawa.desktop.resources.change_order
import io.github.sanketdebnath.engawa.desktop.resources.filter_count
import io.github.sanketdebnath.engawa.filter.ui.FilterCoordinator
import io.github.sanketdebnath.engawa.filter.ui.sheet.UsualOrders
import io.github.sanketdebnath.engawa.library.ui.LibraryMenu
import io.github.sanketdebnath.engawa.library.ui.LibraryMenuItem
import io.github.sanketdebnath.engawa.ui.resources.ic_clear_all
import io.github.sanketdebnath.engawa.ui.resources.ic_sort_desc
import io.github.sanketdebnath.engawa.ui.resources.list_more_orders
import io.github.sanketdebnath.engawa.ui.resources.reset_filter
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.MangaListFilter
import io.github.sanketdebnath.engawa.ui.resources.Res as SharedRes

/**
 * The name of a list that can be put in order and narrowed down, with the order below it.
 *
 * @param problem takes the place of the order
 * @param menu what the title offers after the orders
 */
@Composable
fun RowScope.FilteredTitle(
	title: String,
	filter: FilterCoordinator,
	state: WindowState,
	style: TextStyle,
	menu: List<LibraryMenuItem>,
	problem: String? = null,
	overlay: @Composable () -> Unit = {},
) {
	val snapshot by remember(filter) { filter.observe() }.collectAsState(filter.snapshot())
	val order = stringResource(snapshot.sortOrder.titleRes)
	val count = snapshot.listFilter.optionCount
	var isMenuOpen by remember { mutableStateOf(false) }
	Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
		// Two lines are a little higher than the header, which has room around it
		Column(Modifier.weight(1f, fill = false).wrapContentHeight(unbounded = true)) {
			Text(
				title,
				Modifier.semantics { heading() },
				style = style,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
			)
			Text(
				problem ?: if (count == 0) order else pluralStringResource(Res.plurals.filter_count, count, count, order),
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				style = MaterialTheme.typography.bodyMedium,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
			)
		}
		Box {
			RoundButton(Icons.ExpandMore, stringResource(Res.string.change_order), onClick = { isMenuOpen = true })
			LibraryMenu(orderItems(filter, state) + menu, isMenuOpen) { isMenuOpen = false }
			overlay()
		}
	}
}

@Composable
private fun orderItems(filter: FilterCoordinator, state: WindowState): List<LibraryMenuItem> {
	val orders by filter.sortOrder.collectAsState()
	val offered = orders.availableItems.filter { it in UsualOrders || it in orders.selectedItems }
	return offered.map { order ->
		LibraryMenuItem(stringResource(order.titleRes), isSelected = order in orders.selectedItems) {
			filter.setSortOrder(order)
		}
	} + listOfNotNull(
		// The filter has them all
		LibraryMenuItem(stringResource(SharedRes.string.list_more_orders), SharedRes.drawable.ic_sort_desc) {
			state.panel = Panel.Filter(filter)
		}.takeIf { offered.size < orders.availableItems.size },
		LibraryMenuItem(stringResource(SharedRes.string.reset_filter), SharedRes.drawable.ic_clear_all, onClick = filter::reset)
			.takeIf { filter.isFilterApplied },
	)
}

/** How many things a list is narrowed down by, besides the text that is searched. */
private val MangaListFilter.optionCount: Int
	get() = tags.size + tagsExclude.size + states.size + types.size + contentRating.size + demographics.size +
		listOfNotNull(locale, originalLocale, author).size +
		listOf(year > 0, yearFrom > 0 || yearTo > 0).count { it }

@Composable
fun BackButton(state: WindowState) = RoundButton(
	Icons.ArrowBack, stringResource(Res.string.back), { state.goBack() }, Modifier.offset(x = (-12).dp),
)
