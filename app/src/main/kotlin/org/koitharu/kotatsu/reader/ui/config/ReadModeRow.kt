package org.koitharu.kotatsu.reader.ui.config

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.prefs.ReaderMode
import org.koitharu.kotatsu.core.ui.compose.SegmentedRow

@get:StringRes
val ReaderMode.title: Int
	get() = when (this) {
		ReaderMode.STANDARD -> R.string.standard
		ReaderMode.REVERSED -> R.string.right_to_left
		ReaderMode.VERTICAL -> R.string.vertical
		ReaderMode.WEBTOON -> R.string.webtoon
	}

@get:DrawableRes
val ReaderMode.icon: Int
	get() = when (this) {
		ReaderMode.STANDARD -> R.drawable.ic_reader_ltr
		ReaderMode.REVERSED -> R.drawable.ic_reader_rtl
		ReaderMode.VERTICAL -> R.drawable.ic_reader_vertical
		ReaderMode.WEBTOON -> R.drawable.ic_script
	}

@Composable
fun ReadModeRow(selected: ReaderMode?, onSelect: (ReaderMode) -> Unit, modifier: Modifier = Modifier) {
	SegmentedRow(
		items = ReaderMode.entries,
		isSelected = { it == selected },
		// Lets "Right-to-left" wrap after a hyphen, and not in the middle of a word
		nameOf = { stringResource(it.title).replace("-", "-\u200B") },
		onClick = onSelect,
		modifier = modifier,
		iconOf = { it.icon },
	)
}
