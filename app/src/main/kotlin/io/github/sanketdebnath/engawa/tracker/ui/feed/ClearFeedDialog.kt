package io.github.sanketdebnath.engawa.tracker.ui.feed

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.DialogAction
import io.github.sanketdebnath.engawa.core.ui.compose.DialogSwitch
import io.github.sanketdebnath.engawa.core.ui.compose.showDialog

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
