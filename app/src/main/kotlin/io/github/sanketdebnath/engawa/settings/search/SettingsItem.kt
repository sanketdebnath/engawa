package io.github.sanketdebnath.engawa.settings.search

import androidx.fragment.app.Fragment

data class SettingsItem(
	val key: String,
	val title: CharSequence,
	val breadcrumbs: List<String>,
	val fragmentClass: Class<out Fragment>,
)

/** A null [query] means that the search is closed. */
internal fun filterSettings(items: List<SettingsItem>, query: String?): List<SettingsItem> {
	if (query == null) {
		return emptyList()
	}
	// The list on screen needs each setting of a page only once
	return items.filter { it.title.contains(query, ignoreCase = true) }
		.distinctBy { it.fragmentClass to it.key }
}
