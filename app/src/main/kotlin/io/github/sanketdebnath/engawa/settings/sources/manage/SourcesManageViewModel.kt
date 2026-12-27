package io.github.sanketdebnath.engawa.settings.sources.manage

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.plus
import io.github.sanketdebnath.engawa.core.db.MangaDatabase
import io.github.sanketdebnath.engawa.core.db.removeObserverAsync
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.core.ui.util.ReversibleAction
import io.github.sanketdebnath.engawa.core.util.ext.MutableEventFlow
import io.github.sanketdebnath.engawa.core.util.ext.call
import io.github.sanketdebnath.engawa.explore.data.MangaSourcesRepository
import io.github.sanketdebnath.engawa.explore.data.SourcesSortOrder
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.util.move
import io.github.sanketdebnath.engawa.settings.sources.model.SourceConfigItem
import io.github.sanketdebnath.engawa.settings.sources.model.SourcesManageState
import io.github.sanketdebnath.engawa.settings.sources.model.moved
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.moved_to_top
import io.github.sanketdebnath.engawa.ui.resources.source_disabled
import io.github.sanketdebnath.engawa.ui.resources.source_pinned
import io.github.sanketdebnath.engawa.ui.resources.source_unpinned
import javax.inject.Inject

@HiltViewModel
class SourcesManageViewModel @Inject constructor(
	private val database: MangaDatabase,
	private val settings: AppSettings,
	private val repository: MangaSourcesRepository,
	private val listProducer: SourcesListProducer,
) : BaseViewModel() {

	val content: StateFlow<SourcesManageState?> = listProducer.state

	/** By source name, from the last visit to each one. */
	val covers: StateFlow<Map<String, List<String>>> = repository.observeCards()
		.map { cards -> cards.associate { it.source.name to it.covers } }
		.withErrorHandling()
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.WhileSubscribed(5000), emptyMap())

	val onActionDone = MutableEventFlow<ReversibleAction>()
	private var commitJob: Job? = null

	init {
		launchJob(Dispatchers.Default) {
			database.invalidationTracker.addObserver(listProducer)
		}
	}

	override fun onCleared() {
		super.onCleared()
		database.invalidationTracker.removeObserverAsync(listProducer)
	}

	fun saveSourcesOrder(items: List<SourceConfigItem>) {
		val prevJob = commitJob
		commitJob = launchJob(Dispatchers.Default) {
			prevJob?.cancelAndJoin()
			repository.setPositions(items.map { it.source })
		}
	}

	/** @param offset -1 for one place earlier, 1 for one place later */
	fun moveBy(source: MangaSource, offset: Int) {
		val state = content.value?.takeIf { it.canReorder } ?: return
		val index = state.items.indexOfFirst { it.source.name == source.name }
		state.items.moved(index, index + offset)?.let(::saveSourcesOrder)
	}

	fun bringToTop(source: MangaSource) {
		val state = content.value?.takeIf { it.canReorder } ?: return
		val index = state.items.indexOfFirst { it.source.name == source.name }
		if (index < 0) {
			return
		}
		saveSourcesOrder(state.items.toMutableList().apply { move(index, 0) })
		launchJob(Dispatchers.Default) {
			commitJob?.join()
			onActionDone.call(ReversibleAction(Res.string.moved_to_top) { saveSourcesOrder(state.items) })
		}
	}

	fun setOrder(order: SourcesSortOrder) {
		settings.sourcesSortOrder = order
	}

	fun remove(source: MangaSource) {
		launchJob(Dispatchers.Default) {
			val rollback = repository.setSourcesEnabled(setOf(source), isEnabled = false)
			onActionDone.call(ReversibleAction(Res.string.source_disabled, rollback))
		}
	}

	fun setPinned(source: MangaSource, isPinned: Boolean) {
		launchJob(Dispatchers.Default) {
			repository.setIsPinned(setOf(source), isPinned)
			val message = if (isPinned) Res.string.source_pinned else Res.string.source_unpinned
			// The handle from the repository switches the source on or off instead of undoing the pin
			onActionDone.call(ReversibleAction(message) { repository.setIsPinned(setOf(source), !isPinned) })
		}
	}

	fun disableAll() {
		launchJob(Dispatchers.Default) {
			repository.disableAllSources()
		}
	}

	fun performSearch(query: String?) {
		listProducer.setQuery(query?.trim().orEmpty())
	}

	fun closeTip() {
		launchJob(Dispatchers.Default) {
			settings.closeTip(SourcesListProducer.TIP_REORDER)
		}
	}
}
