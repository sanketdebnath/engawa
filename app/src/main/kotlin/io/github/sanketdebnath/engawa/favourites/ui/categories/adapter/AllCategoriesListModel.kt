package io.github.sanketdebnath.engawa.favourites.ui.categories.adapter

import io.github.sanketdebnath.engawa.favourites.domain.model.Cover
import io.github.sanketdebnath.engawa.list.ui.model.ListModel

data class AllCategoriesListModel(
	val mangaCount: Int,
	val covers: List<Cover>,
	val isVisible: Boolean,
) : ListModel {

	override fun areItemsTheSame(other: ListModel): Boolean {
		return other is AllCategoriesListModel
	}
}
