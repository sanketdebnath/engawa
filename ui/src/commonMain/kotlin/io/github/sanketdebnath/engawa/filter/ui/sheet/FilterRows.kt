package io.github.sanketdebnath.engawa.filter.ui.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.ChoiceChip
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.languageName
import io.github.sanketdebnath.engawa.filter.data.PersistableFilter
import io.github.sanketdebnath.engawa.filter.ui.FilterCoordinator
import io.github.sanketdebnath.engawa.filter.ui.model.FilterProperty
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.library.ui.InkRangeSlider
import io.github.sanketdebnath.engawa.library.ui.InkSlider
import io.github.sanketdebnath.engawa.library.ui.LibraryMenu
import io.github.sanketdebnath.engawa.library.ui.LibraryMenuItem
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.any
import io.github.sanketdebnath.engawa.ui.resources.author
import io.github.sanketdebnath.engawa.ui.resources.browse_first_published
import io.github.sanketdebnath.engawa.ui.resources.browse_saved_filter_options
import io.github.sanketdebnath.engawa.ui.resources.delete
import io.github.sanketdebnath.engawa.ui.resources.ic_delete
import io.github.sanketdebnath.engawa.ui.resources.ic_edit
import io.github.sanketdebnath.engawa.ui.resources.ic_expand_more
import io.github.sanketdebnath.engawa.ui.resources.ic_more_vert
import io.github.sanketdebnath.engawa.ui.resources.language
import io.github.sanketdebnath.engawa.ui.resources.memory_usage_pattern
import io.github.sanketdebnath.engawa.ui.resources.original_language
import io.github.sanketdebnath.engawa.ui.resources.rename
import io.github.sanketdebnath.engawa.ui.resources.saved_filters
import io.github.sanketdebnath.engawa.ui.resources.year
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.YEAR_UNKNOWN
import java.util.Locale
import kotlin.math.roundToInt

/** The year at the open end of a slider means "any". */
internal fun yearOrUnknown(year: Int, openEnd: Int): Int = if (year == openEnd) YEAR_UNKNOWN else year

@Composable
internal fun YearSections(filter: FilterCoordinator) {
	val year by filter.year.collectAsState()
	val yearRange by filter.yearRange.collectAsState()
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
	val title = stringResource(Res.string.year)
	FilterSection(title) {
		InkSlider(
			value = value,
			range = first.toFloat()..last.toFloat(),
			label = title,
			valueText = if (current == first) stringResource(Res.string.any) else current.toString(),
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
	val title = stringResource(Res.string.browse_first_published)
	FilterSection(title) {
		InkRangeSlider(
			value = value,
			range = first.toFloat()..last.toFloat(),
			label = title,
			valueText = if (currentFrom == first && currentTo == last) {
				stringResource(Res.string.any)
			} else {
				stringResource(Res.string.memory_usage_pattern, currentFrom.toString(), currentTo.toString())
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
	val locale by filter.locale.collectAsState()
	val originalLocale by filter.originalLocale.collectAsState()
	val authors by filter.authors.collectAsState()
	val pickers = listOfNotNull(
		localePicker(stringResource(Res.string.language), locale, filter::setLocale),
		localePicker(stringResource(Res.string.original_language), originalLocale, filter::setOriginalLocale),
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
	val selected = property.selectedItems.firstOrNull()
	return Picker(
		title = title,
		value = selected.languageName(),
		options = property.availableItems.map { locale ->
			LibraryMenuItem(locale.languageName(),isSelected = locale == selected) { onPick(locale) }
		},
	)
}

@Composable
private fun authorPicker(property: FilterProperty<String>, onPick: (String?) -> Unit): Picker? {
	val selected = property.selectedItems.firstOrNull()
	val any = stringResource(Res.string.any)
	val names = (listOfNotNull(selected) + property.availableItems).distinct()
	if (names.isEmpty()) {
		return null
	}
	return Picker(
		title = stringResource(Res.string.author),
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
			trailing = { Icon(painterResource(Res.drawable.ic_expand_more), contentDescription = null) },
		)
		LibraryMenu(picker.options, isOpen) { isOpen = false }
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SavedFilterSection(filter: FilterCoordinator, onRenameClick: (PersistableFilter) -> Unit) {
	val saved by filter.savedFilters.collectAsState()
	if (saved.isEmpty()) {
		return
	}
	FilterSection(stringResource(Res.string.saved_filters)) {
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
			icon = painterResource(Res.drawable.ic_more_vert),
			label = stringResource(Res.string.browse_saved_filter_options, name),
			onClick = { isOpen = true },
		)
		LibraryMenu(
			items = listOf(
				LibraryMenuItem(stringResource(Res.string.rename), Res.drawable.ic_edit, onClick = onRename),
				LibraryMenuItem(stringResource(Res.string.delete), Res.drawable.ic_delete, onClick = onDelete),
			),
			isOpen = isOpen,
			onDismiss = { isOpen = false },
		)
	}
}
