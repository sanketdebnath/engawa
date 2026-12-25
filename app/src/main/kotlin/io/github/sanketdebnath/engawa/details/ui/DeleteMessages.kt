package io.github.sanketdebnath.engawa.details.ui

import android.content.Context
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.DialogAction
import io.github.sanketdebnath.engawa.core.ui.compose.showDialog
import io.github.sanketdebnath.engawa.core.util.FileSize
import io.github.sanketdebnath.engawa.core.util.ext.getQuantityStringSafe

/**
 * @param isLocal no source has the chapters, so they cannot be downloaded again
 * @param freed null when the size cannot be told
 */
fun Context.askToDeleteChapters(count: Int, isLocal: Boolean, freed: Long?, delete: DialogAction) = askToDelete(
	title = resources.getQuantityStringSafe(R.plurals.sheet_delete_chapters, count, count),
	isLocal = isLocal,
	freed = freed,
	delete = delete,
)

/** For everything that is saved of a manga. See [askToDeleteChapters]. */
fun Context.askToDeleteManga(name: String, isLocal: Boolean, freed: Long?, delete: DialogAction) = askToDelete(
	title = getString(R.string.text_delete_local_manga, name),
	isLocal = isLocal,
	freed = freed,
	delete = delete,
)

private fun Context.askToDelete(title: String, isLocal: Boolean, freed: Long?, delete: DialogAction) = showDialog(
	title = title,
	message = when {
		freed == null -> getString(if (isLocal) R.string.sheet_delete_forever else R.string.sheet_delete_hint)
		isLocal -> getString(R.string.delete_frees_forever, FileSize.BYTES.format(this, freed))
		else -> getString(R.string.delete_frees_chapters, FileSize.BYTES.format(this, freed))
	},
	actions = listOf(DialogAction(getString(android.R.string.cancel)), delete),
)
