package io.github.sanketdebnath.engawa.settings.sources.manage

import android.content.Context
import androidx.room.InvalidationTracker
import dagger.hilt.android.ViewModelLifecycle
import dagger.hilt.android.scopes.ViewModelScoped
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import io.github.sanketdebnath.engawa.core.LocalizedAppContext
import io.github.sanketdebnath.engawa.core.db.TABLE_SOURCES
import io.github.sanketdebnath.engawa.core.model.getTitle
import io.github.sanketdebnath.engawa.core.model.unwrap
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.util.ext.lifecycleScope
import io.github.sanketdebnath.engawa.explore.data.MangaSourcesRepository
import io.github.sanketdebnath.engawa.explore.data.SourcesSortOrder
import org.koitharu.kotatsu.parsers.model.ParserMangaSource
import org.koitharu.kotatsu.parsers.util.mapToSet
import io.github.sanketdebnath.engawa.settings.sources.model.SourceConfigItem
import io.github.sanketdebnath.engawa.settings.sources.model.SourcesManageState
import javax.inject.Inject

@ViewModelScoped
class SourcesListProducer @Inject constructor(
	lifecycle: ViewModelLifecycle,
	@LocalizedAppContext private val context: Context,
	private val repository: MangaSourcesRepository,
	private val settings: AppSettings,
) : InvalidationTracker.Observer(TABLE_SOURCES) {

	private val scope = lifecycle.lifecycleScope
	private var query: String = ""

	/** Null while loading. */
	val state = MutableStateFlow<SourcesManageState?>(null)

	private var job = scope.launch(Dispatchers.Default) {
		state.value = buildState()
	}

	init {
		settings.observeChanges()
			.filter { it in OBSERVED_KEYS }
			.flowOn(Dispatchers.Default)
			.onEach { onInvalidated(emptySet()) }
			.launchIn(scope)
	}

	override fun onInvalidated(tables: Set<String>) {
		val prevJob = job
		job = scope.launch(Dispatchers.Default) {
			prevJob.cancelAndJoin()
			state.value = buildState()
		}
	}

	fun setQuery(value: String) {
		this.query = value
		onInvalidated(emptySet())
	}

	private suspend fun buildState(): SourcesManageState {
		val query = query
		val pinned = repository.getPinnedSources().mapToSet { it.name }
		val order = settings.sourcesSortOrder
		val items = repository.getEnabledSources()
			.filter { it.unwrap() is ParserMangaSource && it.getTitle(context).contains(query, ignoreCase = true) }
			.map { SourceConfigItem(source = it, isPinned = it.name in pinned) }
		return SourcesManageState(
			items = items,
			order = order,
			isSearch = query.isNotEmpty(),
			isTipShown = order == SourcesSortOrder.MANUAL &&
				query.isEmpty() &&
				items.isNotEmpty() &&
				settings.isTipEnabled(TIP_REORDER),
			canRemove = !settings.isAllSourcesEnabled,
		)
	}

	companion object {

		const val TIP_REORDER = "src_reorder"

		private val OBSERVED_KEYS = setOf(
			AppSettings.KEY_TIPS_CLOSED,
			AppSettings.KEY_DISABLE_NSFW,
			AppSettings.KEY_SOURCES_ORDER,
		)
	}
}
