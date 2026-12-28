package io.github.sanketdebnath.engawa.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.favourites.ui.list.NO_ID
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow

/** @param parent the section it is opened from. Only sections without one are on the rail */
enum class Section(val parent: Section? = null) {
	HISTORY, FAVOURITES, EXPLORE, FEED, ON_DEVICE, UPDATED(FEED), SUGGESTIONS(EXPLORE), BOOKMARKS(EXPLORE)
}

/**
 * Where the reader is in the window, and what the keys do there.
 *
 * @param settings keeps the layout for the next start
 */
class WindowState(private val settings: AppSettings? = null) {

	private var isLibraryGrid by mutableStateOf(settings?.isLibraryGrid == true)
	private var isSourcesGrid by mutableStateOf(settings?.isSourcesGridMode == true)

	var section by mutableStateOf(Section.HISTORY)
		private set

	/** Whether the open screen is a grid. The sources and the results of a search have a layout of their own. */
	var isGrid: Boolean
		get() = (page as? Page.Search)?.isDeck?.not() ?: if (isExplore) isSourcesGrid else isLibraryGrid
		set(value) {
			if (value == isGrid) return
			val search = page as? Page.Search
			if (search != null) {
				search.isDeck = !value
			} else if (isExplore) {
				isSourcesGrid = value
				settings?.isSourcesGridMode = value
			} else {
				isLibraryGrid = value
				settings?.isLibraryGrid = value
			}
			stopSelecting()
		}

	/** The covers selected in the grid of the open screen. */
	var selectedIds by mutableStateOf(emptySet<Long>())
		private set

	/** Lies over everything but the reader. */
	var panel by mutableStateOf<Panel?>(null)

	/** Closes the menus and dialogs that are open, the newest last. */
	val overlays = mutableListOf<() -> Unit>()

	private val pages = mutableStateListOf<Page>()

	/** The one on top of the others. */
	val page: Page?
		get() = pages.lastOrNull()
	val isStatisticsOpen: Boolean
		get() = page is Page.Statistics

	private var sectionQuery by mutableStateOf("")

	/** What is searched on the open page, or in the section when there is none. */
	var query: String
		get() = page?.query ?: sectionQuery
		set(value) {
			page?.query = value
			if (page == null) sectionQuery = value
		}

	var isPaneOpen by mutableStateOf(false)
	var isSearchFocused by mutableStateOf(false)

	/** The manga chosen in each section, so that it is still there on the way back. */
	val chosen = mutableStateMapOf<Section, Long>()
	var chosenBookmark by mutableStateOf<String?>(null)
	var chosenSource by mutableStateOf<String?>(null)

	/** The open category of the favourites. */
	var category by mutableStateOf(NO_ID)
		private set

	/** Steps through the Deck: 1 for the next manga, -1 for the one before. */
	val steps = MutableSharedFlow<Int>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
	val searchRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

	/** Whether the open screen can be a Deck or a grid. */
	val hasLayouts: Boolean
		get() = page?.isList ?: (section != Section.FEED && section != Section.BOOKMARKS)

	/** What is found in a list is always shown as a grid. */
	val showsGrid: Boolean
		get() = isGrid && hasLayouts || query.isNotBlank() && page !is Page.Search
	private val isExplore: Boolean
		get() = page == null && section == Section.EXPLORE

	/** Takes the place of everything else while it is there. */
	var reader by mutableStateOf<ReaderState?>(null)

	fun open(target: Section) {
		panel = null
		// The search of the screen before goes away without reporting that it lost the focus
		if (target != section || page != null) isSearchFocused = false
		while (pages.isNotEmpty()) closePage()
		section = target
		sectionQuery = ""
		leaveScreen()
	}

	fun showCategory(id: Long) {
		category = id
		chosen.remove(Section.FAVOURITES)
		stopSelecting()
	}

	fun select(mangaId: Long) {
		selectedIds += mangaId
	}

	fun toggleSelected(mangaId: Long) {
		selectedIds = if (mangaId in selectedIds) selectedIds - mangaId else selectedIds + mangaId
	}

	fun stopSelecting() {
		selectedIds = emptySet()
	}

	fun openStatistics() {
		if (!isStatisticsOpen) openPage(Page.Statistics())
	}

	/** Shows a category in the favourites, from wherever it was chosen. */
	fun openCategory(id: Long) {
		open(Section.FAVOURITES)
		showCategory(id)
	}

	fun openPage(target: Page) {
		panel = null
		isSearchFocused = false
		// The pane that the details were opened from is still there on the way back
		if (target !is Page.Details) leaveScreen()
		pages += target
	}

	/** Leaves the page on top, whatever is typed or chosen there. */
	fun closePage() {
		isSearchFocused = false
		pages.removeLastOrNull()?.models?.clear()
	}

	fun showInHistory(mangaId: Long) {
		open(Section.HISTORY)
		chosen[Section.HISTORY] = mangaId
		isPaneOpen = true
	}

	fun read(target: ReaderState) {
		isSearchFocused = false
		reader = target
	}

	private fun leaveScreen() {
		isPaneOpen = false
		stopSelecting()
	}

	/** @return whether the key did something, so that nothing else should act on it */
	fun onKey(key: Key, isCtrlPressed: Boolean): Boolean = when {
		key == Key.Escape -> goBack()
		reader != null -> reader?.onKey(key, isCtrlPressed) == true
		isStatisticsOpen || overlays.isNotEmpty() -> false
		key == Key.F && isCtrlPressed -> {
			(page as? Page.Details)?.run {
				tab = DetailsTab.CHAPTERS
				chapterQuery = chapterQuery.orEmpty()
			}
			searchRequests.tryEmit(Unit)
		}

		page?.isList == false -> false
		// The other keys belong to the text
		isSearchFocused || isCtrlPressed -> false
		key == Key.G && hasLayouts -> {
			isGrid = !isGrid
			true
		}

		showsGrid -> false
		key == Key.DirectionLeft -> steps.tryEmit(-1)
		key == Key.DirectionRight -> steps.tryEmit(1)
		else -> false
	}

	fun goBack(): Boolean = when {
		overlays.isNotEmpty() -> {
			overlays.last()()
			true
		}

		reader != null -> {
			if (reader?.isChapterListOpen == true) reader?.isChapterListOpen = false else reader = null
			true
		}

		page is Page.Details || isStatisticsOpen -> {
			val details = page as? Page.Details
			if (details?.chapterQuery != null) details.chapterQuery = null else closePage()
			true
		}

		selectedIds.isNotEmpty() -> {
			stopSelecting()
			true
		}

		// The results are what the page is there for, so they outlast the pane over them
		query.isNotEmpty() && !(isPaneOpen && page is Page.Search) -> {
			query = ""
			true
		}

		isPaneOpen -> {
			isPaneOpen = false
			true
		}

		page != null -> {
			closePage()
			true
		}

		else -> section.parent?.let(::open) != null
	}
}
