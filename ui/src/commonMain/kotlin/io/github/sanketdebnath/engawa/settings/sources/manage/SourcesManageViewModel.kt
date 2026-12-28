package io.github.sanketdebnath.engawa.settings.sources.manage

import androidx.lifecycle.viewModelScope
import io.github.sanketdebnath.engawa.core.model.unwrap
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.observeAsFlow
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.core.ui.util.ReversibleAction
import io.github.sanketdebnath.engawa.core.util.ext.MutableEventFlow
import io.github.sanketdebnath.engawa.core.util.ext.call
import io.github.sanketdebnath.engawa.explore.data.MangaSourcesRepository
import io.github.sanketdebnath.engawa.explore.data.SourcesSortOrder
import io.github.sanketdebnath.engawa.settings.sources.model.SourceConfigItem
import io.github.sanketdebnath.engawa.settings.sources.model.SourcesManageState
import io.github.sanketdebnath.engawa.settings.sources.model.moved
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.moved_to_top
import io.github.sanketdebnath.engawa.ui.resources.source_disabled
import io.github.sanketdebnath.engawa.ui.resources.source_pinned
import io.github.sanketdebnath.engawa.ui.resources.source_unpinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.plus
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.model.ParserMangaSource
import org.koitharu.kotatsu.parsers.util.move

private const val TIP_REORDER = "src_reorder"

open class SourcesManageViewModel(
	private val settings: AppSettings,
	private val repository: MangaSourcesRepository,
) : BaseViewModel() {

	private val query = MutableStateFlow("")

	/** Null while loading. */
	val content: StateFlow<SourcesManageState?> = combine(
		repository.observeEnabledSources(),
		query,
		settings.observeAsFlow(AppSettings.KEY_SOURCES_ORDER) { sourcesSortOrder },
		settings.observeAsFlow(AppSettings.KEY_SOURCES_ENABLED_ALL) { isAllSourcesEnabled },
		settings.observeAsFlow(AppSettings.KEY_TIPS_CLOSED) { isTipEnabled(TIP_REORDER) },
	) { sources, query, order, isAllEnabled, isTipOpen ->
		val items = sources
			.filter { (it.unwrap() as? ParserMangaSource)?.title?.contains(query, ignoreCase = true) == true }
			.map { SourceConfigItem(source = it, isPinned = it.isPinned) }
		SourcesManageState(
			items = items,
			order = order,
			isSearch = query.isNotEmpty(),
			isTipShown = order == SourcesSortOrder.MANUAL && query.isEmpty() && items.isNotEmpty() && isTipOpen,
			canRemove = !isAllEnabled,
		)
	}.withErrorHandling()
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.Eagerly, null)

	/** By source name, from the last visit to each one. */
	val covers: StateFlow<Map<String, List<String>>> = repository.observeCards()
		.map { cards -> cards.associate { it.source.name to it.covers } }
		.withErrorHandling()
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.WhileSubscribed(5000), emptyMap())

	val onActionDone = MutableEventFlow<ReversibleAction>()
	private var commitJob: Job? = null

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
		this.query.value = query?.trim().orEmpty()
	}

	fun closeTip() {
		launchJob(Dispatchers.Default) {
			settings.closeTip(TIP_REORDER)
		}
	}
}
