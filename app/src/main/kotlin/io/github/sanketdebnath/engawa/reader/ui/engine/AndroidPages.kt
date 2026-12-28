package io.github.sanketdebnath.engawa.reader.ui.engine

import android.os.Build
import android.view.RoundedCorner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.davemorrissey.labs.subscaleview.DefaultOnImageEventListener
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.ExceptionResolver
import io.github.sanketdebnath.engawa.core.os.NetworkState
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayMessage
import io.github.sanketdebnath.engawa.core.util.ext.isSerializable
import io.github.sanketdebnath.engawa.reader.domain.PageLoader
import io.github.sanketdebnath.engawa.reader.domain.toColorFilter
import io.github.sanketdebnath.engawa.reader.ui.FloatingBars
import io.github.sanketdebnath.engawa.reader.ui.config.ReaderSettings
import io.github.sanketdebnath.engawa.reader.ui.config.applyBitmapConfig
import io.github.sanketdebnath.engawa.reader.ui.pager.ReaderPage
import io.github.sanketdebnath.engawa.reader.ui.pager.vm.PageState
import io.github.sanketdebnath.engawa.reader.ui.pager.vm.PageViewModel
import org.koitharu.kotatsu.parsers.util.ifZero
import java.io.IOException

@Stable
internal class AndroidPageEnvironment(
	private val loader: PageLoader,
	private val networkState: NetworkState,
	private val exceptionResolver: ExceptionResolver,
	private val settings: ReaderSettings.Producer,
	override val controls: FloatingBars,
) : PageEnvironment {

	override fun handle(page: ReaderPage, isStrip: Boolean): PageHandle = AndroidPageHandle(
		model = PageViewModel(
			loader = loader,
			settingsProducer = settings,
			networkState = networkState,
			exceptionResolver = exceptionResolver,
			isWebtoon = isStrip,
		),
		page = page,
	)

	@Composable
	override fun problemOf(error: Throwable): PageProblem {
		val resources = LocalResources.current
		return remember(error, resources) {
			PageProblem(
				// The page model waits for a connection and then loads the page itself
				text = if (error is IOException && !networkState.value) {
					resources.getString(R.string.reader_page_offline)
				} else {
					error.getDisplayMessage(resources)
				},
				retryLabel = resources.getString(
					ExceptionResolver.getResolveStringId(error).ifZero { R.string.try_again },
				),
				hasDetails = error.isSerializable(),
			)
		}
	}

	@Composable
	override fun bottomCornerRadius(isLeft: Boolean): Int {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
			return 0
		}
		val corner = if (isLeft) RoundedCorner.POSITION_BOTTOM_LEFT else RoundedCorner.POSITION_BOTTOM_RIGHT
		return LocalView.current.rootWindowInsets?.getRoundedCorner(corner)?.radius ?: 0
	}
}

@Stable
private class AndroidPageHandle(private val model: PageViewModel, override val page: ReaderPage) : PageHandle {

	private var view: PageImageView? by mutableStateOf(null)

	override val surface: PageSurface?
		get() = view

	override fun load() = model.onBind(page.toMangaPage())

	override fun retry() = model.retry(page.toMangaPage(), isFromUser = true)

	override fun showErrorDetails() = model.showErrorDetails(page.url)

	override fun close() = model.onRecycle()

	@Composable
	override fun progress(): State<PageProgress> {
		val state = model.state.collectAsStateWithLifecycle()
		return remember(state) { derivedStateOf { state.value.toProgress() } }
	}

	@Composable
	override fun Image(
		settings: ReaderSettings,
		isForeground: Boolean,
		modifier: Modifier,
		onReady: (PageSurface) -> Unit,
	) {
		val currentOnReady by rememberUpdatedState(onReady)
		AndroidView(
			factory = ::PageImageView,
			modifier = modifier,
			onReset = PageImageView::release,
			onRelease = PageImageView::release,
			update = { view = it },
		)
		val shownView = view ?: return
		LaunchedEffect(shownView, this, settings.is32BitColorsEnabled) {
			val isReloadNeeded = settings.applyBitmapConfig(shownView)
			shownView.events = object : DefaultOnImageEventListener {
				override fun onReady() = currentOnReady(shownView)

				override fun onImageLoaded() = model.onImageLoaded()

				override fun onImageLoadError(e: Throwable) = model.onImageLoadError(e)
			}
			if (isReloadNeeded) {
				(model.state.value as? PageState.Shown)?.let { shownView.setImage(it.source) }
			}
			model.state.collect { state ->
				when (state) {
					is PageState.Loaded -> shownView.setImage(state.source)
					is PageState.Loading -> if (state.preview != null && shownView.getState() == null) {
						shownView.setImage(state.preview)
					}

					is PageState.Converting, is PageState.Empty, is PageState.Error, is PageState.Shown -> Unit
				}
			}
		}
		LaunchedEffect(shownView, settings.colorFilter) {
			shownView.colorFilter = settings.colorFilter?.toColorFilter()
		}
		LaunchedEffect(shownView, isForeground, settings.isReaderOptimizationEnabled) {
			shownView.setForeground(isForeground, settings)
		}
		LaunchedEffect(this, isForeground) {
			if (isForeground && model.state.value is PageState.Error && !model.isLoading()) {
				model.retry(page.toMangaPage(), isFromUser = false)
			}
		}
	}
}

private fun PageState.toProgress(): PageProgress = when (this) {
	is PageState.Empty -> PageProgress.Loading(-1)
	is PageState.Loading -> PageProgress.Loading(progress)
	is PageState.Converting -> PageProgress.Converting
	is PageState.Loaded -> PageProgress.Preparing
	is PageState.Shown -> PageProgress.Shown
	is PageState.Error -> PageProgress.Failed(error)
}
