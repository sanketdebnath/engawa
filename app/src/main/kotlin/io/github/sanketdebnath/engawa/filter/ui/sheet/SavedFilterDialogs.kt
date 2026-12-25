package io.github.sanketdebnath.engawa.filter.ui.sheet

import android.content.Context
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.ChoiceChip
import io.github.sanketdebnath.engawa.core.ui.compose.DialogAction
import io.github.sanketdebnath.engawa.core.ui.compose.showDialog
import io.github.sanketdebnath.engawa.core.util.AlphanumComparator
import io.github.sanketdebnath.engawa.filter.data.PersistableFilter
import io.github.sanketdebnath.engawa.filter.data.PersistableFilter.Companion.MAX_TITLE_LENGTH
import io.github.sanketdebnath.engawa.filter.ui.FilterCoordinator
import io.github.sanketdebnath.engawa.settings.protect.FormField
import java.util.TreeSet

/** Asks for the names of saved filters. */
class SavedFilterDialogs(
	private val context: Context,
	private val filter: FilterCoordinator,
) {

	fun save(name: String = "") {
		val existingNames = existingNames()
		askName(R.string.save_filter, name, existingNames.toList()) { text ->
			if (text.isEmpty()) {
				showInvalidName()
				save()
			} else if (text in existingNames) {
				confirmOverwrite(text)
			} else {
				filter.saveCurrentFilter(text)
			}
		}
	}

	fun rename(preset: PersistableFilter) {
		// An exact comparison, so that a name can be changed to the same one in other letters
		val existingNames = existingNames().toSet()
		askName(R.string.rename, preset.name) { text ->
			if (text.isEmpty() || text in existingNames) {
				showInvalidName()
			} else {
				filter.renameSavedFilter(preset.id, text)
			}
		}
	}

	/** @param suggestions names that can be picked instead of typing one */
	private fun askName(
		@StringRes title: Int,
		initialName: String,
		suggestions: List<String> = emptyList(),
		onSave: (String) -> Unit,
	) {
		var name by mutableStateOf(initialName.take(MAX_TITLE_LENGTH))
		context.showDialog(
			title = context.getString(title),
			actions = listOf(
				DialogAction(context.getString(android.R.string.cancel)),
				DialogAction(context.getString(R.string.save), isPrimary = true) { onSave(name.trim()) },
			),
		) {
			FormField(
				label = stringResource(R.string.enter_name),
				value = name,
				onValueChange = { name = it.take(MAX_TITLE_LENGTH) },
				capitalization = KeyboardCapitalization.Sentences,
				containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
			)
			if (suggestions.isNotEmpty()) {
				FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
					suggestions.forEach { entry ->
						ChoiceChip(title = entry, isSelected = name == entry, onClick = { name = entry })
					}
				}
			}
		}
	}

	private fun confirmOverwrite(name: String) {
		context.showDialog(
			title = context.getString(R.string.save_filter),
			message = context.getString(R.string.filter_overwrite_confirm, name),
			actions = listOf(
				DialogAction(context.getString(android.R.string.cancel)) { save(name) },
				DialogAction(context.getString(R.string.overwrite), isPrimary = true) { filter.saveCurrentFilter(name) },
			),
		)
	}

	private fun existingNames() = filter.savedFilters.value.availableItems
		.mapTo(TreeSet(AlphanumComparator()), PersistableFilter::name)

	private fun showInvalidName() {
		Toast.makeText(context, R.string.invalid_value_message, Toast.LENGTH_SHORT).show()
	}
}
