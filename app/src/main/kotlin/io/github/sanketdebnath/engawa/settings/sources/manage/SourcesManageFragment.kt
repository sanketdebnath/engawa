package io.github.sanketdebnath.engawa.settings.sources.manage

import android.os.Bundle
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.SnackbarErrorObserver
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.os.AppShortcutManager
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.ui.compose.DialogAction
import io.github.sanketdebnath.engawa.core.ui.compose.showDialog
import io.github.sanketdebnath.engawa.core.ui.util.ReversibleActionObserver
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.core.util.ext.viewLifecycleScope
import io.github.sanketdebnath.engawa.explore.data.SourcesSortOrder
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.library.ui.LibraryMenu
import io.github.sanketdebnath.engawa.library.ui.LibraryMenuItem
import io.github.sanketdebnath.engawa.library.ui.hasRoomForPane
import org.koitharu.kotatsu.parsers.model.MangaSource
import io.github.sanketdebnath.engawa.settings.SettingsActivity
import io.github.sanketdebnath.engawa.settings.compose.SettingsPageFragment
import io.github.sanketdebnath.engawa.settings.sources.SourceSettingsFragment
import io.github.sanketdebnath.engawa.settings.sources.catalog.SourceSearchField
import io.github.sanketdebnath.engawa.settings.sources.model.SourceConfigItem
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.ic_disable
import io.github.sanketdebnath.engawa.ui.resources.ic_nsfw
import javax.inject.Inject

@AndroidEntryPoint
class SourcesManageFragment : SettingsPageFragment(R.string.source_arrange), SourcesManageListener {

	@Inject
	lateinit var shortcutManager: AppShortcutManager

	override val isScrollable = false

	private val viewModel by viewModels<SourcesManageHiltViewModel>()

	private var isSearchOpen by mutableStateOf(false)

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		isSearchOpen = savedInstanceState?.getBoolean(STATE_SEARCH) == true
	}

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		viewModel.onError.observeEvent(viewLifecycleOwner, SnackbarErrorObserver(view, this))
		viewModel.onActionDone.observeEvent(viewLifecycleOwner, ReversibleActionObserver(view))
	}

	override fun onSaveInstanceState(outState: Bundle) {
		super.onSaveInstanceState(outState)
		outState.putBoolean(STATE_SEARCH, isSearchOpen)
	}

	@Composable
	override fun Actions() {
		val isEverySourceOn = settingOf(AppSettings.KEY_SOURCES_ENABLED_ALL) { isAllSourcesEnabled }
		if (!isEverySourceOn) {
			HeaderButton(R.drawable.ic_add, stringResource(R.string.sources_catalog), onClick = ::onOpenCatalogue)
		}
		HeaderButton(R.drawable.ic_search, stringResource(R.string.search), isActive = isSearchOpen) {
			if (isSearchOpen) closeSearch() else isSearchOpen = true
		}
		Box {
			var isMenuOpen by remember { mutableStateOf(false) }
			HeaderButton(R.drawable.ic_more_vert, stringResource(R.string.more_options)) { isMenuOpen = true }
			LibraryMenu(menuItems(isEverySourceOn), isMenuOpen) { isMenuOpen = false }
		}
	}

	@Composable
	private fun menuItems(isEverySourceOn: Boolean): List<LibraryMenuItem> {
		val isNsfwDisabled = settingOf(AppSettings.KEY_DISABLE_NSFW) { isNsfwContentDisabled }
		return listOfNotNull(
			LibraryMenuItem(stringResource(R.string.disable_nsfw), Res.drawable.ic_nsfw, isNsfwDisabled) {
				settings.isNsfwContentDisabled = !isNsfwDisabled
			},
			if (isEverySourceOn) {
				null
			} else {
				LibraryMenuItem(stringResource(R.string.disable_all), Res.drawable.ic_disable, onClick = ::confirmRemoveAll)
			},
		)
	}

	@Composable
	override fun ColumnScope.Page() {
		if (isSearchOpen) {
			SearchRow()
		}
		val state by viewModel.content.collectAsStateWithLifecycle()
		val covers by viewModel.covers.collectAsStateWithLifecycle()
		val canCreateShortcut = remember { ShortcutManagerCompat.isRequestPinShortcutSupported(requireContext()) }
		val isTablet = LocalConfiguration.current.let { hasRoomForPane(it.screenWidthDp, it.screenHeightDp) }
		SourcesManageScreen(
			state = state,
			covers = covers,
			tileWidth = if (isTablet) 240.dp else 150.dp,
			sidePadding = 16.dp,
			bottomPadding = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding() + 24.dp,
			canCreateShortcut = canCreateShortcut,
			canOpenSettings = true,
			listener = this@SourcesManageFragment,
		)
	}

	@Composable
	private fun SearchRow() {
		var query by rememberSaveable { mutableStateOf("") }
		LaunchedEffect(query) { viewModel.performSearch(query) }
		BackHandler { closeSearch() }
		SourceSearchField(
			text = query,
			label = stringResource(R.string.catalogue_find),
			isIncognito = settings.isIncognitoModeEnabled,
			onChange = { query = it },
			modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
		)
	}

	private fun closeSearch() {
		isSearchOpen = false
		viewModel.performSearch(null)
	}

	override fun onOpenCatalogue() = router.openSourcesCatalog()

	override fun onTipClose() = viewModel.closeTip()

	override fun onOrderClick(order: SourcesSortOrder) = viewModel.setOrder(order)

	override fun onReordered(items: List<SourceConfigItem>) = viewModel.saveSourcesOrder(items)

	override fun onMove(source: MangaSource, offset: Int) = viewModel.moveBy(source, offset)

	override fun onMoveToTop(source: MangaSource) = viewModel.bringToTop(source)

	override fun onPinClick(item: SourceConfigItem) = viewModel.setPinned(item.source, !item.isPinned)

	override fun onSettingsClick(source: MangaSource) {
		(activity as? SettingsActivity)?.openFragment(
			fragmentClass = SourceSettingsFragment::class.java,
			args = Bundle(1).apply { putString(AppRouter.KEY_SOURCE, source.name) },
			isFromRoot = false,
		)
	}

	override fun onShortcutClick(source: MangaSource) {
		viewLifecycleScope.launch {
			shortcutManager.requestPinShortcut(source)
		}
	}

	override fun onRemoveClick(source: MangaSource) = viewModel.remove(source)

	private fun confirmRemoveAll() {
		requireContext().showDialog(
			title = getString(R.string.arrange_remove_all_question),
			message = getString(R.string.arrange_remove_all_hint),
			actions = listOf(
				DialogAction(getString(android.R.string.cancel)),
				DialogAction(getString(R.string.disable_all), isPrimary = true) { viewModel.disableAll() },
			),
		)
	}

	private companion object {

		const val STATE_SEARCH = "is_search_open"
	}
}
