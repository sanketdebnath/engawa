package io.github.sanketdebnath.engawa.stats.ui

import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.core.exceptions.resolve.SnackbarErrorObserver
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeActivity
import io.github.sanketdebnath.engawa.core.ui.util.ReversibleAction
import io.github.sanketdebnath.engawa.core.ui.util.ReversibleActionObserver
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import org.koitharu.kotatsu.parsers.model.Manga
import io.github.sanketdebnath.engawa.stats.domain.StatsPeriod
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.stats_cleared

@AndroidEntryPoint
class StatsActivity : ComposeActivity(), StatsListener {

	private val viewModel: StatsHiltViewModel by viewModels()

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setScreen {
			val stats by viewModel.stats.collectAsStateWithLifecycle()
			val period by viewModel.period.collectAsStateWithLifecycle()
			val categories by viewModel.favoriteCategories.collectAsStateWithLifecycle(emptyList())
			val selected by viewModel.selectedCategories.collectAsStateWithLifecycle()
			val isLoading by viewModel.isLoading.collectAsStateWithLifecycle(false)
			val isEnabled by viewModel.isStatsEnabled.collectAsStateWithLifecycle()
			StatsScreen(StatsState(stats, period, categories, selected, isLoading, isEnabled), this)
		}
		viewModel.onError.observeEvent(this, SnackbarErrorObserver(snackbarHost, null))
		viewModel.onCleared.observeEvent(this) {
			ReversibleActionObserver(snackbarHost).emit(ReversibleAction(Res.string.stats_cleared, null))
		}
	}

	override fun onBack() = onBackPressedDispatcher.onBackPressed()

	override fun onPeriodClick(period: StatsPeriod) {
		viewModel.period.value = period
	}

	override fun onCategoryClick(id: Long, isChecked: Boolean) = viewModel.setCategoryChecked(id, isChecked)

	override fun onMangaClick(manga: Manga) = router.showStatisticSheet(manga)

	override fun onClearClick() = viewModel.clearStats()

	override fun onEnableClick() = viewModel.enableStats()
}
