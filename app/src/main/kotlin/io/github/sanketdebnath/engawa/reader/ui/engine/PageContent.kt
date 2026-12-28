package io.github.sanketdebnath.engawa.reader.ui.engine

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.davemorrissey.labs.subscaleview.DefaultOnImageEventListener
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.ExceptionResolver
import io.github.sanketdebnath.engawa.core.os.NetworkState
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayMessage
import io.github.sanketdebnath.engawa.core.util.ext.isSerializable
import org.koitharu.kotatsu.parsers.util.ifZero
import io.github.sanketdebnath.engawa.reader.domain.PageLoader
import io.github.sanketdebnath.engawa.reader.ui.FloatingBars
import io.github.sanketdebnath.engawa.reader.ui.config.ReaderSettings
import io.github.sanketdebnath.engawa.reader.ui.config.applyBitmapConfig
import io.github.sanketdebnath.engawa.reader.ui.pager.ReaderPage
import io.github.sanketdebnath.engawa.reader.domain.toColorFilter
import io.github.sanketdebnath.engawa.reader.ui.pager.vm.PageState
import io.github.sanketdebnath.engawa.reader.ui.pager.vm.PageViewModel
import java.io.IOException

/** What every page needs to load itself. */
@Stable
internal class PageEnvironment(
	val loader: PageLoader,
	val networkState: NetworkState,
	val exceptionResolver: ExceptionResolver,
	val settings: ReaderSettings.Producer,
	/** Where the buttons of failed pages are. */
	val controls: FloatingBars,
)

/** One page while it is on screen or close to it. */
@Stable
internal class PageHandle(val model: PageViewModel, val page: ReaderPage) {

	var view: PageImageView? by mutableStateOf(null)

	fun retry() = model.retry(page.toMangaPage(), isFromUser = true)
}

/** Loads [page] for as long as this is composed. */
@Composable
internal fun rememberPageHandle(page: ReaderPage, environment: PageEnvironment, isStrip: Boolean): PageHandle {
	val handle = remember(page, environment, isStrip) {
		PageHandle(
			model = PageViewModel(
				loader = environment.loader,
				settingsProducer = environment.settings,
				networkState = environment.networkState,
				exceptionResolver = environment.exceptionResolver,
				isWebtoon = isStrip,
			),
			page = page,
		)
	}
	DisposableEffect(handle) {
		handle.model.onBind(page.toMangaPage())
		onDispose { handle.model.onRecycle() }
	}
	return handle
}

/**
 * @param isForeground whether the reader looks at this page now, not at one next to it
 * @param onReady the size of the image is known, or changed
 */
@Composable
internal fun PageImage(
	handle: PageHandle,
	settings: ReaderSettings,
	isForeground: Boolean,
	modifier: Modifier = Modifier,
	onReady: (PageImageView) -> Unit,
) {
	val currentOnReady by rememberUpdatedState(onReady)
	AndroidView(
		factory = ::PageImageView,
		modifier = modifier,
		onReset = PageImageView::release,
		onRelease = PageImageView::release,
		update = { handle.view = it },
	)
	val view = handle.view ?: return
	LaunchedEffect(view, handle, settings.is32BitColorsEnabled) {
		val isReloadNeeded = settings.applyBitmapConfig(view)
		view.events = object : DefaultOnImageEventListener {
			override fun onReady() = currentOnReady(view)

			override fun onImageLoaded() = handle.model.onImageLoaded()

			override fun onImageLoadError(e: Throwable) = handle.model.onImageLoadError(e)
		}
		if (isReloadNeeded) {
			(handle.model.state.value as? PageState.Shown)?.let { view.setImage(it.source) }
		}
		handle.model.state.collect { state ->
			when (state) {
				is PageState.Loaded -> view.setImage(state.source)
				is PageState.Loading -> if (state.preview != null && view.getState() == null) {
					view.setImage(state.preview)
				}

				is PageState.Converting, is PageState.Empty, is PageState.Error, is PageState.Shown -> Unit
			}
		}
	}
	LaunchedEffect(view, settings.colorFilter) {
		view.colorFilter = settings.colorFilter?.toColorFilter()
	}
	LaunchedEffect(view, isForeground, settings.isReaderOptimizationEnabled) {
		view.setForeground(isForeground, settings)
	}
	LaunchedEffect(handle, isForeground) {
		if (isForeground && handle.model.state.value is PageState.Error && !handle.model.isLoading()) {
			handle.model.retry(handle.page.toMangaPage(), isFromUser = false)
		}
	}
}

