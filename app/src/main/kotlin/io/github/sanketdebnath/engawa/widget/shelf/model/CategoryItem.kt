package io.github.sanketdebnath.engawa.widget.shelf.model

import io.github.sanketdebnath.engawa.list.ui.model.ListModel

data class CategoryItem(
	val id: Long,
	val name: String?,
	val isSelected: Boolean
) : ListModel
