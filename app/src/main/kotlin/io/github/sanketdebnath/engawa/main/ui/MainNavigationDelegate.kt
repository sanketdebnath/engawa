package io.github.sanketdebnath.engawa.main.ui

import androidx.activity.OnBackPressedCallback
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.google.android.material.transition.MaterialFadeThrough
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.bookmarks.ui.AllBookmarksFragment
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.MAX_NAV_ITEMS
import io.github.sanketdebnath.engawa.core.prefs.NavItem
import io.github.sanketdebnath.engawa.explore.ui.ExploreDeckFragment
import io.github.sanketdebnath.engawa.library.ui.FavouritesDeckFragment
import io.github.sanketdebnath.engawa.library.ui.HistoryDeckFragment
import io.github.sanketdebnath.engawa.library.ui.LocalDeckFragment
import io.github.sanketdebnath.engawa.library.ui.SectionFragment
import io.github.sanketdebnath.engawa.library.ui.SuggestionsDeckFragment
import io.github.sanketdebnath.engawa.library.ui.UpdatesDeckFragment
import io.github.sanketdebnath.engawa.tracker.ui.feed.FeedDeckFragment

private const val TAG_PRIMARY = "primary"

/** Switches between the main sections. Going back leads to the first one before it leaves the app. */
class MainNavigationDelegate(
	private val fragmentManager: FragmentManager,
	private val settings: AppSettings,
	private val onSectionChanged: (NavItem) -> Unit,
) : OnBackPressedCallback(false) {

	private val primaryFragment: Fragment?
		get() = fragmentManager.findFragmentByTag(TAG_PRIMARY)

	val openItem: NavItem?
		get() = primaryFragment?.let { fragment -> NavItem.entries.find { it.fragmentClass.isInstance(fragment) } }

	fun visibleItems(): List<NavItem> = settings.mainNavItems
		.filter { it.isAvailable(settings) }

	/** Opens the first section, unless the one that is open is still in the bar. */
	fun ensureSection() {
		val items = visibleItems()
		val current = openItem
		if (current != null && current in items) {
			onOpened(current)
		} else {
			show(items.firstOrNull() ?: NavItem.EXPLORE)
		}
	}

	/** @return false if the section is not in the bar */
	fun open(item: NavItem): Boolean {
		if (item !in visibleItems()) {
			return false
		}
		if (item == openItem) {
			(primaryFragment as? SectionFragment)?.scrollToStart()
		} else {
			show(item)
		}
		return true
	}

	override fun handleOnBackPressed() {
		visibleItems().firstOrNull()?.let(::show)
	}

	private fun show(item: NavItem) {
		if (fragmentManager.isStateSaved) {
			return
		}
		val fragment = item.fragmentClass.getDeclaredConstructor().newInstance()
		fragment.arguments = bundleOf(AppRouter.KEY_IS_BOTTOMTAB to true)
		fragment.enterTransition = MaterialFadeThrough()
		fragmentManager.beginTransaction()
			.setReorderingAllowed(true)
			.replace(R.id.container, fragment, TAG_PRIMARY)
			.commitNow()
		onOpened(item)
	}

	private fun onOpened(item: NavItem) {
		isEnabled = item != visibleItems().firstOrNull()
		onSectionChanged(item)
	}

	companion object {

		const val MAX_ITEM_COUNT = MAX_NAV_ITEMS
	}
}

private val NavItem.fragmentClass: Class<out Fragment>
	get() = when (this) {
		NavItem.HISTORY -> HistoryDeckFragment::class.java
		NavItem.FAVORITES -> FavouritesDeckFragment::class.java
		NavItem.LOCAL -> LocalDeckFragment::class.java
		NavItem.EXPLORE -> ExploreDeckFragment::class.java
		NavItem.SUGGESTIONS -> SuggestionsDeckFragment::class.java
		NavItem.FEED -> FeedDeckFragment::class.java
		NavItem.UPDATED -> UpdatesDeckFragment::class.java
		NavItem.BOOKMARKS -> AllBookmarksFragment::class.java
	}
