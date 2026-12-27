package io.github.sanketdebnath.engawa.stats.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.settings.sources.catalog.ConfirmDialog
import io.github.sanketdebnath.engawa.settings.sources.catalog.SourceScreen
import io.github.sanketdebnath.engawa.stats.domain.StatsData
import io.github.sanketdebnath.engawa.stats.domain.StatsPeriod
import io.github.sanketdebnath.engawa.ui.resources.clear
import io.github.sanketdebnath.engawa.ui.resources.clear_stats
import io.github.sanketdebnath.engawa.ui.resources.clear_stats_confirm
import io.github.sanketdebnath.engawa.ui.resources.ic_delete_all
import io.github.sanketdebnath.engawa.ui.resources.stats_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.Manga
import io.github.sanketdebnath.engawa.ui.resources.Res as R

interface StatsListener {

	fun onBack()

	fun onPeriodClick(period: StatsPeriod)

	fun onCategoryClick(id: Long, isChecked: Boolean)

	fun onMangaClick(manga: Manga)

	fun onClearClick()

	fun onEnableClick()
}

data class StatsCategory(val id: Long, val title: String)

data class StatsState(
	val data: StatsData?,
	val period: StatsPeriod,
	val categories: List<StatsCategory>,
	val selectedCategories: Set<Long>,
	val isLoading: Boolean,
	val isEnabled: Boolean,
)

/** Reading time on phones and tablets. The desktop window has its own header above [StatsContent]. */
@Composable
fun StatsScreen(state: StatsState, listener: StatsListener) {
	var isConfirmShown by rememberSaveable { mutableStateOf(false) }
	SourceScreen(
		title = stringResource(R.string.stats_title),
		onBack = listener::onBack,
		actions = {
			HeaderButton(painterResource(R.drawable.ic_delete_all), stringResource(R.string.clear_stats)) {
				isConfirmShown = true
			}
		},
	) {
		// With nothing on screen yet, the list shows its own loading mark
		if (state.isLoading && !state.data?.records.isNullOrEmpty()) {
			LinearProgressIndicator(Modifier.fillMaxWidth())
		}
		StatsContent(state, listener)
	}
	if (isConfirmShown) {
		ClearStatsDialog(listener::onClearClick) { isConfirmShown = false }
	}
}

@Composable
fun ClearStatsDialog(onConfirm: () -> Unit, onClose: () -> Unit) = ConfirmDialog(
	title = stringResource(R.string.clear_stats),
	text = stringResource(R.string.clear_stats_confirm),
	action = stringResource(R.string.clear),
	onConfirm = {
		onClose()
		onConfirm()
	},
	onDismiss = onClose,
)
