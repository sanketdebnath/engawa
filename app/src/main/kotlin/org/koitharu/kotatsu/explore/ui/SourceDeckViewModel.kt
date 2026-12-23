package org.koitharu.kotatsu.explore.ui

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.plus
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.os.AppShortcutManager
import org.koitharu.kotatsu.core.parser.MangaRepository
import org.koitharu.kotatsu.core.parser.ParserMangaRepository
import org.koitharu.kotatsu.core.ui.BaseViewModel
import org.koitharu.kotatsu.core.ui.util.ReversibleAction
import org.koitharu.kotatsu.core.util.ext.MutableEventFlow
import org.koitharu.kotatsu.core.util.ext.call
import org.koitharu.kotatsu.explore.data.MangaSourcesRepository
import org.koitharu.kotatsu.explore.data.SourceCard
import org.koitharu.kotatsu.explore.domain.ExploreRepository
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaSource
import javax.inject.Inject

sealed interface SourceDeckItem {

	val key: String

	data class Source(val card: SourceCard) : SourceDeckItem {
		override val key: String
			get() = card.source.name
	}

	/** The last card, which leads to the catalogue. */
	data class Add(val availableCount: Int) : SourceDeckItem {
		override val key: String
			get() = "add"
	}
}

@HiltViewModel
class SourceDeckViewModel @Inject constructor(
	private val sourcesRepository: MangaSourcesRepository,
	private val exploreRepository: ExploreRepository,
	private val mangaRepositoryFactory: MangaRepository.Factory,
	private val shortcutManager: AppShortcutManager,
) : BaseViewModel() {

	val onOpenManga = MutableEventFlow<Manga>()
	val onActionDone = MutableEventFlow<ReversibleAction>()
	private var randomJob: Job? = null

	/** Null while loading. */
	val items: StateFlow<List<SourceDeckItem>?> = combine(
		sourcesRepository.observeCards(),
		sourcesRepository.observeAvailableSourcesCount(),
	) { cards, availableCount ->
		cards.map { SourceDeckItem.Source(it) } + SourceDeckItem.Add(availableCount)
	}.withErrorHandling()
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.WhileSubscribed(5000), null)

	fun setPinned(source: MangaSource, isPinned: Boolean) {
		launchJob(Dispatchers.Default) {
			sourcesRepository.setIsPinned(setOf(source), isPinned)
			val message = if (isPinned) R.string.source_pinned else R.string.source_unpinned
			onActionDone.call(ReversibleAction(message, null))
		}
	}

	fun remove(source: MangaSource) {
		launchJob(Dispatchers.Default) {
			val rollback = sourcesRepository.setSourcesEnabled(setOf(source), isEnabled = false)
			onActionDone.call(ReversibleAction(R.string.source_disabled, rollback))
		}
	}

	fun requestShortcut(source: MangaSource) {
		launchLoadingJob(Dispatchers.Default) {
			shortcutManager.requestPinShortcut(source)
		}
	}

	/** @param source null looks in all sources */
	fun openRandom(source: MangaSource?) {
		if (randomJob?.isActive == true) {
			return
		}
		randomJob = launchLoadingJob(Dispatchers.Default) {
			val manga = if (source == null) {
				exploreRepository.findRandomManga(tagsLimit = 8)
			} else {
				exploreRepository.findRandomManga(source, tagsLimit = 16)
			}
			onOpenManga.call(manga)
		}
	}

	fun websiteOf(source: MangaSource): String? =
		(mangaRepositoryFactory.create(source) as? ParserMangaRepository)?.let { "https://${it.domain}" }
}
