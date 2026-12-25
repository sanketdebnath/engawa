package io.github.sanketdebnath.engawa.history.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.DialogAction
import io.github.sanketdebnath.engawa.core.ui.compose.DialogChoices
import io.github.sanketdebnath.engawa.core.ui.compose.showDialog
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Asks how much of the history to clear. */
fun Context.confirmClearHistory(viewModel: HistoryListViewModel) {
	var selection by mutableIntStateOf(1)
	val options = listOf(
		getString(R.string.last_2_hours),
		getString(R.string.today),
		getString(R.string.not_in_favorites),
		getString(R.string.clear_all_history),
	)
	showDialog(
		title = getString(R.string.clear_history),
		actions = listOf(
			DialogAction(getString(android.R.string.cancel)),
			DialogAction(getString(R.string.clear), isPrimary = true) {
				when (selection) {
					0 -> viewModel.clearHistory(Instant.now().minus(2, ChronoUnit.HOURS))
					1 -> viewModel.clearHistory(LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant())
					2 -> viewModel.removeNotFavorite()
					3 -> viewModel.clearHistory(null)
				}
			},
		),
	) {
		DialogChoices(options, selection) { selection = it }
	}
}
