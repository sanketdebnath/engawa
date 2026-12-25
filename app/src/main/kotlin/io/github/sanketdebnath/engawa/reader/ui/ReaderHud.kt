package io.github.sanketdebnath.engawa.reader.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.EngawaTheme
import io.github.sanketdebnath.engawa.core.ui.compose.GLASS_FILL_OVER_PAGES
import io.github.sanketdebnath.engawa.core.ui.compose.GlassSurface
import io.github.sanketdebnath.engawa.core.ui.compose.LocalGlassFill
import io.github.sanketdebnath.engawa.databinding.ActivityReaderBinding

/** A website has ten seconds to answer, so this comes well before the error. */
private const val SLOW_LOADING_MILLIS = 4_000L

/** The message and the first loading, which the activity decides on. */
class ReaderHudState {

	var isLoading by mutableStateOf(false)

	var toast by mutableStateOf<Toast?>(null)
		private set

	/** @param duration 0 keeps the message until [hideToast] */
	fun showToast(message: String, duration: Long = 0L) {
		toast = Toast(message, duration)
	}

	fun hideToast() {
		toast = null
	}

	// Not a data class: the same message shown again starts its time anew
	class Toast(val message: String, val duration: Long)
}

/**
 * Each floating piece has a view of its own, only as large as what it shows, so that the rest of the screen
 * stays with the page. They are apart from the chrome, which refuses the focus while its controls are hidden.
 */
fun ActivityReaderBinding.setUpReaderViews(
	imageLoader: ImageLoader,
	glassState: HazeState?,
	sources: ReaderChromeSources,
	controller: ReaderOverlayController,
	state: ReaderHudState,
	listener: ReaderChromeListener,
	onZoomIn: () -> Unit,
	onZoomOut: () -> Unit,
) {
	fun ComposeView.setReaderContent(content: @Composable () -> Unit) = setContent {
		EngawaTheme(imageLoader, glassState) {
			CompositionLocalProvider(LocalGlassFill provides GLASS_FILL_OVER_PAGES, content = content)
		}
	}
	chrome.setReaderContent { ReaderChrome(controller, sources, listener) }
	infoBar.setReaderContent { ReaderInfoBar(sources.viewModel, controller) }
	cornerControls.setReaderContent { CornerButtons(sources.viewModel, controller, listener, onZoomIn, onZoomOut) }
	toastView.setReaderContent { ReaderToast(state) }
	layoutLoading.setReaderContent { FirstLoading(state.isLoading) }
}

@Composable
private fun CornerButtons(
	viewModel: ReaderViewModel,
	controller: ReaderOverlayController,
	listener: ReaderChromeListener,
	onZoomIn: () -> Unit,
	onZoomOut: () -> Unit,
) {
	val isZoomShown by viewModel.isZoomControlsEnabled.collectAsStateWithLifecycle()
	Column(
		verticalArrangement = Arrangement.spacedBy(8.dp),
		horizontalAlignment = Alignment.End,
	) {
		AnimatedVisibility(controller.isTimerButtonShown, enter = fadeIn(), exit = fadeOut()) {
			CornerButton(R.drawable.ic_timelapse, stringResource(R.string.automatic_scroll)) {
				listener.onScrollTimerClick(isLongClick = false)
			}
		}
		if (isZoomShown) {
			CornerButton(R.drawable.ic_zoom_in, stringResource(R.string.zoom_in), onZoomIn)
			CornerButton(R.drawable.ic_zoom_out, stringResource(R.string.zoom_out), onZoomOut)
		}
	}
}

@Composable
private fun CornerButton(@DrawableRes icon: Int, label: String, onClick: () -> Unit) {
	GlassSurface(CircleShape) {
		ReaderButton(icon, label, onClick)
	}
}

@Composable
private fun ReaderToast(state: ReaderHudState) {
	val toast = state.toast
	LaunchedEffect(toast) {
		if (toast != null && toast.duration > 0L) {
			delay(toast.duration)
			state.hideToast()
		}
	}
	// The words stay while the message fades out
	var message by remember { mutableStateOf("") }
	if (toast != null) {
		message = toast.message
	}
	AnimatedVisibility(toast != null, enter = fadeIn(), exit = fadeOut()) {
		// Not a Surface, which would take the touches meant for the page
		Text(
			text = message,
			modifier = Modifier
				.clip(CircleShape)
				.background(MaterialTheme.colorScheme.surfaceContainerHigh)
				.padding(horizontal = 14.dp, vertical = 8.dp),
			color = MaterialTheme.colorScheme.onSurface,
			style = MaterialTheme.typography.bodySmall,
			maxLines = 1,
			overflow = TextOverflow.Ellipsis,
		)
	}
}

/** Shown until there is a page. The ground is only seen over a page background that differs from the theme. */
@Composable
private fun FirstLoading(isShown: Boolean) {
	val colors = MaterialTheme.colorScheme
	var isSlow by remember(isShown) { mutableStateOf(false) }
	LaunchedEffect(isShown) {
		delay(SLOW_LOADING_MILLIS)
		isSlow = isShown
	}
	AnimatedVisibility(isShown, enter = fadeIn(), exit = fadeOut()) {
		Box(
			Modifier
				.clip(RoundedCornerShape(32.dp))
				.background(colors.surface)
				.padding(24.dp),
		) {
			Column(
				verticalArrangement = Arrangement.spacedBy(18.dp),
				horizontalAlignment = Alignment.CenterHorizontally,
			) {
				LinearWavyProgressIndicator(
					modifier = Modifier.width(180.dp),
					color = colors.onSurface,
					trackColor = colors.secondaryContainer,
				)
				Text(
					text = stringResource(R.string.loading_),
					color = colors.onSurface,
					style = MaterialTheme.typography.titleSmall,
				)
				if (isSlow) {
					Text(
						text = stringResource(R.string.reader_loading_slow),
						modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
						color = colors.onSurfaceVariant,
						style = MaterialTheme.typography.bodyMedium,
					)
				}
			}
		}
	}
}
