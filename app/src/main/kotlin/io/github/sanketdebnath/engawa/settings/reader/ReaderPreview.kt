package io.github.sanketdebnath.engawa.settings.reader

import android.graphics.drawable.ColorDrawable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.ZoomMode
import io.github.sanketdebnath.engawa.core.prefs.ReaderBackground
import io.github.sanketdebnath.engawa.core.prefs.ReaderMode
import io.github.sanketdebnath.engawa.core.prefs.resolve
import io.github.sanketdebnath.engawa.core.ui.compose.LocalCoverLoader
import io.github.sanketdebnath.engawa.core.util.ext.mangaExtra
import io.github.sanketdebnath.engawa.core.util.ext.printStackTraceDebug
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import org.koitharu.kotatsu.parsers.model.Manga
import javax.inject.Inject

private const val STOP_TIMEOUT_MS = 5_000L

/** How far the reader zooms in when a page opens at its start. */
private const val START_ZOOM = 2f

@HiltViewModel
class ReaderPreviewViewModel @Inject constructor(
	historyRepository: HistoryRepository,
) : ViewModel() {

	val lastRead: StateFlow<Manga?> = historyRepository.observeLast()
		.catch { it.printStackTraceDebug() }
		.flowOn(Dispatchers.Default)
		.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)
}

/**
 * Shows how the choices below treat a page, with the cover of the last read manga as the page. The part that
 * holds it has the shape of the screen, so that the page is cut off where the reader would cut it off.
 */
@Composable
internal fun ReaderPreview(manga: Manga, mode: ReaderMode, zoomMode: ZoomMode, background: ReaderBackground) {
	val context = LocalContext.current
	val configuration = LocalConfiguration.current
	val themeColor = MaterialTheme.colorScheme.surface
	val behind = remember(background, context, themeColor) {
		(background.resolve(context) as? ColorDrawable)?.let { Color(it.color) } ?: themeColor
	}
	val screenRatio = (configuration.screenWidthDp / configuration.screenHeightDp.toFloat()).coerceAtMost(1f)
	val url = manga.largeCoverUrl ?: manga.coverUrl
	val request = remember(manga.id, url) {
		ImageRequest.Builder(context)
			.data(url)
			.mangaExtra(manga)
			.crossfade(true)
			.build()
	}
	val isRightToLeft = mode == ReaderMode.REVERSED
	val isStrip = mode == ReaderMode.WEBTOON
	// A strip has no page size of its own, it always fills the width from the top
	val scale = if (isStrip) {
		ContentScale.FillWidth
	} else {
		when (zoomMode) {
			ZoomMode.FIT_CENTER -> ContentScale.Fit
			ZoomMode.FIT_HEIGHT -> ContentScale.FillHeight
			ZoomMode.FIT_WIDTH -> ContentScale.FillWidth
			ZoomMode.KEEP_START -> ContentScale.Crop
		}
	}
	val isZoomed = !isStrip && zoomMode == ZoomMode.KEEP_START
	val alignment = when {
		isStrip -> Alignment.TopCenter
		zoomMode == ZoomMode.FIT_HEIGHT -> if (isRightToLeft) Alignment.CenterEnd else Alignment.CenterStart
		isZoomed -> if (isRightToLeft) Alignment.TopEnd else Alignment.TopStart
		else -> Alignment.Center
	}
	Box(
		modifier = Modifier
			.fillMaxWidth()
			.height(330.dp)
			.clip(RoundedCornerShape(40.dp))
			.background(behind)
			// The background can be the colour of this page, which would leave the preview without an edge
			.border(2.dp, MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(40.dp)),
		contentAlignment = Alignment.Center,
	) {
		Box(
			Modifier
				.fillMaxHeight()
				.aspectRatio(screenRatio, matchHeightConstraintsFirst = true)
				.clipToBounds(),
		) {
			AsyncImage(
				model = request,
				contentDescription = null,
				imageLoader = LocalCoverLoader.current,
				modifier = Modifier
					.fillMaxSize()
					.graphicsLayer {
						if (isZoomed) {
							scaleX = START_ZOOM
							scaleY = START_ZOOM
							transformOrigin = TransformOrigin(if (isRightToLeft) 1f else 0f, 0f)
						}
					},
				contentScale = scale,
				alignment = alignment,
			)
		}
		Surface(
			modifier = Modifier
				.align(Alignment.BottomStart)
				.padding(14.dp),
			shape = CircleShape,
			color = MaterialTheme.colorScheme.surfaceContainerHigh,
			contentColor = MaterialTheme.colorScheme.onSurface,
		) {
			Text(
				text = stringResource(R.string.reader_preview),
				modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
				style = MaterialTheme.typography.labelLarge,
			)
		}
	}
}
