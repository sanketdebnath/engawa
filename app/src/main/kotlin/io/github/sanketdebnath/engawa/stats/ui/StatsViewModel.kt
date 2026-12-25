package io.github.sanketdebnath.engawa.stats.ui

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.plus
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.FavouriteCategory
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.observeAsStateFlow
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.core.ui.util.ReversibleAction
import io.github.sanketdebnath.engawa.core.util.ext.MutableEventFlow
import io.github.sanketdebnath.engawa.core.util.ext.call
import io.github.sanketdebnath.engawa.favourites.domain.FavouritesRepository
import io.github.sanketdebnath.engawa.stats.data.StatsRepository
import io.github.sanketdebnath.engawa.stats.domain.StatsPeriod
import io.github.sanketdebnath.engawa.stats.domain.StatsRecord
import javax.inject.Inject

private const val CHART_DAYS = 7

data class StatsData(
	val records: List<StatsRecord> = emptyList(),
	/** Empty when the chosen period is longer than the week the chart shows. */
	val days: List<Long> = emptyList(),
	/** False while nothing has ever been counted. */
	val hasStats: Boolean = false,
)

@HiltViewModel
class StatsViewModel @Inject constructor(
	private val repository: StatsRepository,
	private val settings: AppSettings,
	favouritesRepository: FavouritesRepository,
) : BaseViewModel() {

	val period = MutableStateFlow(StatsPeriod.WEEK)
	val onActionDone = MutableEventFlow<ReversibleAction>()
	val selectedCategories = MutableStateFlow<Set<Long>>(emptySet())
	val favoriteCategories = favouritesRepository.observeCategories()
		.take(1)

	val isStatsEnabled = settings.observeAsStateFlow(
		scope = viewModelScope + Dispatchers.Default,
		key = AppSettings.KEY_STATS_ENABLED,
		valueProducer = { isStatsEnabled },
	)

	/** Null until the first load is done. */
	val stats = MutableStateFlow<StatsData?>(null)

	init {
		launchJob(Dispatchers.Default) {
			combine<StatsPeriod, Set<Long>, Pair<StatsPeriod, Set<Long>>>(
				period,
				selectedCategories,
				::Pair,
			).collectLatest { (period, categories) ->
				stats.value = withLoading { load(period, categories) }
			}
		}
	}

	fun setCategoryChecked(category: FavouriteCategory, checked: Boolean) {
		val snapshot = selectedCategories.value.toMutableSet()
		if (checked) {
			snapshot.add(category.id)
		} else {
			snapshot.remove(category.id)
		}
		selectedCategories.value = snapshot
	}

	fun enableStats() {
		settings.isStatsEnabled = true
	}

	fun clearStats() {
		launchLoadingJob(Dispatchers.Default) {
			repository.clearStats()
			stats.value = StatsData()
			onActionDone.call(ReversibleAction(R.string.stats_cleared, null))
		}
	}

	private suspend fun load(period: StatsPeriod, categories: Set<Long>): StatsData {
		val days = if (period.days <= CHART_DAYS) {
			repository.getDailyReadingTime(CHART_DAYS, categories)
		} else {
			emptyList()
		}
		return StatsData(
			records = repository.getReadingStats(period, categories),
			days = days,
			hasStats = repository.hasStats(),
		)
	}
}
