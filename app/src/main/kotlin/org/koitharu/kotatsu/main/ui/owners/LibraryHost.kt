package org.koitharu.kotatsu.main.ui.owners

import dev.chrisbanes.haze.HazeState

interface LibraryHost {

	/** Shared by the sections and the bar that floats over them. Null while glass is off. */
	val glassState: HazeState?

	fun openSearch()

	fun openExplore()

	fun setMainBarVisible(isVisible: Boolean)
}
