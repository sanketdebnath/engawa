package org.koitharu.kotatsu.picker.ui.manga

import org.koitharu.kotatsu.list.ui.model.ListHeader
import org.koitharu.kotatsu.list.ui.model.ListModel
import org.koitharu.kotatsu.list.ui.model.MangaListModel

sealed interface PickerRow {

	val key: String

	data class Header(override val key: String, val header: ListHeader) : PickerRow

	data class Item(override val key: String, val model: MangaListModel) : PickerRow
}

/**
 * The same manga can be in the history and in several categories, and is shown in each of them.
 * The library screen's rows drop such repeats, which would leave categories with a bare header.
 */
fun List<ListModel>.toPickerRows(): List<PickerRow> {
	val result = ArrayList<PickerRow>(size)
	// Repeated keys crash lazy layouts
	val seenKeys = HashSet<String>(size)
	var section = 0
	for (model in this) {
		when (model) {
			is ListHeader -> result += PickerRow.Header("header${++section}", model)
			is MangaListModel -> {
				val key = "$section/${model.id}"
				if (seenKeys.add(key)) {
					result += PickerRow.Item(key, model)
				}
			}
		}
	}
	return result
}
