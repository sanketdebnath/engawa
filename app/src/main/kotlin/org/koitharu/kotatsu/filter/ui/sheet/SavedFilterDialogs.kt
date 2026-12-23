package org.koitharu.kotatsu.filter.ui.sheet

import android.content.Context
import android.text.InputFilter
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.ui.dialog.buildAlertDialog
import org.koitharu.kotatsu.core.ui.dialog.setEditText
import org.koitharu.kotatsu.core.util.AlphanumComparator
import org.koitharu.kotatsu.filter.data.PersistableFilter
import org.koitharu.kotatsu.filter.data.PersistableFilter.Companion.MAX_TITLE_LENGTH
import org.koitharu.kotatsu.filter.ui.FilterCoordinator
import java.util.TreeSet

private const val NAME_INPUT_TYPE = EditorInfo.TYPE_CLASS_TEXT or EditorInfo.TYPE_TEXT_FLAG_CAP_SENTENCES

/** Asks for the names of saved filters. */
class SavedFilterDialogs(
	private val context: Context,
	private val filter: FilterCoordinator,
) {

	fun save(name: String = "") {
		val existingNames = existingNames()
		buildAlertDialog(context) {
			val input = setEditText(entries = existingNames.toList(), inputType = NAME_INPUT_TYPE, singleLine = true)
			input.setHint(R.string.enter_name)
			input.setText(name)
			input.filters += InputFilter.LengthFilter(MAX_TITLE_LENGTH)
			setTitle(R.string.save_filter)
			setPositiveButton(R.string.save) { _, _ ->
				val text = input.text?.toString()?.trim()
				if (text.isNullOrEmpty()) {
					showInvalidName()
					save()
				} else if (text in existingNames) {
					confirmOverwrite(text)
				} else {
					filter.saveCurrentFilter(text)
				}
			}
			setNegativeButton(android.R.string.cancel, null)
		}.show()
	}

	fun rename(preset: PersistableFilter) {
		// An exact comparison, so that a name can be changed to the same one in other letters
		val existingNames = existingNames().toSet()
		buildAlertDialog(context) {
			val input = setEditText(inputType = NAME_INPUT_TYPE, singleLine = true)
			input.filters += InputFilter.LengthFilter(MAX_TITLE_LENGTH)
			input.setHint(R.string.enter_name)
			input.setText(preset.name)
			setTitle(R.string.rename)
			setPositiveButton(R.string.save) { _, _ ->
				val text = input.text?.toString()?.trim()
				if (text.isNullOrEmpty() || text in existingNames) {
					showInvalidName()
				} else {
					filter.renameSavedFilter(preset.id, text)
				}
			}
			setNegativeButton(android.R.string.cancel, null)
		}.show()
	}

	private fun confirmOverwrite(name: String) {
		buildAlertDialog(context) {
			setTitle(R.string.save_filter)
			setMessage(context.getString(R.string.filter_overwrite_confirm, name))
			setPositiveButton(R.string.overwrite) { _, _ -> filter.saveCurrentFilter(name) }
			setNegativeButton(android.R.string.cancel) { _, _ -> save(name) }
		}.show()
	}

	private fun existingNames() = filter.savedFilters.value.availableItems
		.mapTo(TreeSet(AlphanumComparator()), PersistableFilter::name)

	private fun showInvalidName() {
		Toast.makeText(context, R.string.invalid_value_message, Toast.LENGTH_SHORT).show()
	}
}
