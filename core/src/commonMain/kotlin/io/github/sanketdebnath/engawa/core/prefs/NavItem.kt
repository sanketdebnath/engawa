package io.github.sanketdebnath.engawa.core.prefs

/** The sections of the app. Settings store them by name. */
enum class NavItem {

	HISTORY,
	FAVORITES,
	LOCAL,
	EXPLORE,
	SUGGESTIONS,
	FEED,
	UPDATED,
	BOOKMARKS,
	;

	fun isAvailable(settings: AppSettings): Boolean = when (this) {
		SUGGESTIONS -> settings.isSuggestionsEnabled
		UPDATED, FEED -> settings.isTrackerEnabled
		HISTORY, FAVORITES, LOCAL, EXPLORE, BOOKMARKS -> true
	}
}

/** How many sections the bar holds. */
const val MAX_NAV_ITEMS = 5

/** A list saved with more sections than the bar holds is cut here, so that the bar and settings agree. */
fun parseNavItems(names: List<String>): List<NavItem> = names
	.mapNotNull { name -> NavItem.entries.find { it.name == name } }
	.distinct()
	.take(MAX_NAV_ITEMS)
	.ifEmpty { listOf(NavItem.EXPLORE) }
