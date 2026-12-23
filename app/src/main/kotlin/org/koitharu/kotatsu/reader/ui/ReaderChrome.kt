package org.koitharu.kotatsu.reader.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.core.graphics.Insets
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.prefs.AppSettings
import org.koitharu.kotatsu.core.prefs.ReaderMode
import org.koitharu.kotatsu.core.prefs.observeAsFlow
import org.koitharu.kotatsu.core.ui.compose.GlassSurface
import org.koitharu.kotatsu.reader.ui.config.ReadModeRow

private const val SCRIM_ALPHA = 0.84f
private val ShortScreen = 480.dp
private val WideScreen = 600.dp

interface ReaderChromeListener : ReaderControlDelegate.OnInteractionListener {

	fun onBackClick()

	fun onReaderModeChanged(mode: ReaderMode)

	fun setAutoScrollActive(isActive: Boolean)

	fun openReaderSettings()

	/** @param tab null opens the tab chosen in settings */
	fun openChapters(tab: Int?)
}

/** What the controls read while they are visible. */
class ReaderChromeSources(
	val viewModel: ReaderViewModel,
	val settings: AppSettings,
	val scrollTimer: ScrollTimer,
	val orientationHelper: ScreenOrientationHelper,
	val thumbnails: PageThumbnails,
)

/** Where the floating bars are, so that a tap on one does not also turn the page below it. */
class FloatingBars {

	private val bounds = HashMap<Any, Rect>()

	fun isAt(rawX: Int, rawY: Int): Boolean {
		val point = Offset(rawX.toFloat(), rawY.toFloat())
		return bounds.values.any { point in it }
	}

	@Composable
	fun Modifier.floatingBar(): Modifier {
		val key = remember { Any() }
		DisposableEffect(key) {
			onDispose { bounds.remove(key) }
		}
		return onGloballyPositioned { bounds[key] = Rect(it.positionOnScreen(), it.size.toSize()) }
	}
}

/**
 * Everything that floats over the page. While it is hidden nothing here is composed and no reader state is read,
 * so turning pages costs nothing extra.
 */
@Composable
fun ReaderChrome(controller: ReaderOverlayController, sources: ReaderChromeSources, listener: ReaderChromeListener) {
	// Back closes a panel first, the way its own buttons do
	BackHandler(enabled = controller.overlay == ReaderOverlay.READ_MODES) { controller.show(ReaderOverlay.CONTROLS) }
	BackHandler(enabled = controller.overlay == ReaderOverlay.AUTO_SCROLL) { controller.show(ReaderOverlay.NONE) }
	AnimatedContent(
		targetState = controller.overlay,
		modifier = Modifier.fillMaxSize(),
		// The bars animate on their own, each from its own edge
		transitionSpec = { EnterTransition.None togetherWith ExitTransition.None using null },
		label = "overlay",
		contentKey = { if (it == ReaderOverlay.READ_MODES) ReaderOverlay.CONTROLS else it },
	) { overlay ->
		when (overlay) {
			ReaderOverlay.NONE -> Unit
			ReaderOverlay.CONTROLS, ReaderOverlay.READ_MODES -> Controls(
				areModesShown = overlay == ReaderOverlay.READ_MODES,
				controller = controller,
				sources = sources,
				listener = listener,
			)

			ReaderOverlay.AUTO_SCROLL -> AutoScroll(controller, sources, listener)
		}
	}
}

