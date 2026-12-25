package io.github.sanketdebnath.engawa.library.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.plus
import io.github.sanketdebnath.engawa.core.model.MangaHistory
import io.github.sanketdebnath.engawa.core.model.getPreferredBranch
import io.github.sanketdebnath.engawa.core.model.isLocal
import io.github.sanketdebnath.engawa.core.nav.MangaIntent
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.details.data.MangaDetails
import io.github.sanketdebnath.engawa.details.domain.DetailsInteractor
import io.github.sanketdebnath.engawa.details.domain.DetailsLoadUseCase
import io.github.sanketdebnath.engawa.details.ui.mapChapters
import io.github.sanketdebnath.engawa.details.ui.model.ChapterListItem
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import io.github.sanketdebnath.engawa.list.domain.ReadingProgress
import io.github.sanketdebnath.engawa.local.data.LocalMangaRepository
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaChapter
import org.koitharu.kotatsu.parsers.util.findById
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.ScrobblingInfo
import javax.inject.Inject

/** Where the reader stopped in the manga on the current card. */
@Immutable
data class DeckProgress(
	val mangaId: Long,
	val chapter: MangaChapter?,
	val firstChapterId: Long?,
	val page: Int,
	val totalChapters: Int,
	val isCompleted: Boolean,
)

@Immutable
sealed interface DeckBack {

	data object Loading : DeckBack

	data class Failed(val error: Throwable) : DeckBack

	data class Ready(
		val mangaId: Long,
		val details: MangaDetails,
		val chapters: List<ChapterListItem>,
		val history: MangaHistory?,
		val isFavourite: Boolean,
		val tracking: List<ScrobblingInfo>,
	) : DeckBack {

		val isFinished: Boolean
			get() = history != null && ReadingProgress.isCompleted(history.percent)
	}
}

/** Loads what the current card shows beyond its cover. Details are only fetched while the card is turned over, or shown in the pane. */
@HiltViewModel
class DeckCardViewModel @Inject constructor(
	private val historyRepository: HistoryRepository,
	private val mangaDataRepository: MangaDataRepository,
	private val localMangaRepository: LocalMangaRepository,
	private val detailsLoadUseCase: DetailsLoadUseCase,
	private val interactor: DetailsInteractor,
) : BaseViewModel() {

	private data class Card(val manga: Manga?, val isTurned: Boolean, val attempt: Int)

	private val card = MutableStateFlow(Card(manga = null, isTurned = false, attempt = 0))

	val progress: StateFlow<DeckProgress?> = card
		.map { it.manga }
		.distinctUntilChanged { old, new -> old?.id == new?.id }
		.flatMapLatest { manga ->
			if (manga == null) flowOf(null) else observeProgress(manga)
		}
		.withErrorHandling()
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.WhileSubscribed(5000), null)

	val back: StateFlow<DeckBack> = card
		.distinctUntilChanged { old, new ->
			old.manga?.id == new.manga?.id && old.isTurned == new.isTurned && old.attempt == new.attempt
		}
		.flatMapLatest { (manga, isTurned) ->
			if (manga == null || !isTurned) flowOf(DeckBack.Loading) else observeBack(manga)
		}
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.WhileSubscribed(5000), DeckBack.Loading)

	fun showCard(manga: Manga?, isTurned: Boolean) {
		card.update { it.copy(manga = manga, isTurned = isTurned) }
	}

	fun retry() {
		card.update { it.copy(attempt = it.attempt + 1) }
	}

	private fun observeProgress(manga: Manga): Flow<DeckProgress?> = historyRepository.observeOne(manga.id)
		.map { history ->
			if (history == null) return@map null
			val chapters = loadStoredChapters(manga)
			val chapter = chapters.findById(history.chapterId)
			val branch = chapters.filter { it.branch == chapter?.branch }
			DeckProgress(
				mangaId = manga.id,
				chapter = chapter,
				firstChapterId = branch.firstOrNull()?.id,
				page = history.page + 1,
				totalChapters = if (branch.isEmpty()) history.chaptersCount else branch.size,
				isCompleted = ReadingProgress.isCompleted(history.percent),
			)
		}

	/** Never touches the network. Imported manga keep their chapters in the file instead of the database. */
	private suspend fun loadStoredChapters(manga: Manga): List<MangaChapter> {
		val stored = mangaDataRepository.findMangaById(manga.id, withChapters = true)?.chapters
		return when {
			!stored.isNullOrEmpty() -> stored
			manga.isLocal -> runCatchingCancellable { localMangaRepository.getDetails(manga).chapters }.getOrNull()
			else -> null
		}.orEmpty()
	}

	private fun observeBack(manga: Manga): Flow<DeckBack> = combine(
		loadDetails(manga),
		historyRepository.observeOne(manga.id),
		interactor.observeNewChapters(manga.id),
		interactor.observeFavourite(manga.id),
		interactor.observeScrobblingInfo(manga.id),
	) { details, history, newCount, favourite, tracking ->
		DeckBack.Ready(
			mangaId = manga.id,
			details = details,
			chapters = details.mapChapters(
				currentChapterId = history?.chapterId ?: 0L,
				newCount = newCount,
				branch = details.toManga().getPreferredBranch(history),
				bookmarks = emptyList(),
				isGrid = false,
				isDownloadedOnly = false,
			),
			history = history,
			isFavourite = favourite.isNotEmpty(),
			tracking = tracking,
		) as DeckBack
	}.onStart {
		emit(DeckBack.Loading)
	}.catch { error ->
		emit(DeckBack.Failed(error))
	}

	/** Chapters already stored on the device stay visible when the source cannot be reached. */
	private fun loadDetails(manga: Manga): Flow<MangaDetails> = flow {
		var hasChapters = false
		detailsLoadUseCase(MangaIntent.of(manga), force = false)
			.catch { error -> if (!hasChapters) throw error }
			.collect { details ->
				if (details.allChapters.isNotEmpty() || details.isLoaded) {
					hasChapters = true
					emit(details)
				}
			}
	}
}
