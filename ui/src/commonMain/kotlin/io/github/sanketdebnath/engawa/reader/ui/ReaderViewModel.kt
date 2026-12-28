package io.github.sanketdebnath.engawa.reader.ui

import androidx.annotation.AnyThread
import androidx.annotation.MainThread
import androidx.lifecycle.viewModelScope
import io.github.sanketdebnath.engawa.bookmarks.domain.Bookmark
import io.github.sanketdebnath.engawa.bookmarks.domain.BookmarksRepository
import io.github.sanketdebnath.engawa.core.exceptions.EmptyMangaException
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.ReaderMode
import io.github.sanketdebnath.engawa.core.prefs.TriStateOption
import io.github.sanketdebnath.engawa.core.util.ext.MutableEventFlow
import io.github.sanketdebnath.engawa.core.util.ext.call
import io.github.sanketdebnath.engawa.core.util.ext.firstNotNull
import io.github.sanketdebnath.engawa.core.util.ext.requireValue
import io.github.sanketdebnath.engawa.details.data.MangaDetails
import io.github.sanketdebnath.engawa.details.domain.DetailsInteractor
import io.github.sanketdebnath.engawa.details.ui.pager.EmptyMangaReason
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import io.github.sanketdebnath.engawa.history.domain.HistoryUpdateUseCase
import io.github.sanketdebnath.engawa.list.domain.ReadingProgress.Companion.PROGRESS_NONE
import io.github.sanketdebnath.engawa.local.domain.DeleteLocalMangaUseCase
import io.github.sanketdebnath.engawa.local.domain.model.LocalManga
import io.github.sanketdebnath.engawa.reader.domain.ChaptersLoader
import io.github.sanketdebnath.engawa.reader.ui.pager.ReaderPage
import io.github.sanketdebnath.engawa.reader.ui.pager.ReaderUiState
import io.github.sanketdebnath.engawa.stats.domain.StatsCollector
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.plus
import org.koitharu.kotatsu.parsers.model.ContentRating
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaPage
import org.koitharu.kotatsu.parsers.util.ifNullOrEmpty
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import org.koitharu.kotatsu.parsers.util.sizeOrZero
import java.time.Instant

private const val BOUNDS_PAGE_OFFSET = 2
private const val PREFETCH_LIMIT = 10

/**
 * The open manga, its loaded pages and the place of the reader in them.
 *
 * What only one platform can do comes in as functions and not as open ones, because loading starts before a subclass
 * is ready.
 *
 * @param prefetchPages the pages the reader will probably turn to next
 * @param onPlaceChanged not called while reading in secret
 */
