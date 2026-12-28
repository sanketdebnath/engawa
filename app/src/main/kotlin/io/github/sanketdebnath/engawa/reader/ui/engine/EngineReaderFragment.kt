package io.github.sanketdebnath.engawa.reader.ui.engine

import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.InputDevice
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.os.bundleOf
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.os.NetworkState
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.ReaderAnimation
import io.github.sanketdebnath.engawa.core.prefs.ReaderMode
import io.github.sanketdebnath.engawa.core.ui.BaseFragment
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeBinding
import io.github.sanketdebnath.engawa.core.ui.compose.EngawaTheme
import io.github.sanketdebnath.engawa.core.ui.compose.glassSource
import io.github.sanketdebnath.engawa.core.util.ext.getSerializableCompat
import io.github.sanketdebnath.engawa.core.util.ext.isAnimationsEnabled
import io.github.sanketdebnath.engawa.core.prefs.resolve
import io.github.sanketdebnath.engawa.core.util.ext.isNightMode
import io.github.sanketdebnath.engawa.reader.domain.PageLoader
import io.github.sanketdebnath.engawa.reader.domain.getBackgroundTint
import io.github.sanketdebnath.engawa.reader.ui.FloatingBars
import io.github.sanketdebnath.engawa.reader.ui.PageReader
import io.github.sanketdebnath.engawa.reader.ui.ReaderActivity
import io.github.sanketdebnath.engawa.reader.ui.ReaderContent
import io.github.sanketdebnath.engawa.reader.ui.ReaderHiltViewModel
import io.github.sanketdebnath.engawa.reader.ui.ReaderState
import io.github.sanketdebnath.engawa.reader.ui.config.ReaderSettings
import io.github.sanketdebnath.engawa.reader.ui.config.applyBackground
import io.github.sanketdebnath.engawa.stats.data.StatsRepository
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlin.math.sign

private const val DOUBLE_SWIPE_RANGE = 5f

/** The page engine: every read mode, drawn in Compose. */
@AndroidEntryPoint
class EngineReaderFragment : BaseFragment<ComposeBinding>(), PageReader, EngineHost {

	@Inject
	lateinit var networkState: NetworkState

	@Inject
	lateinit var pageLoader: PageLoader

	@Inject
	lateinit var settings: AppSettings

	@Inject
	lateinit var imageLoader: ImageLoader

	@Inject
	lateinit var statsRepository: StatsRepository

	private val viewModel by activityViewModels<ReaderHiltViewModel>()
	private val controls = FloatingBars()
	private var controller: EngineController? = null

	val mode: ReaderMode
		get() = requireArguments().getSerializableCompat<ReaderMode>(ARG_MODE) ?: ReaderMode.STANDARD

	val isDouble: Boolean
		get() = requireArguments().getBoolean(ARG_DOUBLE)

	override val isAnimationAllowed: Boolean
		get() = context?.isAnimationsEnabled == true && viewModel.pageAnimation.value != ReaderAnimation.NONE

	override fun onCreateViewBinding(inflater: LayoutInflater, container: ViewGroup?) =
		ComposeBinding(ComposeView(inflater.context))

	override fun onViewBindingCreated(binding: ComposeBinding, savedInstanceState: Bundle?) {
		super.onViewBindingCreated(binding, savedInstanceState)
		val environment = AndroidPageEnvironment(
			loader = pageLoader,
			networkState = networkState,
			exceptionResolver = exceptionResolver,
			settings = viewModel.readerSettingsProducer,
			controls = controls,
		)
		binding.composeView.setOnGenericMotionListener { _, event -> onGenericMotion(event) }
		binding.composeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
		binding.composeView.setContent {
			EngawaTheme(imageLoader, (activity as? ReaderActivity)?.glassState) { ReaderPages(environment) }
		}
	}

	override fun onApplyWindowInsets(v: View, insets: WindowInsetsCompat): WindowInsetsCompat = insets

