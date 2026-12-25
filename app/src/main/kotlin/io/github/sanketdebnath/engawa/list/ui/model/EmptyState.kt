package io.github.sanketdebnath.engawa.list.ui.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

data class EmptyState(
	@StringRes val textPrimary: Int,
	@StringRes val textSecondary: Int,
	@StringRes val actionStringRes: Int,
	// Zero draws a magnifier, which fits a filter or search that matched nothing
	@DrawableRes val icon: Int = 0,
) : ListModel {

	override fun areItemsTheSame(other: ListModel): Boolean {
		return other is EmptyState
	}
}
