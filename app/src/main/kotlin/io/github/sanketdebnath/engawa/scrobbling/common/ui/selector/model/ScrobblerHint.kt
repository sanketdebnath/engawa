package io.github.sanketdebnath.engawa.scrobbling.common.ui.selector.model

import androidx.annotation.StringRes
import io.github.sanketdebnath.engawa.list.ui.model.ListModel

data class ScrobblerHint(
	@StringRes val textPrimary: Int,
	@StringRes val textSecondary: Int,
	val error: Throwable?,
	@StringRes val actionStringRes: Int,
) : ListModel {

	override fun areItemsTheSame(other: ListModel): Boolean {
		return other is ScrobblerHint && other.textPrimary == textPrimary
	}
}
