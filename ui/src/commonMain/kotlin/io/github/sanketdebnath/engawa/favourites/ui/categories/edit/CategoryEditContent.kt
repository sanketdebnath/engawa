package io.github.sanketdebnath.engawa.favourites.ui.categories.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.model.titleRes
import io.github.sanketdebnath.engawa.core.ui.compose.ChoiceChip
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.OnEvent
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.compose.SegmentedRow
import io.github.sanketdebnath.engawa.core.ui.compose.SwitchRow
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.ui.compose.errorText
import io.github.sanketdebnath.engawa.favourites.domain.model.Cover
import io.github.sanketdebnath.engawa.favourites.ui.categories.CoverFan
import io.github.sanketdebnath.engawa.list.domain.ListSortOrder
import io.github.sanketdebnath.engawa.settings.sources.catalog.ConfirmDialog
import io.github.sanketdebnath.engawa.ui.resources.categories_delete_confirm
import io.github.sanketdebnath.engawa.ui.resources.category_more_orders
import io.github.sanketdebnath.engawa.ui.resources.category_order
import io.github.sanketdebnath.engawa.ui.resources.category_order_new
import io.github.sanketdebnath.engawa.ui.resources.check_for_new_chapters
import io.github.sanketdebnath.engawa.ui.resources.delete
import io.github.sanketdebnath.engawa.ui.resources.name
import io.github.sanketdebnath.engawa.ui.resources.remove
import io.github.sanketdebnath.engawa.ui.resources.remove_category
import io.github.sanketdebnath.engawa.ui.resources.save
import io.github.sanketdebnath.engawa.ui.resources.show_on_shelf
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import io.github.sanketdebnath.engawa.ui.resources.Res as R

private const val MAX_NAME_LENGTH = 120
private const val COVER_RATIO = 80f / 115f
private const val JOINED_MAX_FONT_SCALE = 1.3f

/** The orders offered at once. The others are behind a button, or open when one of them is chosen. */
private val MainOrders = listOf(
	ListSortOrder.LAST_READ,
	ListSortOrder.ALPHABETIC,
	ListSortOrder.NEW_CHAPTERS,
	ListSortOrder.PROGRESS,
)
private val AllOrders = ListSortOrder.FAVORITES.sortedBy { it.ordinal }

/**
 * Everything about one category below its title.
 *
 * @param onDone called when it is saved or deleted
 * @param buttonsModifier keeps the buttons away from the edge and the keyboard
 */
