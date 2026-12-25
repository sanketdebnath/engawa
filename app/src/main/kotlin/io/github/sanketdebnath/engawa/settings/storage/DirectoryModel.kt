package io.github.sanketdebnath.engawa.settings.storage

import androidx.annotation.StringRes
import io.github.sanketdebnath.engawa.list.ui.ListModelDiffCallback
import io.github.sanketdebnath.engawa.list.ui.model.ListModel
import java.io.File

data class DirectoryModel(
	val title: String?,
	@StringRes val titleRes: Int,
	val file: File?,
	val isRemovable: Boolean,
	val isChecked: Boolean,
	val isAvailable: Boolean,
	val available: Long = 0,
	/** The size of the whole storage, or 0 when it is not known. */
	val total: Long = 0,
	/** The path of the app's own folder says nothing to a reader, a picked one tells two apart. */
	val isAppPrivate: Boolean = false,
) : ListModel {

	override fun areItemsTheSame(other: ListModel): Boolean {
		return other is DirectoryModel && other.file == file && other.title == title && other.titleRes == titleRes
	}

	override fun getChangePayload(previousState: ListModel): Any? {
		return if (previousState is DirectoryModel && previousState.isChecked != isChecked) {
			ListModelDiffCallback.PAYLOAD_CHECKED_CHANGED
		} else {
			super.getChangePayload(previousState)
		}
	}
}
