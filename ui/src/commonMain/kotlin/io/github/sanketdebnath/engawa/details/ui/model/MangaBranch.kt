package io.github.sanketdebnath.engawa.details.ui.model

import io.github.sanketdebnath.engawa.list.ui.model.ListModel

data class MangaBranch(
	val name: String?,
	val count: Int,
	val isSelected: Boolean,
	val isCurrent: Boolean,
) : ListModel {

	override fun toString(): String {
		return "$name: $count"
	}
}