	override fun onPause() {
		super.onPause()
		viewModel.saveCurrentState(getCurrentState())
	}

	override fun onDestroyView() {
		viewModel.saveCurrentState(getCurrentState())
		super.onDestroyView()
	}

	override fun attach(controller: EngineController) {
		this.controller = controller
	}

	override fun detach(controller: EngineController) {
		if (this.controller === controller) {
			this.controller = null
		}
	}

	override fun onPagesVisible(first: Int, last: Int) = viewModel.onCurrentPageChanged(first, last)

	@Composable
	override fun chapterEnd(chapterId: Long): ChapterEnd? {
		val details by viewModel.mangaDetails.collectAsStateWithLifecycle()
		val content by viewModel.content.collectAsStateWithLifecycle()
		val mangaId = details?.id
		val timePerPage by produceState(0L, mangaId) {
			if (mangaId != null) {
				value = statsRepository.getTimePerPage(mangaId)
			}
		}
		return remember(details, content, chapterId, timePerPage) {
			details?.let { manga ->
				val end = findChapterEnd(manga.chapters, chapterId) { id -> content.pages.count { it.chapterId == id } }
				end?.copy(
					isNextOnDevice = manga.local?.manga?.chapters?.any { it.id == end.next?.id } == true,
					nextMinutes = TimeUnit.MILLISECONDS.toMinutes(timePerPage * end.nextPages).toInt(),
					manga = manga.toManga(),
				)
			}
		}
	}

	override fun openNextChapter() = viewModel.switchChapterBy(1)

	override fun leave() {
		(activity as? ReaderActivity)?.onBackClick()
	}

	override fun switchPageBy(delta: Int) {
		controller?.switchPageBy(delta)
	}

	override fun switchPageTo(position: Int, smooth: Boolean) {
		controller?.switchPageTo(position, smooth)
	}

	override fun scrollBy(delta: Int, smooth: Boolean): Boolean = controller?.scrollBy(delta, smooth) == true

	override fun getCurrentState(): ReaderState? = controller?.getCurrentState()

	override fun hasControlAt(rawX: Int, rawY: Int): Boolean = controls.isAt(rawX, rawY)

	override fun onKeyDown(event: KeyEvent): Boolean = controller?.onKeyDown(Key(event.keyCode)) == true

	override fun onZoomIn() {
		controller?.zoomIn()
	}

	override fun onZoomOut() {
		controller?.zoomOut()
	}

	@Composable
	private fun ReaderPages(environment: PageEnvironment) {
		val content by viewModel.content.collectAsStateWithLifecycle()
		val readerSettings by viewModel.readerSettingsProducer.collectAsStateWithLifecycle()
		val context = LocalContext.current
		val background = remember(readerSettings, context) { readerSettings.backgroundColor(context) }
		LaunchedEffect(readerSettings) { readerSettings.applyBackground(requireView()) }
		if (content.pages.isEmpty()) {
			return
		}
		val opened = remember { content }
		val start = remember { opened.startPosition(viewModel.getCurrentState()) }
		LaunchedEffect(content) {
			val state = content.state ?: return@LaunchedEffect
			val position = content.positionOf(state)
			if (position < 0) {
				showNotFound()
			} else if (content !== opened) {
				controller?.jumpTo(position, state.scroll)
			}
		}
		Box(
			Modifier
				.fillMaxSize()
				.glassSource(),
		) {
			if (mode == ReaderMode.WEBTOON) {
				Strip(content, start, readerSettings, environment)
			} else {
				val animation by viewModel.pageAnimation.collectAsStateWithLifecycle()
				PagedReader(
					pages = content.pages,
					initialPosition = start.first,
					layout = PagedLayout(mode, isDouble, animation, swipeLimit()),
					settings = readerSettings,
					background = background,
					environment = environment,
					host = this@EngineReaderFragment,
				)
			}
		}
	}

