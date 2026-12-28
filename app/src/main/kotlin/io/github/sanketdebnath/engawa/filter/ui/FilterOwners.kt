package io.github.sanketdebnath.engawa.filter.ui

import androidx.fragment.app.Fragment

/** The filter of the list that this fragment is part of, or was opened from. */
fun Fragment.findFilter(): FilterCoordinator? {
	(activity as? FilterCoordinator.Owner)?.let {
		return it.filterCoordinator
	}
	return generateSequence(this) { it.parentFragment }
		.firstNotNullOfOrNull { it as? FilterCoordinator.Owner }
		?.filterCoordinator
}

fun Fragment.requireFilter(): FilterCoordinator =
	checkNotNull(findFilter()) { "FilterCoordinator cannot be found" }
