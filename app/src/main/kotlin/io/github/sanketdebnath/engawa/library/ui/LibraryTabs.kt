package io.github.sanketdebnath.engawa.library.ui

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.core.net.toFile
import androidx.core.net.toUri
import androidx.core.os.bundleOf
import androidx.fragment.app.viewModels
import androidx.lifecycle.DEFAULT_ARGS_KEY
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.MutableCreationExtras
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.LocalMangaSource
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.util.ShareHelper
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.core.util.ext.tryLaunch
import io.github.sanketdebnath.engawa.favourites.ui.container.FavouritesContainerViewModel
import io.github.sanketdebnath.engawa.favourites.ui.list.FavouritesListViewModel
import io.github.sanketdebnath.engawa.favourites.ui.list.NO_ID
import io.github.sanketdebnath.engawa.history.ui.HistoryListViewModel
import io.github.sanketdebnath.engawa.history.ui.confirmClearHistory
import io.github.sanketdebnath.engawa.list.ui.config.ListConfigSection
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import io.github.sanketdebnath.engawa.local.ui.LocalListViewModel
import org.koitharu.kotatsu.parsers.model.Manga
import io.github.sanketdebnath.engawa.remotelist.ui.RemoteListFragment
import io.github.sanketdebnath.engawa.settings.storage.RequestStorageManagerPermissionContract
import io.github.sanketdebnath.engawa.suggestions.ui.SuggestionsViewModel
import io.github.sanketdebnath.engawa.tracker.ui.updates.UpdatesViewModel
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources._import
import io.github.sanketdebnath.engawa.ui.resources.empty_suggestions_find
import io.github.sanketdebnath.engawa.ui.resources.empty_suggestions_turn_on
import io.github.sanketdebnath.engawa.ui.resources.feed_check_now
import io.github.sanketdebnath.engawa.ui.resources.ic_add
import io.github.sanketdebnath.engawa.ui.resources.ic_delete_all
import io.github.sanketdebnath.engawa.ui.resources.ic_download
import io.github.sanketdebnath.engawa.ui.resources.ic_edit
import io.github.sanketdebnath.engawa.ui.resources.ic_filter_menu
import io.github.sanketdebnath.engawa.ui.resources.ic_folder_file
import io.github.sanketdebnath.engawa.ui.resources.ic_refresh
import io.github.sanketdebnath.engawa.ui.resources.ic_settings
import io.github.sanketdebnath.engawa.ui.resources.ic_timelapse

private const val STATE_CATEGORY = "category"

@AndroidEntryPoint
class HistoryDeckFragment : LibraryFragment() {

	override val viewModel by viewModels<HistoryListViewModel>()
	override val actions = LibraryAction.entries
	override val listConfigSection = ListConfigSection.History
	override val hasDetailsPane = true

	@Composable
	override fun title() = stringResource(R.string.history)

	@Composable
	override fun sectionMenu(): List<LibraryMenuItem> {
		val isStatsEnabled by viewModel.isStatsEnabled.collectAsStateWithLifecycle()
		return listOfNotNull(
			LibraryMenuItem(stringResource(R.string.statistics), Res.drawable.ic_timelapse) { router.openStatistic() }
				.takeIf { isStatsEnabled },
			LibraryMenuItem(stringResource(R.string.clear_history), Res.drawable.ic_delete_all) {
				requireContext().confirmClearHistory(viewModel)
			},
		)
	}

	@Composable
	override fun continueReading(): (() -> Unit)? {
		val host = libraryHost ?: return null
		if (host.hasRail) {
			return null
		}
		val canContinue by mainViewModel.isResumeEnabled.collectAsStateWithLifecycle()
		return if (canContinue) mainViewModel::openLastReader else null
	}

	override fun onLoadMore() = viewModel.requestMoreItems()

	override fun onRemove(items: List<MangaListModel>) = viewModel.removeFromHistory(items.ids())

	override fun onMarkRead(manga: Set<Manga>) = viewModel.markAsRead(manga)
}

@AndroidEntryPoint
class FavouritesDeckFragment : LibraryFragment() {

	private val containerViewModel by viewModels<FavouritesContainerViewModel>()
	private var categoryId by mutableLongStateOf(NO_ID)

