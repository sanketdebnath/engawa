package io.github.sanketdebnath.engawa.main.ui.owners

import dev.chrisbanes.haze.HazeState

interface LibraryHost {

	/** Shared by the sections and the bar that floats over them. Null while glass is off. */
	val glassState: HazeState?

	/** Wide screens list the sections beside the content, with a continue button of their own. */
	val hasRail: Boolean

	fun openSearch()

	fun openExplore()

	fun setMainBarVisible(isVisible: Boolean)

	/** Apart from [setMainBarVisible], so that scrolling cannot bring the bar back while items are selected. */
	fun setMainBarScrolledAway(isScrolledAway: Boolean)
}
