package org.koitharu.kotatsu.settings.sources.manage

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.SearchView
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.view.MenuProvider
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.exceptions.resolve.SnackbarErrorObserver
import org.koitharu.kotatsu.core.nav.AppRouter
import org.koitharu.kotatsu.core.nav.router
import org.koitharu.kotatsu.core.os.AppShortcutManager
import org.koitharu.kotatsu.core.prefs.AppSettings
import org.koitharu.kotatsu.core.ui.BaseFragment
import org.koitharu.kotatsu.core.ui.compose.ComposeBinding
import org.koitharu.kotatsu.core.ui.compose.EngawaTheme
import org.koitharu.kotatsu.core.ui.dialog.buildAlertDialog
import org.koitharu.kotatsu.core.ui.util.ReversibleActionObserver
import org.koitharu.kotatsu.core.util.ext.addMenuProvider
import org.koitharu.kotatsu.core.util.ext.container
import org.koitharu.kotatsu.core.util.ext.end
import org.koitharu.kotatsu.core.util.ext.observeEvent
import org.koitharu.kotatsu.core.util.ext.start
import org.koitharu.kotatsu.core.util.ext.viewLifecycleScope
import org.koitharu.kotatsu.explore.data.SourcesSortOrder
import org.koitharu.kotatsu.main.ui.owners.AppBarOwner
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.settings.SettingsActivity
import org.koitharu.kotatsu.settings.sources.SourceSettingsFragment
import org.koitharu.kotatsu.settings.sources.model.SourceConfigItem
import javax.inject.Inject

/** The settings screen around it still draws the toolbar, so search and the overflow menu live there. */
@AndroidEntryPoint
class SourcesManageFragment : BaseFragment<ComposeBinding>(), SourcesManageListener {

	@Inject
	lateinit var settings: AppSettings

	@Inject
	lateinit var shortcutManager: AppShortcutManager

	@Inject
	lateinit var imageLoader: ImageLoader

	private val viewModel by viewModels<SourcesManageViewModel>()

	override fun onCreateViewBinding(inflater: LayoutInflater, container: ViewGroup?) =
		ComposeBinding(ComposeView(inflater.context))

	override fun onViewBindingCreated(binding: ComposeBinding, savedInstanceState: Bundle?) {
		super.onViewBindingCreated(binding, savedInstanceState)
		val canCreateShortcut = ShortcutManagerCompat.isRequestPinShortcutSupported(requireContext())
		binding.composeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
		binding.composeView.setContent {
			EngawaTheme(imageLoader) {
				val state by viewModel.content.collectAsStateWithLifecycle()
				val covers by viewModel.covers.collectAsStateWithLifecycle()
				SourcesManageScreen(state, covers, canCreateShortcut, this)
			}
		}
		viewModel.onError.observeEvent(viewLifecycleOwner, SnackbarErrorObserver(binding.root, this))
		viewModel.onActionDone.observeEvent(viewLifecycleOwner, ReversibleActionObserver(binding.root))
		addMenuProvider(SourcesMenuProvider())
	}

	override fun onApplyWindowInsets(v: View, insets: WindowInsetsCompat): WindowInsetsCompat {
		val barsInsets = insets.getInsets(WindowInsetsCompat.Type.systemBars())
		val isTablet = !resources.getBoolean(R.bool.is_tablet)
		val isMaster = container?.id == R.id.container_master
		v.setPaddingRelative(
			if (isTablet && !isMaster) 0 else barsInsets.start(v),
			0,
			if (isTablet && isMaster) 0 else barsInsets.end(v),
			0,
		)
		// The list draws behind the bottom bar and leaves room for it itself
		return insets
	}

	override fun onResume() {
		super.onResume()
		activity?.setTitle(R.string.source_arrange)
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
		buildAlertDialog(requireContext(), isCentered = true) {
			setIcon(R.drawable.ic_disable)
			setTitle(R.string.arrange_remove_all_question)
			setMessage(R.string.arrange_remove_all_hint)
			setNegativeButton(android.R.string.cancel, null)
			setPositiveButton(R.string.disable_all) { _, _ -> viewModel.disableAll() }
		}.show()
	}

	private inner class SourcesMenuProvider :
		MenuProvider,
		MenuItem.OnActionExpandListener,
		SearchView.OnQueryTextListener {

		override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
			menuInflater.inflate(R.menu.opt_sources, menu)
			val searchMenuItem = menu.findItem(R.id.action_search)
			searchMenuItem.setOnActionExpandListener(this)
			val searchView = searchMenuItem.actionView as SearchView
			searchView.setOnQueryTextListener(this)
			searchView.setIconifiedByDefault(false)
			searchView.queryHint = searchMenuItem.title
		}

		override fun onMenuItemSelected(menuItem: MenuItem): Boolean = when (menuItem.itemId) {
			R.id.action_catalog -> {
				router.openSourcesCatalog()
				true
			}

			R.id.action_disable_all -> {
				confirmRemoveAll()
				true
			}

			R.id.action_no_nsfw -> {
				settings.isNsfwContentDisabled = !menuItem.isChecked
				true
			}

			else -> false
		}

		override fun onPrepareMenu(menu: Menu) {
			super.onPrepareMenu(menu)
			menu.findItem(R.id.action_no_nsfw).isChecked = settings.isNsfwContentDisabled
			menu.findItem(R.id.action_disable_all).isVisible = !settings.isAllSourcesEnabled
			menu.findItem(R.id.action_catalog).isVisible = !settings.isAllSourcesEnabled
		}

		override fun onMenuItemActionExpand(item: MenuItem): Boolean {
			(activity as? AppBarOwner)?.appBar?.setExpanded(false, true)
			return true
		}

		override fun onMenuItemActionCollapse(item: MenuItem): Boolean {
			(item.actionView as SearchView).setQuery("", false)
			return true
		}

		override fun onQueryTextSubmit(query: String?): Boolean = false

		override fun onQueryTextChange(newText: String?): Boolean {
			viewModel.performSearch(newText)
			return true
		}
	}
}
