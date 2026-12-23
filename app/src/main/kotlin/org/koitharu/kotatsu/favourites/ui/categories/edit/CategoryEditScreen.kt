package org.koitharu.kotatsu.favourites.ui.categories.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.model.FavouriteCategory
import org.koitharu.kotatsu.core.ui.compose.ChoiceChip
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.PrimaryButton
import org.koitharu.kotatsu.core.ui.compose.SectionTitle
import org.koitharu.kotatsu.core.ui.compose.SwitchRow
import org.koitharu.kotatsu.list.domain.ListSortOrder
import org.koitharu.kotatsu.settings.sources.catalog.SourceScreen

private const val MAX_NAME_LENGTH = 120

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CategoryEditScreen(
	category: FavouriteCategory?,
	sortOrders: List<ListSortOrder>,
	isTrackerAvailable: Boolean,
	isLoading: Boolean,
	error: String?,
	onBack: () -> Unit,
	onSave: (CategoryForm) -> Unit,
) {
	var name by rememberSaveable { mutableStateOf<String?>(null) }
	var sortOrder by rememberSaveable { mutableStateOf<ListSortOrder?>(null) }
	var isTracked by rememberSaveable { mutableStateOf<Boolean?>(null) }
	var isOnShelf by rememberSaveable { mutableStateOf<Boolean?>(null) }
	val form = categoryForm(category, name, sortOrder, isTracked, isOnShelf)
	val focus = LocalFocusManager.current

	SourceScreen(
		title = stringResource(if (category == null) R.string.create_category else R.string.edit_category),
		onBack = onBack,
	) {
		Column(
			modifier = Modifier
				.weight(1f)
				.verticalScroll(rememberScrollState())
				.padding(horizontal = 20.dp, vertical = 8.dp),
			verticalArrangement = Arrangement.spacedBy(20.dp),
		) {
			TextField(
				value = form.name,
				onValueChange = { name = it.take(MAX_NAME_LENGTH) },
				modifier = Modifier.fillMaxWidth(),
				enabled = !isLoading,
				label = { Text(stringResource(R.string.name)) },
				singleLine = true,
				keyboardOptions = KeyboardOptions(
					capitalization = KeyboardCapitalization.Sentences,
					imeAction = ImeAction.Done,
				),
				keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
				shape = RoundedCornerShape(18.dp),
				colors = TextFieldDefaults.colors(
					focusedIndicatorColor = Color.Transparent,
					unfocusedIndicatorColor = Color.Transparent,
					disabledIndicatorColor = Color.Transparent,
				),
			)
			Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
				SectionTitle(stringResource(R.string.sort_order))
				FlowRow(
					horizontalArrangement = Arrangement.spacedBy(6.dp),
					verticalArrangement = Arrangement.spacedBy(6.dp),
				) {
					for (order in sortOrders) {
						ChoiceChip(
							title = stringResource(order.titleResId),
							isSelected = order == form.sortOrder,
							onClick = { if (!isLoading) sortOrder = order },
						)
					}
				}
			}
			Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
				val count = if (isTrackerAvailable) 2 else 1
				if (isTrackerAvailable) {
					SwitchRow(
						title = stringResource(R.string.check_for_new_chapters),
						isChecked = form.isTrackerEnabled,
						corners = Corners.column(0, count, 26.dp),
						onChange = { isTracked = it },
						isEnabled = !isLoading,
					)
				}
				SwitchRow(
					title = stringResource(R.string.show_on_shelf),
					isChecked = form.isVisibleOnShelf,
					corners = Corners.column(count - 1, count, 26.dp),
					onChange = { isOnShelf = it },
					isEnabled = !isLoading,
				)
			}
			if (error != null) {
				Text(error, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
			}
		}
		// Includes the keyboard, so that it never covers the button
		Box(
			Modifier
				.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
				.padding(horizontal = 20.dp, vertical = 12.dp),
		) {
			PrimaryButton(
				title = stringResource(R.string.save),
				onClick = { onSave(form) },
				modifier = Modifier.fillMaxWidth(),
				isEnabled = !isLoading && form.isValid,
			)
		}
	}
}
