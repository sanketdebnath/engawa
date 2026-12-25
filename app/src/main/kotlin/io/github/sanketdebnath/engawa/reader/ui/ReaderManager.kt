package io.github.sanketdebnath.engawa.reader.ui

import android.content.res.Configuration
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentContainerView
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.commit
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.ReaderMode
import io.github.sanketdebnath.engawa.reader.ui.engine.EngineReaderFragment
import io.github.sanketdebnath.engawa.reader.ui.pager.doublepage.DoubleReaderFragment
import io.github.sanketdebnath.engawa.reader.ui.pager.doublereversed.ReversedDoubleReaderFragment
import io.github.sanketdebnath.engawa.reader.ui.pager.reversed.ReversedReaderFragment
import io.github.sanketdebnath.engawa.reader.ui.pager.standard.PagerReaderFragment
import io.github.sanketdebnath.engawa.reader.ui.pager.vertical.VerticalReaderFragment
import io.github.sanketdebnath.engawa.reader.ui.pager.webtoon.WebtoonReaderFragment

/** Shows the pages with the chosen engine, in the read mode and with as many pages as fit the screen. */
class ReaderManager(
	private val fragmentManager: FragmentManager,
	private val container: FragmentContainerView,
	private val settings: AppSettings,
) {

	private var isDouble = isLandscape() && settings.isReaderDoubleOnLandscape

	val currentReader: PageReader?
		get() = currentFragment as? PageReader

	val currentMode: ReaderMode?
		get() = when (val fragment = currentFragment) {
			is EngineReaderFragment -> fragment.mode
			is PagerReaderFragment -> ReaderMode.STANDARD
			// It extends DoubleReaderFragment, so it has to come first
			is ReversedDoubleReaderFragment, is ReversedReaderFragment -> ReaderMode.REVERSED
			is DoubleReaderFragment -> ReaderMode.STANDARD
			is VerticalReaderFragment -> ReaderMode.VERTICAL
			is WebtoonReaderFragment -> ReaderMode.WEBTOON
			else -> null
		}

	/** Whether the pages are in front, and not a sheet or dialog. */
	val isReaderResumed: Boolean
		get() = currentFragment?.let { it.isResumed && fragmentManager.fragments.lastOrNull() === it } == true

	private val currentFragment: Fragment?
		get() = fragmentManager.findFragmentById(container.id)

	fun replace(newMode: ReaderMode) {
		val isDoubleMode = isDouble && newMode.canBeDouble
		fragmentManager.commit {
			setReorderingAllowed(true)
			if (settings.isNewReaderEngine) {
				val arguments = EngineReaderFragment.arguments(newMode, isDoubleMode)
				replace(container.id, EngineReaderFragment::class.java, arguments, null)
			} else {
				replace(container.id, oldEngineClass(newMode, isDoubleMode), null, null)
			}
		}
	}

	fun setDoubleReaderMode(isEnabled: Boolean) {
		val mode = currentMode
		isDouble = isEnabled
		if (mode != null && mode.canBeDouble && isCurrentDouble() != isEnabled) {
			replace(mode)
		}
	}

	private fun isCurrentDouble(): Boolean = when (val fragment = currentFragment) {
		is EngineReaderFragment -> fragment.isDouble
		else -> fragment is DoubleReaderFragment
	}

	private fun oldEngineClass(mode: ReaderMode, isDoubleMode: Boolean): Class<out Fragment> = when (mode) {
		ReaderMode.STANDARD ->
			if (isDoubleMode) DoubleReaderFragment::class.java else PagerReaderFragment::class.java

		ReaderMode.REVERSED ->
			if (isDoubleMode) ReversedDoubleReaderFragment::class.java else ReversedReaderFragment::class.java

		ReaderMode.VERTICAL -> VerticalReaderFragment::class.java
		ReaderMode.WEBTOON -> WebtoonReaderFragment::class.java
	}

	private val ReaderMode.canBeDouble: Boolean
		get() = this == ReaderMode.STANDARD || this == ReaderMode.REVERSED

	private fun isLandscape() = container.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
}
