package io.github.sanketdebnath.engawa.core.model

import io.github.sanketdebnath.engawa.list.domain.ListSortOrder
import io.github.sanketdebnath.engawa.list.ui.model.ListModel
import java.time.Instant

data class FavouriteCategory(
	val id: Long,
	val title: String,
	val sortKey: Int,
	val order: ListSortOrder,
	val createdAt: Instant,
	val isTrackingEnabled: Boolean,
	val isVisibleInLibrary: Boolean,
) : ListModel
