package org.koitharu.kotatsu.filter.ui.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.model.titleResId
import org.koitharu.kotatsu.core.ui.compose.ChoiceChip
import org.koitharu.kotatsu.core.ui.compose.SectionTitle
import org.koitharu.kotatsu.core.ui.compose.SegmentedRow
import org.koitharu.kotatsu.core.ui.compose.TonalButton
import org.koitharu.kotatsu.core.ui.model.titleRes
import org.koitharu.kotatsu.core.util.ext.getDisplayMessage
import org.koitharu.kotatsu.filter.data.PersistableFilter
import org.koitharu.kotatsu.filter.ui.FilterCoordinator
import org.koitharu.kotatsu.filter.ui.GenreTile
import org.koitharu.kotatsu.filter.ui.choiceOf
import org.koitharu.kotatsu.filter.ui.chooseNext
import org.koitharu.kotatsu.filter.ui.model.FilterProperty
import org.koitharu.kotatsu.library.ui.LoadingMark
import org.koitharu.kotatsu.parsers.model.MangaListFilter

private const val MAX_SEGMENTS = 4
private const val MAX_SEGMENT_FONT_SCALE = 1.3f

/** Every part of the filter that the source supports. The others are left out. */
@Composable
fun FilterSections(
	filter: FilterCoordinator,
	selection: MangaListFilter,
	onAllGenresClick: () -> Unit,
	onRenameClick: (PersistableFilter) -> Unit,
) {
	val sortOrder by filter.sortOrder.collectAsStateWithLifecycle()
	val states by filter.states.collectAsStateWithLifecycle()
	val types by filter.contentTypes.collectAsStateWithLifecycle()
	val ratings by filter.contentRating.collectAsStateWithLifecycle()
	val demographics by filter.demographics.collectAsStateWithLifecycle()

	GenreSection(filter, selection, onAllGenresClick)
	ChoiceSection(
		title = stringResource(R.string.browse_order),
		property = sortOrder,
		nameOf = { stringResource(it.titleRes) },
		onClick = { order, _ -> filter.setSortOrder(order) },
	)
	ChoiceSection(
		title = stringResource(R.string.deck_status),
		property = states,
		nameOf = { stringResource(it.titleResId) },
		onClick = filter::toggleState,
	)
	ChoiceSection(
		title = stringResource(R.string.browse_kind),
		property = types,
		nameOf = { stringResource(it.titleResId) },
		onClick = filter::toggleContentType,
	)
	ChoiceSection(
		title = stringResource(R.string.rating),
		property = ratings,
		nameOf = { stringResource(it.titleResId) },
		onClick = filter::toggleContentRating,
	)
	YearSections(filter)
	ChoiceSection(
		title = stringResource(R.string.browse_made_for),
		property = demographics,
		nameOf = { stringResource(it.titleResId) },
		onClick = filter::toggleDemographic,
	)
	// All of these come from the source in one answer
	states.error?.let { error ->
		Text(
			text = stringResource(R.string.browse_filters_failed) + "\n" + error.getDisplayMessage(LocalResources.current),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
	}
	PickerRows(filter)
	SavedFilterSection(filter, onRenameClick)
	if (selection.isNotEmpty()) {
		TonalButton(
			title = stringResource(R.string.reset_filter),
			onClick = filter::reset,
			modifier = Modifier.fillMaxWidth(),
			icon = R.drawable.ic_clear_all,
		)
	}
}

@Composable
private fun GenreSection(filter: FilterCoordinator, selection: MangaListFilter, onAllGenresClick: () -> Unit) {
	val tags by filter.tags.collectAsStateWithLifecycle()
	if (tags.isEmptyAndSuccess() && !tags.isLoading) {
		return
	}
	val genres = remember(tags.availableItems, selection.tagsExclude) {
		(selection.tagsExclude.filterNot { it in tags.availableItems } + tags.availableItems).distinct()
	}
	FilterSection(
		stringResource(if (filter.capabilities.isMultipleTagsSupported) R.string.genres else R.string.genre),
	) {
		val error = tags.error
		when {
			tags.isLoading -> LoadingMark(
				Modifier
					.fillMaxWidth()
					.heightIn(min = 88.dp),
			)

			error != null -> Text(
				text = error.getDisplayMessage(LocalResources.current),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)

			else -> LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
				items(genres) { genre ->
					GenreTile(
						genre = genre,
						choice = selection.choiceOf(genre),
						onClick = { filter.chooseNext(genre) },
						modifier = Modifier.width(164.dp),
					)
				}
			}
		}
		if (filter.capabilities.isTagsExclusionSupported) {
			Text(
				text = stringResource(R.string.browse_genre_hint),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
		TonalButton(stringResource(R.string.browse_all_genres), onAllGenresClick, Modifier.fillMaxWidth())
	}
}

/** @param onClick gets the item and whether it should be selected from now on */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChoiceSection(
	title: String,
	property: FilterProperty<T>,
	nameOf: @Composable (T) -> String,
	onClick: (T, Boolean) -> Unit,
) {
	val items = property.availableItems
	if (items.isEmpty()) {
		return
	}
	FilterSection(title) {
		// Long or many names do not fit side by side
		if (items.size <= MAX_SEGMENTS && LocalDensity.current.fontScale <= MAX_SEGMENT_FONT_SCALE) {
			SegmentedRow(
				items = items,
				isSelected = { it in property.selectedItems },
				nameOf = nameOf,
				onClick = { onClick(it, it !in property.selectedItems) },
			)
		} else {
			FlowRow(
				horizontalArrangement = Arrangement.spacedBy(6.dp),
				verticalArrangement = Arrangement.spacedBy(6.dp),
			) {
				for (item in items) {
					val isSelected = item in property.selectedItems
					ChoiceChip(nameOf(item), isSelected, onClick = { onClick(item, !isSelected) })
				}
			}
		}
	}
}

@Composable
internal fun FilterSection(title: String, content: @Composable ColumnScope.() -> Unit) {
	Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
		SectionTitle(title)
		content()
	}
}
