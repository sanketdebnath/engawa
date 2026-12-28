package io.github.sanketdebnath.engawa.reader.ui

import android.app.assist.AssistContent
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import coil3.ImageLoader
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.DialogErrorObserver
import io.github.sanketdebnath.engawa.core.exceptions.resolve.SnackbarErrorObserver
import io.github.sanketdebnath.engawa.core.model.getLocalizedTitle
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.ReaderMode
import io.github.sanketdebnath.engawa.core.ui.BaseFullscreenActivity
import io.github.sanketdebnath.engawa.core.ui.compose.isGlassSupported
import io.github.sanketdebnath.engawa.core.util.IdlingDetector
import io.github.sanketdebnath.engawa.core.util.ext.hasGlobalPoint
import io.github.sanketdebnath.engawa.core.util.ext.observe
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.core.util.ext.toUriOrNull
import io.github.sanketdebnath.engawa.core.util.ext.zipWithPrevious
import io.github.sanketdebnath.engawa.databinding.ActivityReaderBinding
import io.github.sanketdebnath.engawa.details.ui.pager.pages.PagesSavedObserver
import org.koitharu.kotatsu.parsers.model.MangaChapter
import io.github.sanketdebnath.engawa.reader.data.TapGridSettings
import io.github.sanketdebnath.engawa.reader.domain.TapGridArea
import io.github.sanketdebnath.engawa.reader.ui.config.ReaderConfigSheet
import io.github.sanketdebnath.engawa.reader.ui.pager.ReaderPage
import io.github.sanketdebnath.engawa.reader.ui.pager.ReaderUiState
import io.github.sanketdebnath.engawa.reader.ui.tapgrid.TapGridDispatcher
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@AndroidEntryPoint
class ReaderActivity :
    BaseFullscreenActivity<ActivityReaderBinding>(),
    TapGridDispatcher.OnGridTouchListener,
    ReaderConfigSheet.Callback,
    ReaderChromeListener,
    ReaderNavigationCallback,
    IdlingDetector.Callback,
    ZoomControlListener {

    @Inject
    lateinit var settings: AppSettings

    @Inject
    lateinit var tapGridSettings: TapGridSettings

    @Inject
    lateinit var pageSaveHelperFactory: PageSaveHelper.Factory

    @Inject
    lateinit var scrollTimerFactory: ScrollTimer.Factory

    @Inject
    lateinit var screenOrientationHelper: ScreenOrientationHelper

    @Inject
    lateinit var imageLoader: ImageLoader

    @Inject
    lateinit var pageThumbnails: PageThumbnails

    private val idlingDetector = IdlingDetector(TimeUnit.SECONDS.toMillis(10), this)

    private val viewModel: ReaderHiltViewModel by viewModels()

    override val readerMode: ReaderMode?
        get() = readerManager.currentMode

    private lateinit var scrollTimer: ScrollTimer
    private lateinit var pageSaveHelper: PageSaveHelper
    private lateinit var touchHelper: TapGridDispatcher
    private lateinit var controlDelegate: ReaderControlDelegate
    private lateinit var readerManager: ReaderManager
    private lateinit var overlayController: ReaderOverlayController
    private val hud = ReaderHudState()

    /** What the glass bars blur. Only the new page engine can be captured, so with the old one they are solid. */
    val glassState: HazeState? by lazy {
        if (settings.isNewReaderEngine && settings.isGlassEnabled && isGlassSupported) HazeState() else null
    }

    // Tracks whether the foldable device is in an unfolded state (half-opened or flat)
    private var loadingToastJob: Job? = null
    private var isFoldUnfolded: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(ActivityReaderBinding.inflate(layoutInflater))
        readerManager = ReaderManager(supportFragmentManager, viewBinding.container, settings)
        touchHelper = TapGridDispatcher(viewBinding.root, this)
        scrollTimer = scrollTimerFactory.create(resources, this, this)
        pageSaveHelper = pageSaveHelperFactory.create(this)
        controlDelegate = ReaderControlDelegate(resources, settings, tapGridSettings, this)
        overlayController = ReaderOverlayController(viewBinding, settings, viewModel, scrollTimer, systemUiController)
        setUpChrome()
        idlingDetector.bindToLifecycle(this)
        screenOrientationHelper.applySettings()
        scrollTimer.isActive.observe(this) { overlayController.updateViews() }

        viewModel.onLoadingError.observeEvent(
            this,
            DialogErrorObserver(
                host = viewBinding.container,
                fragment = null,
                resolver = exceptionResolver,
                onResolved = { isResolved ->
                    if (isResolved) {
                        viewModel.reload()
                    } else if (viewModel.content.value.pages.isEmpty()) {
                        dispatchNavigateUp()
                    }
                },
            ),
        )
        viewModel.onError.observeEvent(
            this,
            SnackbarErrorObserver(
                host = viewBinding.container,
                fragment = null,
                resolver = exceptionResolver,
                onResolved = null,
            ),
        )
        viewModel.readerMode.observe(this, Lifecycle.State.STARTED, this::onInitReader)
        viewModel.onPageSaved.observeEvent(this, PagesSavedObserver(viewBinding.container))
        viewModel.uiState.zipWithPrevious().observe(this, this::onUiStateChanged)
        combine(
            viewModel.isLoading,
            viewModel.content.map { it.pages.isNotEmpty() }.distinctUntilChanged(),
            ::Pair,
        ).flowOn(Dispatchers.Default)
            .observe(this, this::onLoadingStateChanged)
        viewModel.isKeepScreenOnEnabled.observe(this, this::setKeepScreenOn)
        viewModel.isInfoBarEnabled.observe(this) { overlayController.updateViews() }
        viewModel.onAskNsfwIncognito.observeEvent(this) { askForIncognitoMode(viewModel::setIncognitoMode) }
        viewModel.onBookmarkChanged.observeEvent(this) { isAdded ->
            showMessage(if (isAdded) R.string.bookmark_added else R.string.bookmark_removed)
        }

        // Auto-enable double-page on foldables if configured
        observeUnfolded().observe(this) { isUnfolded ->
            if (isUnfolded != isFoldUnfolded) {
                isFoldUnfolded = isUnfolded
                applyDoubleModeAuto()
            }
        }

        // Apply initial double-mode considering foldable setting
        applyDoubleModeAuto()
    }

    override fun getParentActivityIntent(): Intent? {
        val manga = viewModel.getMangaOrNull() ?: return null
        return AppRouter.detailsIntent(this, manga)
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        if (overlayController.overlay != ReaderOverlay.AUTO_SCROLL) {
            scrollTimer.onUserInteraction()
        }
        overlayController.scheduleHide()
        idlingDetector.onUserInteraction()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        overlayController.scheduleHide()
    }

    override fun onPause() {
        super.onPause()
        viewModel.onPause()
    }

    override fun onStop() {
        super.onStop()
        viewModel.onStop()
    }

    override fun onProvideAssistContent(outContent: AssistContent) {
        super.onProvideAssistContent(outContent)
        viewModel.getMangaOrNull()?.publicUrl?.toUriOrNull()?.let { outContent.webUri = it }
    }

    override fun isNsfwContent(): Flow<Boolean> = viewModel.isMangaNsfw

    override fun onIdle() {
        viewModel.saveCurrentState(readerManager.currentReader?.getCurrentState())
        viewModel.onIdle()
    }

    override fun onZoomIn() {
        readerManager.currentReader?.onZoomIn()
    }

    override fun onZoomOut() {
        readerManager.currentReader?.onZoomOut()
    }

    private fun setUpChrome() {
        val sources = ReaderChromeSources(
            viewModel = viewModel,
            settings = settings,
            scrollTimer = scrollTimer,
            orientationHelper = screenOrientationHelper,
            thumbnails = pageThumbnails,
        )
        viewBinding.setUpReaderViews(
            imageLoader = imageLoader,
            glassState = glassState,
            sources = sources,
            controller = overlayController,
            state = hud,
            listener = this,
            onZoomIn = ::onZoomIn,
            onZoomOut = ::onZoomOut,
        )
    }

    private fun onInitReader(mode: ReaderMode?) {
        if (mode == null) {
            return
        }
        if (readerManager.currentMode != mode) {
            readerManager.replace(mode)
        }
        overlayController.scheduleHide()
    }

    private fun onLoadingStateChanged(value: Pair<Boolean, Boolean>) {
        val (isLoading, hasPages) = value
        hud.isLoading = isLoading && !hasPages
        loadingToastJob?.cancel()
        if (isLoading && hasPages) {
            // A page that loads says so itself, so this is only for a wait that has no other sign
            loadingToastJob = lifecycleScope.launch {
                delay(LOADING_TOAST_DELAY)
                hud.showToast(getString(R.string.loading_))
            }
        } else {
            hud.hideToast()
        }
    }

    override fun onGridTouch(area: TapGridArea): Boolean {
        return isReaderResumed() && controlDelegate.onGridTouch(area)
    }

    override fun onGridLongTouch(area: TapGridArea) {
        if (isReaderResumed()) {
            controlDelegate.onGridLongTouch(area)
        }
    }

    override fun onProcessTouch(rawX: Int, rawY: Int): Boolean {
        return if (
            overlayController.isReserved(rawX, rawY) ||
            readerManager.currentReader?.hasControlAt(rawX, rawY) == true
        ) {
            false
        } else {
            val touchables = window.peekDecorView()?.touchables
            touchables?.none { it.hasGlobalPoint(rawX, rawY) } != false
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        touchHelper.dispatchTouchEvent(ev)
        overlayController.onTouchEvent(ev)
        val isOnAutoScrollPanel = overlayController.overlay == ReaderOverlay.AUTO_SCROLL &&
            overlayController.bars.isAt(ev.rawX.toInt(), ev.rawY.toInt())
        if (!isOnAutoScrollPanel) {
            scrollTimer.onTouchEvent(ev)
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        return (event != null && readerManager.currentReader?.onKeyDown(event) == true) ||
            controlDelegate.onKeyDown(keyCode, event) ||
            super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        return controlDelegate.onKeyUp(keyCode, event) || super.onKeyUp(keyCode, event)
    }

    override fun onChapterSelected(chapter: MangaChapter): Boolean {
        viewModel.switchChapter(chapter.id, 0)
        return true
    }

    override fun onPageSelected(page: ReaderPage): Boolean {
        lifecycleScope.launch(Dispatchers.Default) {
            val pages = viewModel.content.value.pages
            val index = pages.indexOfFirst { it.chapterId == page.chapterId && it.id == page.id }
            if (index != -1) {
                withContext(Dispatchers.Main) {
                    readerManager.currentReader?.switchPageTo(index, true)
                }
            } else {
                viewModel.switchChapter(page.chapterId, page.index)
            }
        }
        return true
    }

    override fun onReaderModeChanged(mode: ReaderMode) {
        viewModel.saveCurrentState(readerManager.currentReader?.getCurrentState())
        viewModel.switchMode(mode)
    }

    override fun onDoubleModeChanged(isEnabled: Boolean) {
        // Combine manual toggle with foldable auto setting
        applyDoubleModeAuto(isEnabled)
    }

    private fun applyDoubleModeAuto(manualEnabled: Boolean? = null) {
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        // Auto double-page on foldable when device is unfolded (half-opened or flat)
        val autoFoldable = settings.isReaderDoubleOnFoldable && isFoldUnfolded
        val manualLandscape = (manualEnabled ?: settings.isReaderDoubleOnLandscape) && isLandscape
        val autoEnabled = autoFoldable || manualLandscape
        readerManager.setDoubleReaderMode(autoEnabled)
    }

    private fun setKeepScreenOn(isKeep: Boolean) {
        if (isKeep) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    override fun onApplyWindowInsets(v: View, insets: WindowInsetsCompat): WindowInsetsCompat {
        return overlayController.onApplyWindowInsets(insets)
    }

    override fun switchPageBy(delta: Int) {
        readerManager.currentReader?.switchPageBy(delta)
    }

    override fun switchChapterBy(delta: Int) {
        viewModel.switchChapterBy(delta)
    }

    override fun openMenu() {
        viewModel.saveCurrentState(readerManager.currentReader?.getCurrentState())
        val currentMode = readerManager.currentMode ?: return
        router.showReaderConfigSheet(currentMode)
    }

    override fun openReaderSettings() {
        router.openReaderSettings()
    }

    override fun openChapters(tab: Int?) {
        if (tab == null) {
            router.showChapterPagesSheet()
        } else {
            router.showChapterPagesSheet(tab)
        }
    }

    override fun onBackClick() {
        dispatchNavigateUp()
    }

    override fun scrollBy(delta: Int, smooth: Boolean): Boolean {
        return readerManager.currentReader?.scrollBy(delta, smooth) == true
    }

    override fun toggleUiVisibility() {
        overlayController.toggleControls()
    }

    override fun isReaderResumed(): Boolean = readerManager.isReaderResumed

    override fun onBookmarkClick() {
        viewModel.toggleBookmark()
    }

    override fun onSavePageClick() {
        viewModel.saveCurrentPage(pageSaveHelper)
    }

    override fun onScrollTimerClick(isLongClick: Boolean) {
        if (isLongClick) {
            setAutoScrollActive(!scrollTimer.isActive.value)
        } else {
            overlayController.toggleAutoScroll()
        }
    }

    override fun setAutoScrollActive(isActive: Boolean) {
        if (isActive && settings.readerAutoscrollSpeed <= 0f) {
            // Until a speed is chosen the setting is zero, which never moves the page
            settings.readerAutoscrollSpeed = MIN_AUTO_SCROLL_SPEED
        }
        scrollTimer.setActive(isActive)
    }

    override fun toggleScreenOrientation() {
        if (screenOrientationHelper.toggleScreenOrientation()) {
            showMessage(
                if (screenOrientationHelper.isLocked) {
                    R.string.screen_rotation_locked
                } else {
                    R.string.screen_rotation_unlocked
                },
            )
        }
    }

    override fun switchPageTo(index: Int) {
        val pages = viewModel.getCurrentChapterPages()
        val page = pages?.getOrNull(index) ?: return
        val chapterId = viewModel.getCurrentState()?.chapterId ?: return
        onPageSelected(ReaderPage(page, index, chapterId))
    }

    private fun showMessage(@StringRes messageId: Int) {
        Snackbar.make(viewBinding.container, messageId, Snackbar.LENGTH_SHORT)
            .setAnchorView(viewBinding.bottomInset)
            .show()
    }

    private fun onUiStateChanged(pair: Pair<ReaderUiState?, ReaderUiState?>) {
        val (previous: ReaderUiState?, uiState: ReaderUiState?) = pair
        title = uiState?.mangaName ?: getString(R.string.loading_)
        if (uiState == null) {
            return
        }
        val chapterTitle = uiState.chapter.getLocalizedTitle(resources, uiState.chapterIndex)
        if (
            settings.isReaderChapterToastEnabled &&
            chapterTitle != previous?.run { chapter.getLocalizedTitle(resources, chapterIndex) } &&
            chapterTitle.isNotEmpty()
        ) {
            hud.showToast(chapterTitle, TOAST_DURATION)
        }
    }

    companion object {

        private const val TOAST_DURATION = 2000L
        private const val LOADING_TOAST_DELAY = 1500L
    }
}