@Composable
private fun AnimatedVisibilityScope.Controls(
	areModesShown: Boolean,
	controller: ReaderOverlayController,
	sources: ReaderChromeSources,
	listener: ReaderChromeListener,
) {
	val viewModel = sources.viewModel
	val uiState by viewModel.uiState.collectAsStateWithLifecycle()
	val content by viewModel.content.collectAsStateWithLifecycle()
	val mode by viewModel.readerMode.collectAsStateWithLifecycle()
	val controls by remember(sources) {
		sources.settings.observeAsFlow(AppSettings.KEY_READER_CONTROLS) { readerControls }
	}.collectAsStateWithLifecycle(remember(sources) { sources.settings.readerControls })
	val chapterId = uiState?.chapter?.id
	val pages = remember(content, chapterId) { content.pages.filter { it.chapterId == chapterId } }

	BoxWithConstraints(
		Modifier
			.fillMaxSize()
			.systemBarScrim(this, controller.safeInsets.top, controller.navigationButtons)
			.safePadding(controller.safeInsets),
	) {
		val isShort = maxHeight < ShortScreen
		val isSideBarOnTop = isShort && maxWidth >= WideScreen
		Column(Modifier.padding(horizontal = 12.dp)) {
			with(controller.bars) {
				ReaderTopBar(
					uiState = uiState,
					listener = listener,
					modifier = Modifier
						.animateEnterExit(slideInVertically { -it } + fadeIn(), slideOutVertically { -it } + fadeOut())
						.padding(top = 8.dp),
					barModifier = { Modifier.floatingBar() },
				) {
					if (isSideBarOnTop) {
						GlassSurface(RoundedCornerShape(32.dp), Modifier.floatingBar()) {
							ReaderActions(controls, mode, sources, controller, listener, isRow = true)
						}
					}
				}
				Box(
					modifier = Modifier
						.weight(1f)
						.fillMaxWidth()
						.padding(vertical = 8.dp),
					contentAlignment = Alignment.BottomEnd,
				) {
					if (!areModesShown && !isSideBarOnTop) {
						DisposableEffect(controller) {
							onDispose { controller.onSideBarMeasured(0) }
						}
						GlassSurface(
							shape = RoundedCornerShape(32.dp),
							modifier = Modifier
								.onSizeChanged { controller.onSideBarMeasured(it.width) }
								.animateEnterExit(
									slideInHorizontally { it } + fadeIn(),
									slideOutHorizontally { it } + fadeOut(),
								)
								.floatingBar(),
						) {
							Box(Modifier.verticalScroll(rememberScrollState())) {
								ReaderActions(controls, mode, sources, controller, listener, isRow = false)
							}
						}
					}
				}
				Column(
					modifier = Modifier
						.align(Alignment.CenterHorizontally)
						.onSizeChanged { controller.onBottomBarMeasured(it.height) }
						.animateEnterExit(slideInVertically { it } + fadeIn(), slideOutVertically { it } + fadeOut())
						.widthIn(max = 560.dp)
						.padding(bottom = 12.dp),
					verticalArrangement = Arrangement.spacedBy(8.dp),
				) {
					if (areModesShown) {
						ReadModePanel(mode, listener::onReaderModeChanged, Modifier.floatingBar())
					}
					if (!areModesShown || !isShort) {
						ReaderPageBar(
							uiState = uiState,
							pages = pages,
							controls = controls,
							isReversed = mode == ReaderMode.REVERSED,
							// A strip is one long page after another, which says nothing at the size of a thumbnail
							thumbnails = sources.thumbnails.takeIf { mode != ReaderMode.WEBTOON && !isShort },
							listener = listener,
							modifier = Modifier.floatingBar(),
						)
					}
				}
			}
		}
	}
}

@Composable
private fun ReadModePanel(selected: ReaderMode?, onSelect: (ReaderMode) -> Unit, modifier: Modifier) {
	GlassSurface(RoundedCornerShape(32.dp), modifier) {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.verticalScroll(rememberScrollState())
				.padding(20.dp),
			verticalArrangement = Arrangement.spacedBy(14.dp),
		) {
			Text(
				text = stringResource(R.string.read_mode),
				modifier = Modifier.semantics { heading() },
				style = MaterialTheme.typography.titleMedium,
			)
			ReadModeRow(selected, onSelect)
			Text(
				text = stringResource(R.string.reader_mode_hint),
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
	}
}

@Composable
private fun AnimatedVisibilityScope.AutoScroll(
	controller: ReaderOverlayController,
	sources: ReaderChromeSources,
	listener: ReaderChromeListener,
) {
	val mode by sources.viewModel.readerMode.collectAsStateWithLifecycle()
	val isActive by sources.scrollTimer.isActive.collectAsStateWithLifecycle()
	Box(
		modifier = Modifier
			.fillMaxSize()
			.safePadding(controller.safeInsets)
			.padding(horizontal = 12.dp),
		contentAlignment = Alignment.BottomCenter,
	) {
		with(controller.bars) {
			AutoScrollPanel(
				settings = sources.settings,
				isActive = isActive,
				isPaged = mode != ReaderMode.WEBTOON,
				onActiveChange = listener::setAutoScrollActive,
				onClose = { controller.show(ReaderOverlay.NONE) },
				modifier = Modifier
					.onSizeChanged { controller.onBottomBarMeasured(it.height) }
					.animateEnterExit(slideInVertically { it } + fadeIn(), slideOutVertically { it } + fadeOut())
					.widthIn(max = 480.dp)
					.padding(bottom = 12.dp)
					.floatingBar(),
			)
		}
	}
}

/** The clock and icons of the system follow the theme, not the page, so they need a ground of their own. */
@Composable
private fun Modifier.systemBarScrim(scope: AnimatedVisibilityScope, statusBar: Int, buttons: Insets): Modifier {
	val color = MaterialTheme.colorScheme.surface
	val alpha by scope.transition.animateFloat(label = "scrim") { state ->
		if (state == EnterExitState.Visible) SCRIM_ALPHA else 0f
	}
	return drawBehind {
		val top = statusBar.toFloat()
		val height = size.height - top
		drawRect(color, size = size.copy(height = top), alpha = alpha)
		drawRect(color, Offset(0f, top), Size(buttons.left.toFloat(), height), alpha)
		drawRect(color, Offset(size.width - buttons.right, top), Size(buttons.right.toFloat(), height), alpha)
		drawRect(
			color = color,
			topLeft = Offset(0f, size.height - buttons.bottom),
			size = size.copy(height = buttons.bottom.toFloat()),
			alpha = alpha,
		)
	}
}

@Composable
private fun Modifier.safePadding(insets: Insets): Modifier = with(LocalDensity.current) {
	absolutePadding(insets.left.toDp(), insets.top.toDp(), insets.right.toDp(), insets.bottom.toDp())
}