@Composable
fun CategoryEditContent(
	viewModel: FavouritesCategoryEditViewModel,
	sidePadding: Dp,
	onDone: () -> Unit,
	modifier: Modifier = Modifier,
	buttonsModifier: Modifier = Modifier,
) {
	val category by viewModel.category.collectAsState()
	val covers by viewModel.covers.collectAsState()
	val isTrackerAvailable by viewModel.isTrackerEnabled.collectAsState()
	val isLoading by viewModel.isLoading.collectAsState()
	var error by remember { mutableStateOf<Throwable?>(null) }
	var name by rememberSaveable { mutableStateOf<String?>(null) }
	var sortOrder by rememberSaveable { mutableStateOf<ListSortOrder?>(null) }
	var isTracked by rememberSaveable { mutableStateOf<Boolean?>(null) }
	var isOnShelf by rememberSaveable { mutableStateOf<Boolean?>(null) }
	var isDeleteAsked by rememberSaveable { mutableStateOf(false) }
	val form = categoryForm(category, name, sortOrder, isTracked, isOnShelf)
	val focus = LocalFocusManager.current
	LaunchedEffect(isLoading) { if (isLoading) error = null }
	OnEvent(viewModel.onError) { error = it }
	OnEvent(viewModel.onSaved) { onDone() }

	Column(modifier) {
		Column(
			modifier = Modifier
				.weight(1f)
				.verticalScroll(rememberScrollState())
				.padding(PaddingValues(horizontal = sidePadding, vertical = 8.dp)),
			verticalArrangement = Arrangement.spacedBy(20.dp),
		) {
			if (covers.isNotEmpty()) {
				FanCard(covers)
			}
			Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
				Text(stringResource(R.string.name), style = MaterialTheme.typography.labelLarge)
				TextField(
					value = form.name,
					onValueChange = { name = it.take(MAX_NAME_LENGTH) },
					modifier = Modifier.fillMaxWidth(),
					enabled = !isLoading,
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
			}
			OrderChoice(selected = form.sortOrder, onClick = { if (!isLoading) sortOrder = it })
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
			error?.let {
				Text(
					errorText(it),
					style = MaterialTheme.typography.bodyLarge,
					color = MaterialTheme.colorScheme.error,
				)
			}
		}
		Row(
			modifier = buttonsModifier.padding(horizontal = sidePadding, vertical = 12.dp),
			horizontalArrangement = Arrangement.spacedBy(6.dp),
		) {
			if (category != null) {
				TonalButton(
					title = stringResource(R.string.delete),
					onClick = { isDeleteAsked = true },
					modifier = Modifier
						.widthIn(min = 96.dp)
						.heightIn(min = 64.dp),
					isEnabled = !isLoading,
				)
			}
			PrimaryButton(
				title = stringResource(R.string.save),
				onClick = { viewModel.save(form) },
				modifier = Modifier.weight(1f),
				isEnabled = !isLoading && form.isValid,
			)
		}
	}
	if (isDeleteAsked) {
		ConfirmDialog(
			title = stringResource(R.string.remove_category),
			text = stringResource(R.string.categories_delete_confirm),
			action = stringResource(R.string.remove),
			onConfirm = {
				isDeleteAsked = false
				viewModel.delete()
			},
			onDismiss = { isDeleteAsked = false },
		)
	}
}

/** The first covers of the category, cut off by the edge of their card. */
@Composable
private fun FanCard(covers: List<Cover>) {
	Surface(
		modifier = Modifier
			.fillMaxWidth()
			.height(150.dp),
		shape = RoundedCornerShape(32.dp),
		color = MaterialTheme.colorScheme.surfaceContainerHigh,
	) {
		Box(Modifier.padding(top = 24.dp), contentAlignment = Alignment.TopCenter) {
			CoverFan(covers, 96.dp, COVER_RATIO, sideDrop = 12.dp, cornerRadius = 16.dp)
		}
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OrderChoice(selected: ListSortOrder, onClick: (ListSortOrder) -> Unit) {
	var isExpanded by rememberSaveable { mutableStateOf(false) }
	val others = AllOrders.filterNot { it in MainOrders }
	val isAllShown = isExpanded || selected in others
	val isJoined = LocalDensity.current.fontScale <= JOINED_MAX_FONT_SCALE
	Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
		SectionTitle(stringResource(R.string.category_order))
		if (isJoined) {
			SegmentedRow(
				items = MainOrders,
				isSelected = { it == selected },
				nameOf = { stringResource(shortNameOf(it)) },
				onClick = onClick,
			)
		}
		FlowRow(
			horizontalArrangement = Arrangement.spacedBy(6.dp),
			verticalArrangement = Arrangement.spacedBy(6.dp),
		) {
			// At large font the joined row would cut names off, so its orders join the chips
			val chips = when {
				!isJoined -> AllOrders
				isAllShown -> others
				else -> emptyList()
			}
			for (order in chips) {
				ChoiceChip(
					title = stringResource(order.titleRes),
					isSelected = order == selected,
					onClick = { onClick(order) },
				)
			}
			if (isJoined && !isAllShown) {
				ChoiceChip(
					title = stringResource(R.string.category_more_orders),
					isSelected = null,
					onClick = { isExpanded = true },
				)
			}
		}
	}
}

private fun shortNameOf(order: ListSortOrder): StringResource = if (order == ListSortOrder.NEW_CHAPTERS) {
	R.string.category_order_new
} else {
	order.titleRes
}
