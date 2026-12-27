package io.github.sanketdebnath.engawa.filter.ui.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.ChoiceChip
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayName
import io.github.sanketdebnath.engawa.filter.data.PersistableFilter
import io.github.sanketdebnath.engawa.filter.ui.FilterCoordinator
import io.github.sanketdebnath.engawa.filter.ui.model.FilterProperty
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.library.ui.InkRangeSlider
import io.github.sanketdebnath.engawa.library.ui.InkSlider
import io.github.sanketdebnath.engawa.library.ui.LibraryMenu
import io.github.sanketdebnath.engawa.library.ui.LibraryMenuItem
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.ic_delete
import io.github.sanketdebnath.engawa.ui.resources.ic_edit
import org.koitharu.kotatsu.parsers.model.YEAR_UNKNOWN
import java.util.Locale
import kotlin.math.roundToInt

/** The year at the open end of a slider means "any". */
internal fun yearOrUnknown(year: Int, openEnd: Int): Int = if (year == openEnd) YEAR_UNKNOWN else year

@Composable
internal fun YearSections(filter: FilterCoordinator) {
	val year by filter.year.collectAsStateWithLifecycle()
	val yearRange by filter.yearRange.collectAsStateWithLifecycle()
	if (!year.isEmpty()) {
		YearSection(year, filter::setYear)
	}
	if (!yearRange.isEmpty()) {
		YearRangeSection(yearRange, filter::setYearRange)
	}
}

/** The list only reloads once the slider is let go. */
@Composable
private fun YearSection(property: FilterProperty<Int>, onChange: (Int) -> Unit) {
	val first = property.availableItems.first()
	val last = property.availableItems.last()
	val selected = property.selectedItems.firstOrNull()?.coerceIn(first, last) ?: first
	var value by remember(selected) { mutableFloatStateOf(selected.toFloat()) }
	val current = value.roundToInt()
	val title = stringResource(R.string.year)
	FilterSection(title) {
		InkSlider(
			value = value,
			range = first.toFloat()..last.toFloat(),
			label = title,
			valueText = if (current == first) stringResource(R.string.any) else current.toString(),
			onChange = { value = it },
			onChangeFinished = { onChange(yearOrUnknown(value.roundToInt(), first)) },
		)
	}
}

@Composable
private fun YearRangeSection(property: FilterProperty<Int>, onChange: (Int, Int) -> Unit) {
	val first = property.availableItems.first()
	val last = property.availableItems.last()
	val from = property.selectedItems.firstOrNull()?.coerceIn(first, last) ?: first
	val to = property.selectedItems.lastOrNull()?.coerceIn(from, last) ?: last
	var value by remember(from, to) { mutableStateOf(from.toFloat()..to.toFloat()) }
	val currentFrom = value.start.roundToInt()
	val currentTo = value.endInclusive.roundToInt()
	val title = stringResource(R.string.browse_first_published)
	FilterSection(title) {
		InkRangeSlider(
			value = value,
			range = first.toFloat()..last.toFloat(),
			label = title,
			valueText = if (currentFrom == first && currentTo == last) {
				stringResource(R.string.any)
			} else {
				stringResource(R.string.memory_usage_pattern, currentFrom.toString(), currentTo.toString())
			},
			onChange = { value = it },
			onChangeFinished = {
				onChange(
					yearOrUnknown(value.start.roundToInt(), first),
					yearOrUnknown(value.endInclusive.roundToInt(), last),
				)
			},
		)
	}
}

private class Picker(val title: String, val value: String, val options: List<LibraryMenuItem>)

@Composable
internal fun PickerRows(filter: FilterCoordinator) {
	val locale by filter.locale.collectAsStateWithLifecycle()
	val originalLocale by filter.originalLocale.collectAsStateWithLifecycle()
	val authors by filter.authors.collectAsStateWithLifecycle()
	val pickers = listOfNotNull(
		localePicker(stringResource(R.string.language), locale, filter::setLocale),
		localePicker(stringResource(R.string.original_language), originalLocale, filter::setOriginalLocale),
		authorPicker(authors, filter::setAuthor),
	)
	if (pickers.isEmpty()) {
		return
	}
	Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
		pickers.forEachIndexed { index, picker -> PickerRow(picker, Corners.column(index, pickers.size, 26.dp)) }
	}
}

@Composable
private fun localePicker(title: String, property: FilterProperty<Locale?>, onPick: (Locale?) -> Unit): Picker? {
	if (property.isEmpty()) {
		return null
	}
	val context = LocalContext.current
	val selected = property.selectedItems.firstOrNull()
	return Picker(
		title = title,
		value = selected.getDisplayName(context),
		options = property.availableItems.map { locale ->
			LibraryMenuItem(locale.getDisplayName(context), isSelected = locale == selected) { onPick(locale) }
		},
	)
}

@Composable
private fun authorPicker(property: FilterProperty<String>, onPick: (String?) -> Unit): Picker? {
	val selected = property.selectedItems.firstOrNull()
	val any = stringResource(R.string.any)
	val names = (listOfNotNull(selected) + property.availableItems).distinct()
	if (names.isEmpty()) {
		return null
	}
	return Picker(
		title = stringResource(R.string.author),
		value = selected ?: any,
		options = listOf(LibraryMenuItem(any, isSelected = selected == null) { onPick(null) }) + names.map { name ->
			LibraryMenuItem(name, isSelected = name == selected) { onPick(name) }
		},
	)
}

@Composable
private fun PickerRow(picker: Picker, corners: Corners) {
	Box {
		var isOpen by remember { mutableStateOf(false) }
		ActionRow(
			title = picker.title,
			corners = corners,
			onClick = { isOpen = true },
			support = picker.value,
			trailing = { Icon(painterResource(R.drawable.ic_expand_more), contentDescription = null) },
		)
		LibraryMenu(picker.options, isOpen) { isOpen = false }
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SavedFilterSection(filter: FilterCoordinator, onRenameClick: (PersistableFilter) -> Unit) {
	val saved by filter.savedFilters.collectAsStateWithLifecycle()
	if (saved.isEmpty()) {
		return
	}
	FilterSection(stringResource(R.string.saved_filters)) {
		FlowRow(
			horizontalArrangement = Arrangement.spacedBy(6.dp),
			verticalArrangement = Arrangement.spacedBy(6.dp),
		) {
			for (preset in saved.availableItems) {
				Row(verticalAlignment = Alignment.CenterVertically) {
					ChoiceChip(
						title = preset.name,
						isSelected = preset in saved.selectedItems,
						onClick = { filter.setAdjusted(preset.filter) },
					)
					SavedFilterMenu(
						name = preset.name,
						onRename = { onRenameClick(preset) },
						onDelete = { filter.deleteSavedFilter(preset.id) },
					)
				}
			}
		}
	}
}

@Composable
private fun SavedFilterMenu(name: String, onRename: () -> Unit, onDelete: () -> Unit) {
	Box {
		var isOpen by remember { mutableStateOf(false) }
		HeaderButton(
			icon = R.drawable.ic_more_vert,
			label = stringResource(R.string.browse_saved_filter_options, name),
			onClick = { isOpen = true },
		)
		LibraryMenu(
			items = listOf(
				LibraryMenuItem(stringResource(R.string.rename), Res.drawable.ic_edit, onClick = onRename),
				LibraryMenuItem(stringResource(R.string.delete), Res.drawable.ic_delete, onClick = onDelete),
			),
			isOpen = isOpen,
			onDismiss = { isOpen = false },
		)
	}
}
