package org.koitharu.kotatsu.stats.ui

import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.core.exceptions.resolve.SnackbarErrorObserver
import org.koitharu.kotatsu.core.model.FavouriteCategory
import org.koitharu.kotatsu.core.nav.router
import org.koitharu.kotatsu.core.ui.compose.ComposeActivity
import org.koitharu.kotatsu.core.ui.util.ReversibleActionObserver
import org.koitharu.kotatsu.core.util.ext.observeEvent
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.stats.domain.StatsPeriod

@AndroidEntryPoint
class StatsActivity : ComposeActivity(), StatsListener {

	private val viewModel: StatsViewModel by viewModels()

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
		viewModel.onActionDone.observeEvent(this, ReversibleActionObserver(snackbarHost))
	}

	override fun onBack() = onBackPressedDispatcher.onBackPressed()

	override fun onPeriodClick(period: StatsPeriod) {
		viewModel.period.value = period
	}

	override fun onCategoryClick(category: FavouriteCategory, isChecked: Boolean) =
		viewModel.setCategoryChecked(category, isChecked)

	override fun onMangaClick(manga: Manga) = router.showStatisticSheet(manga)

	override fun onClearClick() = viewModel.clearStats()

	override fun onEnableClick() = viewModel.enableStats()
}
