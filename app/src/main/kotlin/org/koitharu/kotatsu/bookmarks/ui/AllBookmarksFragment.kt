package org.koitharu.kotatsu.bookmarks.ui

import android.os.Bundle
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.bookmarks.domain.Bookmark
import org.koitharu.kotatsu.core.nav.ReaderIntent
import org.koitharu.kotatsu.core.nav.router
import org.koitharu.kotatsu.core.prefs.AppSettings
import org.koitharu.kotatsu.core.prefs.observeAsFlow
import org.koitharu.kotatsu.library.ui.PlaceHeader
import org.koitharu.kotatsu.library.ui.SectionFragment
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.reader.ui.PageSaveHelper
import javax.inject.Inject

@AndroidEntryPoint
class AllBookmarksFragment : SectionFragment(), BookmarksListener {

	@Inject
	lateinit var pageSaveHelperFactory: PageSaveHelper.Factory

	private lateinit var pageSaveHelper: PageSaveHelper
	private val viewModel by viewModels<AllBookmarksViewModel>()

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		pageSaveHelper = pageSaveHelperFactory.create(this)
	}

	@Composable
	override fun Section() {
		val content by viewModel.content.collectAsStateWithLifecycle()
		val place by viewModel.place.collectAsStateWithLifecycle()
		val isGrid by isGridState()
		val gridScale by remember {
			settings.observeAsFlow(AppSettings.KEY_GRID_SIZE) { gridSize / 100f }
		}.collectAsStateWithLifecycle(settings.gridSize / 100f)
		EventEffects(viewModel.onError, viewModel.onActionDone)
		BookmarksScreen(
			content = content,
			place = place,
			menu = commonMenu(),
			isGrid = isGrid,
			gridScale = gridScale,
			header = if (libraryHost == null) {
				PlaceHeader(onBack = { requireActivity().finishAfterTransition() })
			} else {
				null
			},
			scrollToStart = scrollToStartRequests,
			listener = this,
		)
	}

	override fun onExploreClick() {
		// Screens opened from another one have no Explore section to switch to
		libraryHost?.openExplore() ?: router.openSourcesCatalog()
	}

	override fun onCardChange(bookmark: Bookmark?) = viewModel.showCard(bookmark)

	override fun onOpenPage(bookmark: Bookmark) {
		val intent = ReaderIntent.Builder(requireContext())
			.bookmark(bookmark)
			.incognito()
			.build()
		router.openReader(intent)
		Toast.makeText(requireContext(), R.string.incognito_mode, Toast.LENGTH_SHORT).show()
	}

	override fun onOpenManga(manga: Manga) = router.openDetails(manga)

	override fun onRemove(bookmarks: List<Bookmark>) =
		viewModel.removeBookmarks(bookmarks.mapTo(HashSet(bookmarks.size)) { it.pageId })

	override fun onSavePages(bookmarks: List<Bookmark>) = viewModel.savePages(pageSaveHelper, bookmarks)

	override fun onSelectionModeChanged(isSelecting: Boolean) {
		libraryHost?.setMainBarVisible(!isSelecting)
	}
}