	/** One list per category, kept while the section is open so that switching back is instant. */
	override val viewModel: FavouritesListViewModel
		get() {
			val extras = MutableCreationExtras(defaultViewModelCreationExtras)
			extras[DEFAULT_ARGS_KEY] = bundleOf(AppRouter.KEY_ID to categoryId)
			return ViewModelProvider.create(viewModelStore, defaultViewModelProviderFactory, extras)[
				"favourites_$categoryId", FavouritesListViewModel::class,
			]
		}

	override val actions = LibraryAction.entries
	override val listConfigSection: ListConfigSection
		get() = ListConfigSection.Favorites(categoryId)
	override val hasDetailsPane = true

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		categoryId = savedInstanceState?.getLong(STATE_CATEGORY) ?: arguments?.getLong(AppRouter.KEY_ID, NO_ID) ?: NO_ID
	}

	override fun onSaveInstanceState(outState: Bundle) {
		super.onSaveInstanceState(outState)
		outState.putLong(STATE_CATEGORY, categoryId)
	}

	@Composable
	override fun title(): String {
		val categories by containerViewModel.categories.collectAsStateWithLifecycle()
		return categories.find { it.id == categoryId }?.title ?: stringResource(R.string.favourites)
	}

	@Composable
	override fun sectionMenu(): List<LibraryMenuItem> {
		val categories by containerViewModel.categories.collectAsStateWithLifecycle()
		// A hidden category that was opened on purpose, from its own screen, stays
		if (libraryHost != null) {
			LaunchedEffect(categories, categoryId) {
				categoryId = selectedCategory(categories.map { it.id }, categoryId)
			}
		}
		val sizes by containerViewModel.sizes.collectAsStateWithLifecycle()
		val categoryItems = categories.map { category ->
			LibraryMenuItem(
				title = category.title ?: stringResource(R.string.all_favourites),
				isSelected = category.id == categoryId,
				count = sizes?.let { it[category.id] ?: 0 },
			) { categoryId = category.id }
		}
		return categoryItems + LibraryMenuItem(stringResource(R.string.deck_edit_categories), Res.drawable.ic_edit) {
			router.openFavoriteCategories()
		}
	}

	@Composable
	override fun listKey(): Any = categoryId

	override fun onLoadMore() = viewModel.requestMoreItems()

	override fun onRemove(items: List<MangaListModel>) = viewModel.removeFromFavourites(items.ids())

	override fun onMarkRead(manga: Set<Manga>) = viewModel.markAsRead(manga)
}

@AndroidEntryPoint
class LocalDeckFragment : FilterableLibraryFragment() {

	private val permissionRequestLauncher = registerForActivityResult(
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
			RequestStorageManagerPermissionContract()
		} else {
			ActivityResultContracts.RequestPermission()
		},
	) { isGranted ->
		if (isGranted) {
			viewModel.onRefresh()
		}
	}

	override val viewModel by viewModels<LocalListViewModel>()
	override val isRefreshable = true
	override val actions = listOf(LibraryAction.SHARE, LibraryAction.REMOVE, LibraryAction.EDIT)
	override val listConfigSection = ListConfigSection.General
	override val hasDetailsPane = true

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		// FilterCoordinator reads its source from the arguments
		arguments = (arguments ?: Bundle(1)).apply {
			putString(RemoteListFragment.ARG_SOURCE, LocalMangaSource.name)
		}
	}

	override fun onViewCreated(view: android.view.View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		viewModel.onMangaRemoved.observeEvent(viewLifecycleOwner) {
			Snackbar.make(view, R.string.removal_completed, Snackbar.LENGTH_SHORT).show()
		}
	}

	@Composable
	override fun title() = stringResource(R.string.on_device)

	@Composable
	override fun sectionMenu(): List<LibraryMenuItem> {
		// Opened from another screen, the header has a filter button of its own
		val filterItems = if (libraryHost == null) {
			filterMenu()
		} else {
			listOf(
				LibraryMenuItem(stringResource(R.string.filter), Res.drawable.ic_filter_menu) {
					router.showFilterSheet()
				},
			)
		}
		return filterItems + listOf(
			LibraryMenuItem(stringResource(R.string.downloads), Res.drawable.ic_download) { router.openDownloads() },
			LibraryMenuItem(stringResource(R.string._import), Res.drawable.ic_add) { router.showImportDialog() },
			LibraryMenuItem(stringResource(R.string.directories), Res.drawable.ic_folder_file) {
				router.openDirectoriesSettings()
			},
			LibraryMenuItem(stringResource(R.string.deck_refresh), Res.drawable.ic_refresh) { viewModel.onRefresh() },
		)
	}

	override fun onLoadMore() = viewModel.loadNextPage()

	override fun onEmptyActionClick(state: EmptyState) {
		if (state.action == Res.string._import) {
			router.showImportDialog()
		} else {
			super.onEmptyActionClick(state)
		}
	}

	override fun onNoticePrimaryClick() {
		if (!permissionRequestLauncher.tryLaunch(Manifest.permission.READ_EXTERNAL_STORAGE)) {
			Snackbar.make(requireView(), R.string.operation_not_supported, Snackbar.LENGTH_SHORT).show()
		}
	}

	override fun onNoticeSecondaryClick() = router.openDirectoriesSettings()

	override fun onShare(manga: Set<Manga>) =
		ShareHelper(requireContext()).shareCbz(manga.map { it.url.toUri().toFile() })

	override fun onRemove(items: List<MangaListModel>) =
		confirm(R.string.delete_manga, R.string.text_delete_local_manga_batch, R.string.delete) {
			viewModel.delete(items.ids())
		}
}

