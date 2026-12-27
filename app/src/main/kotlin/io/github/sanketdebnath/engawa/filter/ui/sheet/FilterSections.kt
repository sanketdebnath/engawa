package io.github.sanketdebnath.engawa.filter.ui.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.titleRes
import io.github.sanketdebnath.engawa.core.ui.compose.ChoiceChip
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.compose.SegmentedRow
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.ui.compose.reachIntoMargins
import io.github.sanketdebnath.engawa.core.ui.model.titleRes
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayMessage
import io.github.sanketdebnath.engawa.favourites.domain.model.Cover
import io.github.sanketdebnath.engawa.filter.data.PersistableFilter
import io.github.sanketdebnath.engawa.filter.ui.FilterCoordinator
import io.github.sanketdebnath.engawa.filter.ui.GenreTile
import io.github.sanketdebnath.engawa.filter.ui.choiceOf
import io.github.sanketdebnath.engawa.filter.ui.chooseNext
import io.github.sanketdebnath.engawa.filter.ui.model.FilterProperty
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.MangaListFilter
import org.koitharu.kotatsu.parsers.model.SortOrder

private const val MAX_SEGMENTS = 4
private const val MAX_SEGMENT_FONT_SCALE = 1.3f

/** The orders that are offered first. The others are one step away, because some sources know more than ten. */
internal val UsualOrders =listOf(SortOrder.POPULARITY, SortOrder.UPDATED, SortOrder.NEWEST, SortOrder.RATING)

/** Every part of the filter that the source supports. The others are left out. */
@Composable
fun FilterSections(
	filter: FilterCoordinator,
	selection: MangaListFilter,
	genreCovers: Map<String, List<Cover>>,
	onAllGenresClick: () -> Unit,
	onRenameClick: (PersistableFilter) -> Unit,
) {
	val sortOrder by filter.sortOrder.collectAsStateWithLifecycle()
	val states by filter.states.collectAsStateWithLifecycle()
	val types by filter.contentTypes.collectAsStateWithLifecycle()
	val ratings by filter.contentRating.collectAsStateWithLifecycle()
	val demographics by filter.demographics.collectAsStateWithLifecycle()

	GenreSection(filter, selection, genreCovers, onAllGenresClick)
	OrderSection(sortOrder, onClick = filter::setSortOrder)
	ChoiceSection(
		title = stringResource(R.string.deck_status),
		property = states,
		nameOf = { stringResource(it.titleRes) },
		onClick = filter::toggleState,
	)
	ChoiceSection(
		title = stringResource(R.string.browse_kind),
		property = types,
		nameOf = { stringResource(it.titleRes) },
		onClick = filter::toggleContentType,
	)
	ChoiceSection(
		title = stringResource(R.string.rating),
		property = ratings,
		nameOf = { stringResource(it.titleRes) },
		onClick = filter::toggleContentRating,
	)
	YearSections(filter)
	ChoiceSection(
		title = stringResource(R.string.browse_made_for),
		property = demographics,
		nameOf = { stringResource(it.titleRes) },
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

/** The usual orders side by side, and the rest behind a button, because some sources know more than ten. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OrderSection(property: FilterProperty<SortOrder>, onClick: (SortOrder) -> Unit) {
	val usual = UsualOrders.filter { it in property.availableItems }
	val rest = property.availableItems - usual.toSet()
	if (usual.size < 2 || rest.isEmpty()) {
		ChoiceSection(
			title = stringResource(R.string.browse_order),
			property = property,
			nameOf = { stringResource(it.titleRes) },
			onClick = { order, _ -> onClick(order) },
		)
		return
	}
	var isExpanded by rememberSaveable { mutableStateOf(false) }
	FilterSection(stringResource(R.string.browse_order)) {
		SegmentedRow(
			items = usual,
			isSelected = { it in property.selectedItems },
			nameOf = { stringResource(it.titleRes) },
			onClick = onClick,
		)
		// An order chosen from the rest has to stay visible
		if (isExpanded || rest.any { it in property.selectedItems }) {
			FlowRow(
				horizontalArrangement = Arrangement.spacedBy(6.dp),
				verticalArrangement = Arrangement.spacedBy(6.dp),
			) {
				for (order in rest) {
					ChoiceChip(stringResource(order.titleRes), order in property.selectedItems, onClick = { onClick(order) })
				}
			}
		} else {
			TonalButton(stringResource(R.string.list_more_orders), { isExpanded = true })
		}
	}
}

@Composable
private fun GenreSection(
	filter: FilterCoordinator,
	selection: MangaListFilter,
	covers: Map<String, List<Cover>>,
	onAllGenresClick: () -> Unit,
) {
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

			else -> LazyRow(
				modifier = Modifier.reachIntoMargins(20.dp),
				contentPadding = PaddingValues(horizontal = 20.dp),
				horizontalArrangement = Arrangement.spacedBy(8.dp),
			) {
				items(genres) { genre ->
					GenreTile(
						genre = genre,
						choice = selection.choiceOf(genre),
						onClick = { filter.chooseNext(genre) },
						// Large letters need wider tiles, or long genre names break inside a word
						modifier = Modifier.width(164.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.8f)),
						covers = covers[genre.title.lowercase()].orEmpty(),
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
