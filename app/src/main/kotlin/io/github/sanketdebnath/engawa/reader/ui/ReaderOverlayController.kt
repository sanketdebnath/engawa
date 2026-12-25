package io.github.sanketdebnath.engawa.reader.ui

import android.os.Build
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.transition.Fade
import androidx.transition.TransitionManager
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.ui.util.SystemUiController
import io.github.sanketdebnath.engawa.core.util.ext.hasGlobalPoint
import io.github.sanketdebnath.engawa.core.util.ext.isAnimationsEnabled
import io.github.sanketdebnath.engawa.core.util.ext.resolveDp
import io.github.sanketdebnath.engawa.databinding.ActivityReaderBinding

private const val HIDE_DELAY = 4_000
private const val TOP_BAR_HEIGHT = 64
private const val ZOOM_MARGIN = 16

/** The gap beside the side bar plus the one between it and the zoom buttons. */
private const val SIDE_BAR_SPACE = 20

/** What floats over the page. Only one of these at a time. */
enum class ReaderOverlay {

	NONE, CONTROLS, READ_MODES, AUTO_SCROLL;

	val hasControls: Boolean
		get() = this == CONTROLS || this == READ_MODES
}

/** Shows and hides everything that floats over the page, and keeps the views around it out of its way. */
class ReaderOverlayController(
	private val binding: ActivityReaderBinding,
	private val settings: AppSettings,
	private val viewModel: ReaderViewModel,
	private val scrollTimer: ScrollTimer,
	private val systemUi: SystemUiController,
) {

	private val root = binding.root
	private val accessibilityManager: AccessibilityManager? =
		root.context.getSystemService(AccessibilityManager::class.java)
	private var gestureInsets: Insets = Insets.NONE
	private var systemBars: Insets = Insets.NONE
	private var bottomBarHeight = 0
	private var isTouched = false
	private val hideRunnable = Runnable {
		// Without a reader there is only a loading screen, which must keep its way back
		if (overlay == ReaderOverlay.CONTROLS && viewModel.readerMode.value != null && !isScreenReaderOn()) {
			show(ReaderOverlay.NONE)
		}
	}

	val bars = FloatingBars()

	var overlay by mutableStateOf(ReaderOverlay.CONTROLS)
		private set

	/** The space that system bars and the display cutout take from the floating bars. */
	var safeInsets by mutableStateOf(Insets.NONE)
		private set

	/** The room the info bar leaves for the status bar, 0 while that is hidden. */
	var statusBarHeight by mutableIntStateOf(0)
		private set

	/** Whether the info bar also tells the time and the battery level, which the status bar hides. */
	var isTimeVisible by mutableStateOf(true)
		private set

	/** The button that stands in for the controls while the page scrolls by itself. */
	var isTimerButtonShown by mutableStateOf(false)
		private set

	fun toggleControls() = show(if (overlay == ReaderOverlay.NONE) ReaderOverlay.CONTROLS else ReaderOverlay.NONE)

	fun toggleAutoScroll() = show(
		if (overlay == ReaderOverlay.AUTO_SCROLL) ReaderOverlay.NONE else ReaderOverlay.AUTO_SCROLL,
	)

	fun show(target: ReaderOverlay) {
		if (overlay == target) {
			return
		}
		val hadControls = overlay.hasControls
		overlay = target
		// Otherwise hidden controls could keep the focus and swallow the keys that turn pages
		binding.chrome.descendantFocusability = if (target == ReaderOverlay.NONE) {
			ViewGroup.FOCUS_BLOCK_DESCENDANTS
		} else {
			ViewGroup.FOCUS_AFTER_DESCENDANTS
		}
		if (hadControls != target.hasControls) {
			val isFullscreen = settings.isReaderFullscreenEnabled
			isTimeVisible = isFullscreen
			systemUi.setSystemUiVisible(target.hasControls || !isFullscreen)
		}
		updateViews()
		updateBottomInset()
		root.requestApplyInsets()
		scheduleHide()
	}

	/** Hides the controls after a while. A sheet or a dialog takes the window focus, which stops the countdown. */
	fun scheduleHide() {
		root.removeCallbacks(hideRunnable)
		if (overlay == ReaderOverlay.CONTROLS && !isTouched && root.hasWindowFocus()) {
			root.postDelayed(hideRunnable, hideDelay())
		}
	}

	fun onTouchEvent(event: MotionEvent) {
		when (event.actionMasked) {
			MotionEvent.ACTION_DOWN -> isTouched = true
			MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> isTouched = false
			else -> return
		}
		scheduleHide()
	}

	/** Whether a touch here belongs to the system or to a floating bar, and not to the page. */
	fun isReserved(rawX: Int, rawY: Int): Boolean = rawX <= gestureInsets.left ||
		rawY <= gestureInsets.top ||
		rawX >= root.width - gestureInsets.right ||
		rawY >= root.height - gestureInsets.bottom ||
		bars.isAt(rawX, rawY) ||
		// Compose buttons are not touchable views, so their view is asked for as a whole
		binding.cornerControls.hasGlobalPoint(rawX, rawY)

	/** @param height without the system bars below it */
	fun onBottomBarMeasured(height: Int) {
		if (bottomBarHeight != height) {
			bottomBarHeight = height
			// This arrives during layout, when a new layout cannot be requested
			root.post {
				updateBottomInset()
				root.requestApplyInsets()
			}
		}
	}

	/** The corner buttons are a view below the side bar, so they step inwards while it is there. */
	fun onSideBarMeasured(width: Int) {
		// This arrives during layout, when a new layout cannot be requested
		root.post {
			val end = if (root.layoutDirection == View.LAYOUT_DIRECTION_RTL) safeInsets.left else safeInsets.right
			val margin = if (width > 0) {
				end + width + root.resources.resolveDp(SIDE_BAR_SPACE)
			} else {
				root.resources.resolveDp(ZOOM_MARGIN)
			}
			val corner = binding.cornerControls
			val params = corner.layoutParams as ViewGroup.MarginLayoutParams
			if (params.marginEnd != margin) {
				params.marginEnd = margin
				corner.layoutParams = params
			}
		}
	}

	/** @return the insets for the pages, which also keep clear of the floating bars */
	fun onApplyWindowInsets(insets: WindowInsetsCompat): WindowInsetsCompat {
		gestureInsets = insets.getInsets(WindowInsetsCompat.Type.systemGestures())
		systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
		safeInsets = Insets.max(systemBars, insets.getInsets(WindowInsetsCompat.Type.displayCutout()))
		statusBarHeight = systemBars.top
		updateBottomInset()
		val topBarHeight = if (overlay.hasControls) root.resources.resolveDp(TOP_BAR_HEIGHT) else 0
		val innerInsets = Insets.of(
			systemBars.left,
			systemBars.top + topBarHeight,
			systemBars.right,
			bottomInset(),
		)
		return WindowInsetsCompat.Builder(insets)
			.setInsets(WindowInsetsCompat.Type.systemBars(), innerInsets)
			.build()
	}

	/** Updates the views that are only there while nothing else floats over the page. */
	fun updateViews() {
		val isInfoBarVisible = viewModel.isInfoBarEnabled.value && !overlay.hasControls
		isTimerButtonShown = overlay == ReaderOverlay.NONE &&
			scrollTimer.isActive.value &&
			settings.isReaderAutoscrollFabVisible
		if (binding.infoBar.isVisible == isInfoBarVisible) {
			return
		}
		if (root.context.isAnimationsEnabled) {
			TransitionManager.beginDelayedTransition(root, Fade().addTarget(binding.infoBar))
		}
		binding.infoBar.isVisible = isInfoBarVisible
	}

	private fun bottomInset() = if (overlay == ReaderOverlay.NONE) {
		systemBars.bottom
	} else {
		safeInsets.bottom + bottomBarHeight
	}

	private fun updateBottomInset() {
		val inset = bottomInset()
		if (binding.bottomInset.layoutParams.height != inset) {
			binding.bottomInset.updateLayoutParams { height = inset }
		}
	}

	private fun isScreenReaderOn() = accessibilityManager?.isTouchExplorationEnabled == true

	private fun hideDelay(): Long {
		val manager = accessibilityManager
		val delay = if (manager != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
			manager.getRecommendedTimeoutMillis(HIDE_DELAY, AccessibilityManager.FLAG_CONTENT_CONTROLS)
		} else {
			HIDE_DELAY
		}
		return delay.toLong()
	}
}
