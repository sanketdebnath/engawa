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

/**
 * The sections that work so far. The others join when they are built.
 *
 * @param parent the section it is opened from. Only sections without one are on the rail
 */
enum class Section(val parent: Section? = null) {
	HISTORY, FAVOURITES, EXPLORE, FEED, UPDATED(FEED), SUGGESTIONS(EXPLORE), BOOKMARKS(EXPLORE)
}

/**
 * Where the reader is in the window, and what the keys do there.
 *
 * @param settings keeps the layout for the next start
 */
class WindowState(private val settings: AppSettings? = null) {

	private var layout by mutableStateOf(settings?.isLibraryGrid == true)

	var section by mutableStateOf(Section.HISTORY)
		private set
	var isGrid: Boolean
		get() = layout
		set(value) {
			if (value == layout) return
			layout = value
			settings?.isLibraryGrid = value
			stopSelecting()
		}

	/** The covers selected in the grid of the open screen. */
	var selectedIds by mutableStateOf(emptySet<Long>())
		private set

	/** Lies over everything but the reader. */
	var panel by mutableStateOf<Panel?>(null)

	/** Closes the menus and dialogs that are open, the newest last. */
	val overlays = mutableListOf<() -> Unit>()

	var isPaneOpen by mutableStateOf(false)
	var query by mutableStateOf("")
	var isSearchFocused by mutableStateOf(false)

	/** The manga chosen in each section, so that it is still there on the way back. */
	val chosen = mutableStateMapOf<Section, Long>()
	var chosenBookmark by mutableStateOf<String?>(null)

	/** The open category of the favourites. */
	var category by mutableStateOf(NO_ID)
		private set

	/** Steps through the Deck: 1 for the next manga, -1 for the one before. */
	val steps = MutableSharedFlow<Int>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
	val searchRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

	/** The website that is open in Explore. It stays loaded while the reader is open. */
	var source by mutableStateOf<SourceList?>(null)
		private set
	var isAddingSources by mutableStateOf(false)
		private set
	var chosenSource by mutableStateOf<String?>(null)
	private val isChoosingSource: Boolean
		get() = section == Section.EXPLORE && source == null

	private val pages = mutableStateListOf<Page>()

	/** The one on top of the others. */
	val page: Page?
		get() = pages.lastOrNull()
	val isStatisticsOpen: Boolean
		get() = page is Page.Statistics

	/** Whether the open screen can be a Deck or a grid. */
	private val hasLayouts: Boolean
		get() = page is Page.Related ||
			page == null && !isChoosingSource && section != Section.FEED && section != Section.BOOKMARKS

	/** Takes the place of everything else while it is there. */
	var reader by mutableStateOf<ReaderState?>(null)

	fun open(target: Section) {
		panel = null
		leaveScreen(isOther = target != section || source != null || isAddingSources || page != null)
		while (pages.isNotEmpty()) closePage()
		section = target
		source = null
		isAddingSources = false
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
		if (target is Page.Details) {
			// The search or the pane it was opened from is still there on the way back
			isSearchFocused = false
		} else {
			leaveScreen(isOther = true)
		}
		pages += target
	}

	private fun closePage() = pages.removeAt(pages.lastIndex).models.clear()

	fun showInHistory(mangaId: Long) {
		open(Section.HISTORY)
		chosen[Section.HISTORY] = mangaId
		isPaneOpen = true
	}

	fun openSource(target: SourceList) {
		open(Section.EXPLORE)
		isSearchFocused = false
		source = target
	}

	fun addSources() {
		leaveScreen(isOther = true)
		isAddingSources = true
	}

	fun read(target: ReaderState) {
		isSearchFocused = false
		reader = target
	}

	private fun leaveScreen(isOther: Boolean) {
		// The search of the screen before goes away without reporting that it lost the focus
		if (isOther) isSearchFocused = false
		query = ""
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

		page != null && page !is Page.Related -> false
		// The other keys belong to the text
		isSearchFocused || isCtrlPressed || isAddingSources -> false
		key == Key.G && hasLayouts -> {
			isGrid = !isGrid
			true
		}

		isGrid && hasLayouts || query.isNotBlank() -> false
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

		query.isNotEmpty() -> {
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

		source != null || isAddingSources -> {
			open(Section.EXPLORE)
			true
		}

		else -> section.parent?.let(::open) != null
	}
}