/** Progress or the reason why there is no page, in the place of the page. */
@Composable
internal fun PageStatus(handle: PageHandle, environment: PageEnvironment, state: PageState, modifier: Modifier = Modifier) {
	// The bar shows how far it is, so the text can say which page it is
	val loading = stringResource(R.string.reader_page_loading, handle.page.index + 1)
	when (state) {
		is PageState.Shown -> Unit
		is PageState.Error -> PageError(handle, environment, state.error, modifier)
		is PageState.Loading -> PageProgress(state.progress, loading, modifier)
		is PageState.Converting -> PageProgress(-1, stringResource(R.string.processing_), modifier)
		is PageState.Loaded -> PageProgress(-1, stringResource(R.string.preparing_), modifier)
		is PageState.Empty -> PageProgress(-1, loading, modifier)
	}
}

@Composable
private fun PageProgress(progress: Int, text: String, modifier: Modifier) {
	StatusPanel(modifier) {
		Column(
			modifier = Modifier.padding(24.dp),
			verticalArrangement = Arrangement.spacedBy(18.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
		) {
			val color = MaterialTheme.colorScheme.onSurface
			val track = MaterialTheme.colorScheme.secondaryContainer
			if (progress in 0..100) {
				LinearWavyProgressIndicator(
					progress = { progress / 100f },
					modifier = Modifier.width(180.dp),
					color = color,
					trackColor = track,
				)
			} else {
				LinearWavyProgressIndicator(Modifier.width(180.dp), color = color, trackColor = track)
			}
			Text(text, style = MaterialTheme.typography.titleSmall)
		}
	}
}

@Composable
private fun PageError(handle: PageHandle, environment: PageEnvironment, error: Throwable, modifier: Modifier) {
	val resources = LocalResources.current
	StatusPanel(
		modifier
			.padding(horizontal = 24.dp)
			.widthIn(max = 480.dp),
	) {
		Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
			Text(
				text = stringResource(R.string.reader_page_failed, handle.page.index + 1),
				modifier = Modifier.semantics { heading() },
				style = MaterialTheme.typography.headlineSmall.copy(fontSize = 29.sp, lineHeight = 34.sp),
			)
			Text(
				text = remember(error, resources) {
					// The page model waits for a connection and then loads the page itself
					if (error is IOException && !environment.networkState.value) {
						resources.getString(R.string.reader_page_offline)
					} else {
						error.getDisplayMessage(resources)
					}
				},
				style = MaterialTheme.typography.bodyLarge,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
			Row(
				modifier = with(environment.controls) { Modifier.floatingBar() }.fillMaxWidth(),
				horizontalArrangement = Arrangement.spacedBy(8.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				PrimaryButton(
					title = stringResource(
						ExceptionResolver.getResolveStringId(error).ifZero { R.string.try_again },
					),
					onClick = handle::retry,
					modifier = Modifier.weight(1f),
				)
				if (remember(error) { error.isSerializable() }) {
					TonalButton(
						title = stringResource(R.string.details),
						onClick = { handle.model.showErrorDetails(handle.page.url) },
					)
				}
			}
		}
	}
}

@Composable
private fun StatusPanel(modifier: Modifier, content: @Composable () -> Unit) = Surface(
	modifier = modifier,
	shape = RoundedCornerShape(32.dp),
	// Only seen as a panel where the page background differs from the theme
	color = MaterialTheme.colorScheme.surface,
	contentColor = MaterialTheme.colorScheme.onSurface,
	content = content,
)