open class ReaderViewModel(
	private val request: ReaderRequest,
	private val loadDetails: () -> Flow<MangaDetails>,
	private val detectReaderMode: suspend (Manga, ReaderState) -> ReaderMode,
	private val prefetchPages: (List<ReaderPage>) -> Unit,
	private val onMangaOpened: (mangaId: Long) -> Unit,
	private val onPlaceChanged: (Manga, ReaderUiState) -> Unit,
	private val dataRepository: MangaDataRepository,
	private val historyRepository: HistoryRepository,
	private val bookmarksRepository: BookmarksRepository,
	settings: AppSettings,
	private val chaptersLoader: ChaptersLoader,
	private val historyUpdateUseCase: HistoryUpdateUseCase,
	private val statsCollector: StatsCollector,
	localStorageChanges: SharedFlow<LocalManga?>,
	interactor: DetailsInteractor,
	deleteLocalMangaUseCase: DeleteLocalMangaUseCase,
	startDownload: suspend (Manga, chapterIds: Set<Long>?, allowMeteredNetwork: Boolean) -> Unit,
) : ReaderOptionsViewModel(
	settings = settings,
	interactor = interactor,
	bookmarksRepository = bookmarksRepository,
	historyRepository = historyRepository,
	dataRepository = dataRepository,
	startDownload = startDownload,
	deleteLocalMangaUseCase = deleteLocalMangaUseCase,
	localStorageChanges = localStorageChanges,
) {

	private var loadingJob: Job? = null
	private var bookmarkJob: Job? = null

	@Volatile
	private var secondPage = 0
	private var stateChangeJob: Job? = null

	init {
		mangaDetails.value = request.manga?.let { MangaDetails(it) }
	}

	val onLoadingError = MutableEventFlow<Throwable>()

	/** Whether the page has a bookmark now. */
	val onBookmarkChanged = MutableEventFlow<Boolean>()
	val onAskNsfwIncognito = MutableEventFlow<Unit>()
	val uiState = MutableStateFlow<ReaderUiState?>(null)

	val isIncognitoMode = MutableStateFlow(request.isIncognito)

	val content = MutableStateFlow(ReaderContent(emptyList(), null))

	val isMangaNsfw = manga.map { it?.contentRating == ContentRating.ADULT }

	val isBookmarkAdded = readingState.flatMapLatest { state ->
		val manga = mangaDetails.value?.toManga()
		if (state == null || manga == null) {
			flowOf(false)
		} else {
			bookmarksRepository.observeBookmark(manga, state.chapterId, state.page)
				.map {
					it != null && it.chapterId == state.chapterId && it.page == state.page
				}
		}
	}.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.Eagerly, false)

	init {
		initIncognitoMode()
		loadImpl()
		launchJob(Dispatchers.Default) {
			val mangaId = manga.filterNotNull().first().id
			if (!isIncognitoMode.firstNotNull()) {
				onMangaOpened(mangaId)
			}
		}
	}

	fun reload() {
		loadingJob?.cancel()
		loadImpl()
	}

	fun onPause() {
		getMangaOrNull()?.let {
			statsCollector.onPause(it.id)
		}
	}

	fun switchMode(newMode: ReaderMode) {
		launchJob {
			val manga = checkNotNull(getMangaOrNull())
			dataRepository.saveReaderMode(
				manga = manga,
				mode = newMode,
			)
			readerMode.value = newMode
			content.update {
				it.copy(state = getCurrentState())
			}
		}
	}

	fun saveCurrentState(state: ReaderState? = null) {
		if (state != null) {
			readingState.value = state
			request.state = state
		}
		if (isIncognitoMode.value != false) {
			return
		}
		val readerState = state ?: readingState.value ?: return
		historyUpdateUseCase.invokeAsync(
			manga = getMangaOrNull() ?: return,
			readerState = readerState,
			percent = computePercent(readerState.chapterId, readerState.page),
		)
	}

	fun getCurrentState() = readingState.value

	fun getCurrentChapterPages(): List<MangaPage>? {
		val chapterId = readingState.value?.chapterId ?: return null
		return chaptersLoader.getPages(chapterId)
	}

	fun getCurrentPage(): MangaPage? {
		val state = readingState.value ?: return null
		return content.value.pages.find {
			it.chapterId == state.chapterId && it.index == state.page
		}?.toMangaPage()
	}

	fun switchChapter(id: Long, page: Int) {
		val prevJob = loadingJob
		loadingJob = launchLoadingJob(Dispatchers.Default) {
			prevJob?.cancelAndJoin()
			content.value = ReaderContent(emptyList(), null)
			chaptersLoader.loadSingleChapter(id)
			val newState = ReaderState(id, page, 0)
			content.value = ReaderContent(chaptersLoader.snapshot(), newState)
			saveCurrentState(newState)
		}
	}

	fun switchChapterBy(delta: Int) {
		val prevJob = loadingJob
		loadingJob = launchLoadingJob(Dispatchers.Default) {
			prevJob?.cancelAndJoin()
			val prevState = readingState.requireValue()
			val newChapterId = if (delta != 0) {
				val allChapters = mangaDetails.requireValue().allChapters
				var index = allChapters.indexOfFirst { x -> x.id == prevState.chapterId }
				if (index < 0) {
					return@launchLoadingJob
				}
				index += delta
				(allChapters.getOrNull(index) ?: return@launchLoadingJob).id
			} else {
				prevState.chapterId
			}
			content.value = ReaderContent(emptyList(), null)
			chaptersLoader.loadSingleChapter(newChapterId)
			val newState = ReaderState(
				chapterId = newChapterId,
				page = if (delta == 0) prevState.page else 0,
				scroll = if (delta == 0) prevState.scroll else 0,
			)
			content.value = ReaderContent(chaptersLoader.snapshot(), newState)
			saveCurrentState(newState)
		}
	}

	@MainThread
	fun onCurrentPageChanged(lowerPos: Int, upperPos: Int) {
		val prevJob = stateChangeJob
		val pages = content.value.pages // capture immediately
		stateChangeJob = launchJob(Dispatchers.Default) {
			prevJob?.cancelAndJoin()
			loadingJob?.join()
			if (pages.size != content.value.pages.size) {
				return@launchJob // TODO
			}
			val centerPos = (lowerPos + upperPos) / 2
			pages.getOrNull(centerPos)?.let { page ->
				readingState.update { cs ->
					cs?.copy(chapterId = page.chapterId, page = page.index)
				}
				val isPaged = readerMode.value == ReaderMode.STANDARD || readerMode.value == ReaderMode.REVERSED
				val beside = pages.getOrNull(upperPos)?.takeIf { isPaged && it.chapterId == page.chapterId }
				secondPage = beside?.index ?: page.index
			}
			notifyStateChanged()
			if (pages.isEmpty() || loadingJob?.isActive == true) {
				return@launchJob
			}
			ensureActive()
			val autoLoadAllowed = readerMode.value != ReaderMode.WEBTOON || !isWebtoonPullGestureEnabled.value
			if (autoLoadAllowed) {
				if (upperPos >= pages.lastIndex - BOUNDS_PAGE_OFFSET) {
					loadPrevNextChapter(pages.last().chapterId, isNext = true)
				}
				if (lowerPos <= BOUNDS_PAGE_OFFSET) {
					loadPrevNextChapter(pages.first().chapterId, isNext = false)
				}
			}
			prefetchPages(pages.trySublist(upperPos + 1, upperPos + PREFETCH_LIMIT))
		}
	}

	fun toggleBookmark() {
		if (bookmarkJob?.isActive == true) {
			return
		}
		bookmarkJob = launchJob(Dispatchers.Default) {
			loadingJob?.join()
			val state = checkNotNull(getCurrentState())
			if (isBookmarkAdded.value) {
				val manga = requireManga()
				bookmarksRepository.removeBookmark(manga.id, state.chapterId, state.page)
				onBookmarkChanged.call(false)
			} else {
				val page = checkNotNull(getCurrentPage()) { "Page not found" }
				val bookmark = Bookmark(
					manga = requireManga(),
					pageId = page.id,
					chapterId = state.chapterId,
					page = state.page,
					scroll = state.scroll,
					imageUrl = page.preview.ifNullOrEmpty { page.url },
					createdAt = Instant.now(),
					percent = computePercent(state.chapterId, state.page),
				)
				bookmarksRepository.addBookmark(bookmark)
				onBookmarkChanged.call(true)
			}
		}
	}

	fun setIncognitoMode(value: Boolean, dontAskAgain: Boolean) {
		isIncognitoMode.value = value
		if (dontAskAgain) {
			settings.incognitoModeForNsfw = if (value) TriStateOption.ENABLED else TriStateOption.DISABLED
		}
	}

	private fun loadImpl() {
		loadingJob = launchLoadingJob(Dispatchers.Default + EventExceptionHandler(onLoadingError)) {
			var exception: Exception? = null
			var loadedDetails: MangaDetails? = null
			try {
				loadDetails()
					.collect { details ->
						loadedDetails = details
						if (mangaDetails.value == null) {
							mangaDetails.value = details
						}
						chaptersLoader.init(details)
						val manga = details.toManga()
						// obtain state
						if (readingState.value == null) {
							val newState = request.findStart(manga, historyRepository)
							if (newState == null) {
								return@collect // manga not loaded yet if cannot get state
							}
							readingState.value = newState
							val mode = runCatchingCancellable {
								detectReaderMode(manga, newState)
							}.getOrDefault(settings.defaultReaderMode)
							val branch = chaptersLoader.peekChapter(newState.chapterId)?.branch
							selectedBranch.value = branch
							readerMode.value = mode
							try {
								chaptersLoader.loadSingleChapter(newState.chapterId)
							} catch (e: Exception) {
								readingState.value = null // try next time
								exception = e.mergeWith(exception)
								return@collect
							}
						}
						mangaDetails.value = details.filterChapters(selectedBranch.value)

						// save state
						if (!isIncognitoMode.firstNotNull()) {
							readingState.value?.let {
								val percent = computePercent(it.chapterId, it.page)
								historyUpdateUseCase(manga, it, percent)
							}
						}
						notifyStateChanged()
						content.value = ReaderContent(chaptersLoader.snapshot(), readingState.value)
					}
			} catch (e: CancellationException) {
				throw e
			} catch (e: Exception) {
				exception = e.mergeWith(exception)
			}
			if (readingState.value == null) {
				val loadedManga = loadedDetails // for smart cast
				if (loadedManga != null) {
					mangaDetails.value = loadedManga.filterChapters(selectedBranch.value)
				}
				val loadingError = when {
					exception != null -> exception
					loadedManga == null || !loadedManga.isLoaded -> null
					loadedManga.isRestricted -> EmptyMangaException(
						EmptyMangaReason.RESTRICTED,
						loadedManga.toManga(),
						null,
					)

					loadedManga.allChapters.isEmpty() -> EmptyMangaException(
						EmptyMangaReason.NO_CHAPTERS,
						loadedManga.toManga(),
						null,
					)

					else -> null
				} ?: IllegalStateException("Unable to load manga. This should never happen. Please report")
				onLoadingError.call(loadingError)
			} else exception?.let { e ->
				// manga has been loaded but error occurred
				errorEvent.call(e)
			}
		}
	}

	@AnyThread
	private fun loadPrevNextChapter(currentId: Long, isNext: Boolean) {
		val prevJob = loadingJob
		loadingJob = launchLoadingJob(Dispatchers.Default) {
			prevJob?.join()
			chaptersLoader.loadPrevNextChapter(mangaDetails.requireValue(), currentId, isNext)
			content.value = ReaderContent(chaptersLoader.snapshot(), null)
		}
	}

	private fun <T> List<T>.trySublist(fromIndex: Int, toIndex: Int): List<T> {
		val fromIndexBounded = fromIndex.coerceAtMost(lastIndex)
		val toIndexBounded = toIndex.coerceIn(fromIndexBounded, lastIndex)
		return if (fromIndexBounded == toIndexBounded) {
			emptyList()
		} else {
			subList(fromIndexBounded, toIndexBounded)
		}
	}

	private fun notifyStateChanged() {
		val state = getCurrentState() ?: return
		val chapter = chaptersLoader.peekChapter(state.chapterId) ?: return
		val m = mangaDetails.value ?: return
		val chapterIndex = m.chapters[chapter.branch]?.indexOfFirst { it.id == chapter.id } ?: -1
		val newState = ReaderUiState(
			mangaName = m.toManga().title,
			chapter = chapter,
			chapterIndex = chapterIndex,
			chaptersTotal = m.chapters[chapter.branch].sizeOrZero(),
			totalPages = chaptersLoader.getPagesCount(chapter.id),
			currentPage = state.page,
			percent = computePercent(state.chapterId, state.page),
			incognito = isIncognitoMode.value == true,
			secondPage = secondPage.coerceAtLeast(state.page),
		)
		uiState.value = newState
		if (isIncognitoMode.value == false) {
			statsCollector.onStateChanged(m.id, state.chapterId, state.page)
			onPlaceChanged(m.toManga(), newState)
		}
	}

	private fun computePercent(chapterId: Long, pageIndex: Int): Float {
		val branch = chaptersLoader.peekChapter(chapterId)?.branch
		val chapters = mangaDetails.value?.chapters?.get(branch) ?: return PROGRESS_NONE
		val chaptersCount = chapters.size
		val chapterIndex = chapters.indexOfFirst { x -> x.id == chapterId }
		val pagesCount = chaptersLoader.getPagesCount(chapterId)
		if (chaptersCount == 0 || pagesCount == 0) {
			return PROGRESS_NONE
		}
		val pagePercent = (pageIndex + 1) / pagesCount.toFloat()
		val ppc = 1f / chaptersCount
		return ppc * chapterIndex + ppc * pagePercent
	}

	private fun initIncognitoMode() {
		if (isIncognitoMode.value != null) {
			return
		}
		launchJob(Dispatchers.Default) {
			interactor.observeIncognitoMode(manga)
				.collect {
					when (it) {
						TriStateOption.ENABLED -> isIncognitoMode.value = true
						TriStateOption.ASK -> {
							onAskNsfwIncognito.call(Unit)
							return@collect
						}

						TriStateOption.DISABLED -> isIncognitoMode.value = false
					}
				}
		}
	}

	private fun Exception.mergeWith(other: Exception?): Exception = if (other == null) {
		this
	} else {
		other.addSuppressed(this)
		other
	}
}
