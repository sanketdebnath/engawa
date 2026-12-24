package org.koitharu.kotatsu.tracker.ui.feed

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.ui.compose.DialogAction
import org.koitharu.kotatsu.core.ui.compose.DialogSwitch
import org.koitharu.kotatsu.core.ui.compose.showDialog

fun Context.confirmClearFeed(viewModel: FeedViewModel) {
	var isClearingCounters by mutableStateOf(true)
	showDialog(
		title = getString(R.string.clear_updates_feed),
		message = getString(R.string.text_clear_updates_feed_prompt),
		actions = listOf(
			DialogAction(getString(android.R.string.cancel)),
			DialogAction(getString(R.string.clear), isPrimary = true) { viewModel.clearFeed(isClearingCounters) },
		),
	) {
		DialogSwitch(getString(R.string.clear_new_chapters_counters), isClearingCounters) { isClearingCounters = it }
	}
}