@AndroidEntryPoint
class UpdatesDeckFragment : LibraryFragment() {

	override val viewModel by viewModels<UpdatesViewModel>()
	override val actions = listOf(LibraryAction.DOWNLOAD, LibraryAction.SHARE, LibraryAction.REMOVE)
	override val listConfigSection = ListConfigSection.Updated
	override val hasDetailsPane = true
	override val isExploreOffered = false

	@Composable
	override fun title() = stringResource(R.string.updated)

	@Composable
	override fun sectionMenu() = emptyList<LibraryMenuItem>()

	override fun onLoadMore() = Unit

	override fun onEmptyActionClick(state: EmptyState) {
		if (state.action == Res.string.feed_check_now) {
			viewModel.checkNow()
		} else {
			super.onEmptyActionClick(state)
		}
	}

	override fun onRemove(items: List<MangaListModel>) = viewModel.remove(items.ids())
}

@AndroidEntryPoint
class SuggestionsDeckFragment : LibraryFragment() {

	override val viewModel by viewModels<SuggestionsViewModel>()
	override val actions = listOf(LibraryAction.FAVOURITE, LibraryAction.DOWNLOAD, LibraryAction.SHARE)
	override val listConfigSection = ListConfigSection.Suggestions
	override val hasDetailsPane = true
	override val isExploreOffered = false

	@Composable
	override fun title() = stringResource(R.string.suggestions)

	@Composable
	override fun sectionMenu() = listOf(
		LibraryMenuItem(stringResource(R.string.update), Res.drawable.ic_refresh, onClick = ::findSuggestions),
		LibraryMenuItem(stringResource(R.string.settings), Res.drawable.ic_settings) {
			router.openSuggestionsSettings()
		},
	)

	override fun onLoadMore() = Unit

	override fun onEmptyActionClick(state: EmptyState) {
		when (state.action) {
			Res.string.empty_suggestions_find -> findSuggestions()
			Res.string.empty_suggestions_turn_on -> router.openSuggestionsSettings()
			else -> super.onEmptyActionClick(state)
		}
	}

	override fun onRemove(items: List<MangaListModel>) = Unit

	@Composable
	override fun caption(item: MangaListModel): String? {
		val genres by viewModel.sharedGenres.collectAsStateWithLifecycle()
		val shared = genres[item.id].orEmpty()
		return when (shared.size) {
			0 -> null
			1 -> stringResource(R.string.suggestion_reason_one, shared[0])
			else -> stringResource(R.string.suggestion_reason_two, shared[0], shared[1])
		}
	}

	private fun findSuggestions() {
		viewModel.updateSuggestions()
		Snackbar.make(requireView(), R.string.suggestions_updating, Snackbar.LENGTH_LONG).show()
	}
}

/** The selected category, or the first one if it is gone. An empty list is one that has not loaded. */
internal fun selectedCategory(ids: List<Long>, selected: Long): Long =
	if (ids.isEmpty() || selected in ids) selected else ids.first()

private fun List<MangaListModel>.ids(): Set<Long> = mapTo(HashSet(size)) { it.id }
