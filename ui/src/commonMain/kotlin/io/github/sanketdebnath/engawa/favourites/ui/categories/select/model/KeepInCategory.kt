package io.github.sanketdebnath.engawa.favourites.ui.categories.select.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.state.ToggleableState
import io.github.sanketdebnath.engawa.core.model.FavouriteCategory
import io.github.sanketdebnath.engawa.favourites.domain.model.Cover

/** @param covers one for each manga in the category */
@Immutable
data class KeepInCategory(
	val category: FavouriteCategory,
	val covers: List<Cover>,
	val state: ToggleableState,
	val isTracked: Boolean,
)

/** How many of the chosen manga are in a category: none, some or all of them. */
fun membershipOf(includedCount: Int, totalCount: Int): ToggleableState = when {
	includedCount == 0 -> ToggleableState.Off
	includedCount >= totalCount -> ToggleableState.On
	else -> ToggleableState.Indeterminate
}
