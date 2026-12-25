package io.github.sanketdebnath.engawa.favourites.ui.categories

/** @return null when either category is not in [items], so nothing may move there */
internal fun <T> moveCategory(items: List<T>, fromId: Any, toId: Any, idOf: (T) -> Any?): List<T>? {
	val from = items.indexOfFirst { idOf(it) == fromId }
	val to = items.indexOfFirst { idOf(it) == toId }
	if (from < 0 || to < 0 || from == to) {
		return null
	}
	return items.toMutableList().apply { add(to, removeAt(from)) }
}

/** Show and hide are offered only when they would change every selected category. */
internal fun canShowCategories(visibility: List<Boolean>): Boolean = visibility.isNotEmpty() && visibility.none { it }

internal fun canHideCategories(visibility: List<Boolean>): Boolean = visibility.isNotEmpty() && visibility.all { it }