	@Composable
	private fun Strip(
		content: ReaderContent,
		start: Pair<Int, Int>,
		readerSettings: ReaderSettings,
		environment: PageEnvironment,
	) {
		val isZoomEnabled by viewModel.isWebtoonZooEnabled.collectAsStateWithLifecycle()
		val hasGaps by viewModel.isWebtoonGapsEnabled.collectAsStateWithLifecycle()
		val isPullEnabled by viewModel.isWebtoonPullGestureEnabled.collectAsStateWithLifecycle()
		val uiState by viewModel.uiState.collectAsStateWithLifecycle()
		val zoomOut by remember { viewModel.defaultWebtoonZoomOut }.collectAsStateWithLifecycle(null)
		val hasPrevious = uiState?.let { it.chapterIndex > 0 } != false
		val hasNext = uiState?.let { it.chapterIndex < it.chaptersTotal - 1 } != false
		val pull = remember(isPullEnabled) {
			if (isPullEnabled) StripPullState({ view?.height ?: 0 }, ::onPulled) else null
		}
		StripReader(
			pages = content.pages,
			initialPosition = start.first,
			initialScroll = start.second,
			options = StripOptions(isZoomEnabled && zoomOut != null, 1f - (zoomOut ?: 0f), hasGaps),
			settings = readerSettings,
			environment = environment,
			host = this,
			pull = pull,
		)
		if (pull != null) {
			StripPullHints(pull, hasPrevious, hasNext)
		}
	}

	private fun onPulled(delta: Int) {
		val state = viewModel.uiState.value
		val canGo = state == null || state.chapterIndex + delta in 0..<state.chaptersTotal
		if (canGo) {
			viewModel.switchChapterBy(delta)
		}
	}

	private fun onGenericMotion(event: MotionEvent): Boolean {
		if (event.source and InputDevice.SOURCE_CLASS_POINTER == 0 || event.actionMasked != MotionEvent.ACTION_SCROLL) {
			return false
		}
		val turn = event.getAxisValue(MotionEvent.AXIS_VSCROLL).sign.toInt()
		if (turn == 0) {
			return false
		}
		if (event.metaState and KeyEvent.META_CTRL_MASK != 0) {
			if (turn > 0) onZoomIn() else onZoomOut()
			return true
		}
		if (mode == ReaderMode.WEBTOON) {
			return false
		}
		switchPageBy(if (mode == ReaderMode.REVERSED && settings.isReaderControlAlwaysLTR) turn else -turn)
		return true
	}

	private fun swipeLimit(): Int = if (isDouble) {
		(settings.readerDoublePagesSensitivity.coerceIn(0f, 1f) * DOUBLE_SWIPE_RANGE).roundToInt().coerceAtLeast(1)
	} else {
		1
	}

	private fun showNotFound() {
		Snackbar.make(requireView(), R.string.not_found_404, Snackbar.LENGTH_SHORT).show()
	}

	companion object {

		private const val ARG_MODE = "mode"
		private const val ARG_DOUBLE = "double"

		fun arguments(mode: ReaderMode, isDouble: Boolean) = bundleOf(ARG_MODE to mode, ARG_DOUBLE to isDouble)
	}
}

private fun ReaderContent.positionOf(state: ReaderState): Int = pages.indexOfFirst {
	it.chapterId == state.chapterId && it.index == state.page
}

/** Where the reader was, if these pages have it, otherwise where they ask to start. Returns position and scroll. */
private fun ReaderContent.startPosition(current: ReaderState?): Pair<Int, Int> {
	val candidate = listOfNotNull(current, state).firstOrNull { positionOf(it) >= 0 } ?: return 0 to 0
	return positionOf(candidate) to candidate.scroll
}

private fun ReaderSettings.backgroundColor(context: Context): Color {
	val tint = if (background.isLight(context.resources.isNightMode)) colorFilter?.getBackgroundTint()?.defaultColor else null
	return Color(tint ?: (background.resolve(context) as? ColorDrawable)?.color ?: android.graphics.Color.BLACK)
}
