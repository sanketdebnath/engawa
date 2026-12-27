package io.github.sanketdebnath.engawa.bookmarks.ui

import android.os.Bundle
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.bookmarks.domain.Bookmark
import io.github.sanketdebnath.engawa.core.nav.ReaderIntent
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.observeAsFlow
import io.github.sanketdebnath.engawa.library.ui.PlaceHeader
import io.github.sanketdebnath.engawa.library.ui.SectionFragment
import org.koitharu.kotatsu.parsers.model.Manga
import io.github.sanketdebnath.engawa.reader.ui.PageSaveHelper
import javax.inject.Inject

@AndroidEntryPoint
class AllBookmarksFragment : SectionFragment(), BookmarksListener {

	@Inject
	lateinit var pageSaveHelperFactory: PageSaveHelper.Factory

	private lateinit var pageSaveHelper: PageSaveHelper
	private val viewModel by viewModels<AllBookmarksHiltViewModel>()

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
