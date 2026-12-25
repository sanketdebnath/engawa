package io.github.sanketdebnath.engawa.favourites.ui.categories.edit

import io.github.sanketdebnath.engawa.core.model.FavouriteCategory
import io.github.sanketdebnath.engawa.list.domain.ListSortOrder

internal data class CategoryForm(
	val name: String,
	val sortOrder: ListSortOrder,
	val isTrackerEnabled: Boolean,
	val isVisibleOnShelf: Boolean,
) {

	val isValid: Boolean
		get() = name.isNotBlank()
}

/**
 * What the reader changed wins over the stored category, which may arrive after the screen is shown.
 *
 * @param category null for a new one, which is tracked and shown from the start
 */
internal fun categoryForm(
	category: FavouriteCategory?,
	name: String?,
	sortOrder: ListSortOrder?,
	isTrackerEnabled: Boolean?,
	isVisibleOnShelf: Boolean?,
) = CategoryForm(
	name = name ?: category?.title.orEmpty(),
	sortOrder = sortOrder ?: category?.order ?: ListSortOrder.NEWEST,
	isTrackerEnabled = isTrackerEnabled ?: (category?.isTrackingEnabled != false),
	isVisibleOnShelf = isVisibleOnShelf ?: (category?.isVisibleInLibrary != false),
)
