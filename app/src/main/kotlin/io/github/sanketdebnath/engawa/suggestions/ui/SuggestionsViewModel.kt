package io.github.sanketdebnath.engawa.suggestions.ui

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.plus
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.observeAsFlow
import io.github.sanketdebnath.engawa.core.util.ext.onFirst
import io.github.sanketdebnath.engawa.list.domain.MangaListMapper
import io.github.sanketdebnath.engawa.list.domain.QuickFilterListener
import io.github.sanketdebnath.engawa.list.ui.MangaListViewModel
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.list.ui.model.LoadingState
import io.github.sanketdebnath.engawa.list.ui.model.toErrorState
import io.github.sanketdebnath.engawa.suggestions.domain.SuggestionRepository
import io.github.sanketdebnath.engawa.suggestions.domain.SuggestionsListQuickFilter
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.empty_suggestions_find
import io.github.sanketdebnath.engawa.ui.resources.empty_suggestions_hint
import io.github.sanketdebnath.engawa.ui.resources.empty_suggestions_off_hint
import io.github.sanketdebnath.engawa.ui.resources.empty_suggestions_off_title
import io.github.sanketdebnath.engawa.ui.resources.empty_suggestions_title
import io.github.sanketdebnath.engawa.ui.resources.empty_suggestions_turn_on
import io.github.sanketdebnath.engawa.ui.resources.ic_suggestion
import io.github.sanketdebnath.engawa.ui.resources.nothing_found
import io.github.sanketdebnath.engawa.ui.resources.reset_filter
import io.github.sanketdebnath.engawa.ui.resources.text_empty_holder_secondary_filtered
import javax.inject.Inject
import io.github.sanketdebnath.engawa.local.data.LocalStorageChanges
import io.github.sanketdebnath.engawa.local.domain.model.LocalManga
import kotlinx.coroutines.flow.SharedFlow

private const val HISTORY_SAMPLE = 50

@HiltViewModel
class SuggestionsViewModel @Inject constructor(
	repository: SuggestionRepository,
	historyRepository: HistoryRepository,
	settings: AppSettings,
	private val mangaListMapper: MangaListMapper,
	private val quickFilter: SuggestionsListQuickFilter,
	private val suggestionsScheduler: SuggestionsWorker.Scheduler,
	mangaDataRepository: MangaDataRepository,
	@LocalStorageChanges localStorageChanges: SharedFlow<LocalManga?>,
) : MangaListViewModel(settings, mangaDataRepository, localStorageChanges), QuickFilterListener by quickFilter {

	override val listMode = settings.observeAsFlow(AppSettings.KEY_LIST_MODE_SUGGESTIONS) { suggestionsListMode }
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.Eagerly, settings.suggestionsListMode)

	override val content = combine(
		quickFilter.appliedOptions.combineWithSettings().flatMapLatest { repository.observeAll(0, it) },
		quickFilter.appliedOptions,
		observeListModeWithTriggers(),
		settings.observeAsFlow(AppSettings.KEY_SUGGESTIONS) { isSuggestionsEnabled },
	) { list, filters, mode, isEnabled ->
		when {
			list.isEmpty() -> if (filters.isEmpty()) {
				listOf(emptyState(isEnabled))
			} else {
				listOfNotNull(
					quickFilter.filterItem(filters),
					EmptyState(
						textPrimary = Res.string.nothing_found,
						textSecondary = Res.string.text_empty_holder_secondary_filtered,
						action = Res.string.reset_filter,
					),
				)
			}

			else -> buildList(list.size + 1) {
				quickFilter.filterItem(filters)?.let(::add)
				mangaListMapper.toListModelList(this, list, mode)
			}
		}
	}.onStart {
		loadingCounter.increment()
	}.onFirst {
		loadingCounter.decrement()
	}.catch {
		emit(listOf(it.toErrorState(canRetry = false)))
	}.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.Eagerly, listOf(LoadingState))

	/** Why each manga is suggested: up to two genres it shares with what was read lately, the commonest first. */
	val sharedGenres: StateFlow<Map<Long, List<String>>> = combine(
		repository.observeAll(),
		historyRepository.observeAll(HISTORY_SAMPLE),
	) { suggestions, history ->
		val read = history.flatMap { it.tags }.groupingBy { it.title.lowercase() }.eachCount()
		suggestions.associate { manga ->
			manga.id to manga.tags.map { it.title }
				.filter { it.lowercase() in read }
				.sortedByDescending { read[it.lowercase()] }
				.take(2)
		}
	}.withErrorHandling()
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.WhileSubscribed(5000), emptyMap())

	override fun onRefresh() = Unit

	override fun onRetry() = Unit

	private fun emptyState(isEnabled: Boolean) = EmptyState(
		textPrimary = if (isEnabled) Res.string.empty_suggestions_title else Res.string.empty_suggestions_off_title,
		textSecondary = if (isEnabled) Res.string.empty_suggestions_hint else Res.string.empty_suggestions_off_hint,
		action = if (isEnabled) Res.string.empty_suggestions_find else Res.string.empty_suggestions_turn_on,
		icon = Res.drawable.ic_suggestion,
	)

	fun updateSuggestions() {
		launchJob(Dispatchers.Default) {
			suggestionsScheduler.startNow()
		}
	}
}
