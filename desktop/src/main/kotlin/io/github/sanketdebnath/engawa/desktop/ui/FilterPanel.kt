package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.ui.compose.ChoiceChip
import io.github.sanketdebnath.engawa.core.ui.compose.DialogButton
import io.github.sanketdebnath.engawa.core.ui.compose.EngawaDialog
import io.github.sanketdebnath.engawa.core.ui.compose.cancelText
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.Page
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.name_taken
import io.github.sanketdebnath.engawa.filter.data.PersistableFilter
import io.github.sanketdebnath.engawa.filter.data.PersistableFilter.Companion.MAX_TITLE_LENGTH
import io.github.sanketdebnath.engawa.filter.ui.FilterCoordinator
import io.github.sanketdebnath.engawa.filter.ui.sheet.FilterSections
import io.github.sanketdebnath.engawa.ui.resources.browse_show_results
import io.github.sanketdebnath.engawa.ui.resources.enter_name
import io.github.sanketdebnath.engawa.ui.resources.filter
import io.github.sanketdebnath.engawa.ui.resources.filter_overwrite_confirm
import io.github.sanketdebnath.engawa.ui.resources.overwrite
import io.github.sanketdebnath.engawa.ui.resources.rename
import io.github.sanketdebnath.engawa.ui.resources.save
import io.github.sanketdebnath.engawa.ui.resources.save_filter
import org.jetbrains.compose.resources.stringResource
import io.github.sanketdebnath.engawa.ui.resources.Res as SharedRes

/** What the list is narrowed down to. Every change shows at once behind the panel. */
@Composable
fun BoxScope.FilterPanel(filter: FilterCoordinator, library: Library, state: WindowState) {
	val genres = screenViewModel(filter) { library.discovery.genresViewModel(filter) }
	val covers by genres.covers.collectAsState()
	val snapshot by remember(filter) { filter.observe() }.collectAsState(filter.snapshot())
	val saved by filter.savedFilters.collectAsState()
	var isSaving by remember { mutableStateOf(false) }
	var renamed by remember { mutableStateOf<PersistableFilter?>(null) }
	val close = { state.panel = null }
	SidePanel(stringResource(SharedRes.string.filter), close) {
		Column(
			Modifier
				.weight(1f)
				.verticalScroll(rememberScrollState())
				.padding(horizontal = PanelPadding),
			verticalArrangement = Arrangement.spacedBy(20.dp),
		) {
			FilterSections(
				filter = filter,
				selection = snapshot.listFilter,
				genreCovers = covers,
				onAllGenresClick = { state.openPage(Page.Genres(filter)) },
				onRenameClick = { renamed = it },
			)
		}
		Row(Modifier.padding(horizontal = PanelPadding), Arrangement.spacedBy(6.dp)) {
			if (snapshot.listFilter.isNotEmpty() && saved.selectedItems.isEmpty()) {
				TonalButton(stringResource(SharedRes.string.save), null, { isSaving = true }, Modifier.height(64.dp))
			}
			PrimaryButton(stringResource(SharedRes.string.browse_show_results), close, Modifier.weight(1f))
		}
	}
	val names = saved.availableItems.map { it.name }
	if (isSaving) {
		SaveFilterDialog(names, onDismiss = { isSaving = false }) { name ->
			isSaving = false
			filter.saveCurrentFilter(name)
		}
	}
	renamed?.let { preset ->
		NameDialog(
			title = stringResource(SharedRes.string.rename),
			action = stringResource(SharedRes.string.save),
			initialName = preset.name,
			// The same name in other letters is a new one
			problemOf = { if (it != preset.name && it in names) stringResource(Res.string.name_taken) else null },
			onDismiss = { renamed = null },
		) { name ->
			renamed = null
			filter.renameSavedFilter(preset.id, name)
		}
	}
}

@Composable
private fun SaveFilterDialog(names: List<String>, onDismiss: () -> Unit, onSave: (String) -> Unit) {
	var overwritten by remember { mutableStateOf<String?>(null) }
	val name = overwritten
	if (name == null) {
		NameDialog(
			title = stringResource(SharedRes.string.save_filter),
			action = stringResource(SharedRes.string.save),
			suggestions = names,
			onDismiss = onDismiss,
		) { if (it in names) overwritten = it else onSave(it) }
		return
	}
	val back = { overwritten = null }
	CloseOnEscape(back)
	EngawaDialog(
		title = stringResource(SharedRes.string.save_filter),
		onDismiss = back,
		buttons = {
			DialogButton(cancelText(), back)
			DialogButton(stringResource(SharedRes.string.overwrite), { onSave(name) }, isPrimary = true)
		},
	) {
		Text(stringResource(SharedRes.string.filter_overwrite_confirm, name), style = MaterialTheme.typography.bodyLarge)
	}
}

/**
 * Asks for a name of a saved filter.
 *
 * @param suggestions names that can be picked instead of typing one
 * @param problemOf says why a name cannot be used
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NameDialog(
	title: String,
	action: String,
	initialName: String = "",
	suggestions: List<String> = emptyList(),
	problemOf: @Composable (String) -> String? = { null },
	onDismiss: () -> Unit,
	onDone: (String) -> Unit,
) {
	var name by remember { mutableStateOf(initialName.take(MAX_TITLE_LENGTH)) }
	val focus = remember { FocusRequester() }
	LaunchedEffect(Unit) { focus.requestFocus() }
	CloseOnEscape(onDismiss)
	val entered = name.trim()
	val problem = problemOf(entered)
	val isUsable = entered.isNotEmpty() && problem == null
	EngawaDialog(
		title = title,
		onDismiss = onDismiss,
		buttons = {
			DialogButton(cancelText(), onDismiss)
			DialogButton(action, { onDone(entered) }, isPrimary = true, isEnabled = isUsable)
		},
	) {
		Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
			OutlinedTextField(
				value = name,
				onValueChange = { name = it.take(MAX_TITLE_LENGTH) },
				modifier = Modifier.focusRequester(focus),
				label = { Text(stringResource(SharedRes.string.enter_name)) },
				supportingText = problem?.let { { Text(it) } },
				isError = problem != null,
				keyboardActions = KeyboardActions { if (isUsable) onDone(entered) },
				singleLine = true,
				shape = RoundedCornerShape(18.dp),
			)
			if (suggestions.isNotEmpty()) {
				FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
					for (suggestion in suggestions) {
						ChoiceChip(suggestion, isSelected = name == suggestion, onClick = { name = suggestion })
					}
				}
			}
		}
	}
}
