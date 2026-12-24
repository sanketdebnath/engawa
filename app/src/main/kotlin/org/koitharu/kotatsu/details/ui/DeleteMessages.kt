package org.koitharu.kotatsu.details.ui

import android.content.Context
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.ui.compose.DialogAction
import org.koitharu.kotatsu.core.ui.compose.showDialog
import org.koitharu.kotatsu.core.util.FileSize
import org.koitharu.kotatsu.core.util.ext.getQuantityStringSafe

/** @param freed null when the size cannot be told */
fun Context.askToDeleteChapters(count: Int, isLocal: Boolean, freed: Long?, delete: DialogAction) {
	val message = when {
		freed == null -> getString(if (isLocal) R.string.sheet_delete_forever else R.string.sheet_delete_hint)
		isLocal -> getString(R.string.delete_frees_forever, FileSize.BYTES.format(this, freed))
		else -> getString(R.string.delete_frees_chapters, FileSize.BYTES.format(this, freed))
	}
	showDialog(
		title = resources.getQuantityStringSafe(R.plurals.sheet_delete_chapters, count, count),
		message = message,
		actions = listOf(DialogAction(getString(android.R.string.cancel)), delete),
	)
}

fun Context.deleteMangaMessage(title: String, freed: Long?): String {
	val question = getString(R.string.text_delete_local_manga, title)
	return if (freed == null) {
		question
	} else {
		question + "\n\n" + getString(R.string.delete_frees, FileSize.BYTES.format(this, freed))
	}
}
