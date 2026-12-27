package io.github.sanketdebnath.engawa.reader.ui.colorfilter

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asComposeColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.allowRgb565
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.GlassSurface
import io.github.sanketdebnath.engawa.core.ui.compose.LocalCoverLoader
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.SwitchRow
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.ui.compose.glassSource
import io.github.sanketdebnath.engawa.core.util.ext.decodeRegion
import io.github.sanketdebnath.engawa.core.util.ext.mangaSourceExtra
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import org.koitharu.kotatsu.parsers.model.MangaPage
import io.github.sanketdebnath.engawa.reader.domain.ReaderColorFilter
import io.github.sanketdebnath.engawa.reader.domain.toColorFilter
import io.github.sanketdebnath.engawa.reader.ui.SliderRow
import kotlin.math.roundToInt

private val WideScreen = 600.dp
private val PreviewHeight = 300.dp

// Keeps the end of the content clear of the floating buttons
private val FloatingBarSpace = 112.dp

/** @param filter null when the colours are left as they are */
@Composable
fun ColorFilterScreen(
	page: MangaPage,
	filter: ReaderColorFilter?,
	isEnabled: Boolean,
	viewModel: ColorFilterConfigViewModel,
	onBack: () -> Unit,
	onDone: () -> Unit,
) {
	Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
		Box(Modifier.fillMaxSize()) {
			Column(
				Modifier
					.fillMaxSize()
					.glassSource()
					.windowInsetsPadding(WindowInsets.safeDrawing),
			) {
				Header(onBack)
				BoxWithConstraints(Modifier.weight(1f)) {
					val screenHeight = maxHeight
					if (maxWidth >= WideScreen) {
						Row(
							modifier = Modifier.padding(horizontal = 16.dp),
							horizontalArrangement = Arrangement.spacedBy(16.dp),
						) {
							Preview(
								page = page,
								filter = filter,
								modifier = Modifier
									.weight(1f)
									.height(screenHeight)
									.padding(bottom = FloatingBarSpace),
							)
							Options(
								filter = filter,
								isEnabled = isEnabled,
								viewModel = viewModel,
								modifier = Modifier
									.weight(1f)
									.verticalScroll(rememberScrollState()),
							)
						}
					} else {
						Column(
							modifier = Modifier
								.verticalScroll(rememberScrollState())
								.padding(horizontal = 16.dp),
							verticalArrangement = Arrangement.spacedBy(16.dp),
						) {
							Preview(
								page = page,
								filter = filter,
								modifier = Modifier
									.fillMaxWidth()
									.height(PreviewHeight),
							)
							Options(filter, isEnabled, viewModel, Modifier.fillMaxWidth())
						}
					}
				}
			}
			ButtonBar(isEnabled, onReset = viewModel::reset, onDone = onDone)
		}
	}
}

@Composable
private fun Header(onBack: () -> Unit) {
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.padding(horizontal = 8.dp, vertical = 4.dp),
		horizontalArrangement = Arrangement.spacedBy(4.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		HeaderButton(R.drawable.ic_arrow_back, stringResource(R.string.back), onClick = onBack)
		Text(
			text = stringResource(R.string.color_correction),
			modifier = Modifier.semantics { heading() },
			style = MaterialTheme.typography.titleLarge,
		)
	}
}

/** The same page twice. It is loaded once, and the second picture only draws it with the filter. */
@Composable
private fun Preview(page: MangaPage, filter: ReaderColorFilter?, modifier: Modifier) {
	val context = LocalContext.current
	val request = remember(page) {
		ImageRequest.Builder(context)
			.data(page)
			.mangaSourceExtra(page.source)
			.allowRgb565(false)
			.decodeRegion()
			.build()
	}
	val colorFilter = remember(filter) { filter?.toColorFilter()?.asComposeColorFilter() }
	var state by remember(page) { mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty) }
	Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
		PreviewPane(
			label = stringResource(R.string.reader_colors_before),
			state = state,
			corners = Corners.row(0, 2, 32.dp),
			modifier = Modifier.weight(1f),
		) {
			AsyncImage(
				model = request,
				contentDescription = null,
				imageLoader = LocalCoverLoader.current,
				modifier = Modifier.fillMaxSize(),
				onState = { state = it },
				contentScale = ContentScale.Crop,
			)
		}
		PreviewPane(
			label = stringResource(R.string.reader_colors_after),
			state = state,
			corners = Corners.row(1, 2, 32.dp),
			modifier = Modifier.weight(1f),
		) {
			(state as? AsyncImagePainter.State.Success)?.let { loaded ->
				Image(
					painter = loaded.painter,
					contentDescription = null,
					modifier = Modifier.fillMaxSize(),
					contentScale = ContentScale.Crop,
					colorFilter = colorFilter,
				)
			}
		}
	}
}

@Composable
private fun PreviewPane(
	label: String,
	state: AsyncImagePainter.State,
	corners: Corners,
	modifier: Modifier,
	content: @Composable BoxScope.() -> Unit,
) {
	val colors = MaterialTheme.colorScheme
	Box(
		modifier = modifier
			.fillMaxHeight()
			.clip(corners.toShape())
			.background(colors.surfaceContainerLow),
	) {
		content()
		when (state) {
			is AsyncImagePainter.State.Success -> Unit
			is AsyncImagePainter.State.Error -> Text(
				text = stringResource(R.string.reader_preview_failed),
				modifier = Modifier
					.align(Alignment.Center)
					.padding(16.dp),
				style = MaterialTheme.typography.bodyMedium,
				color = colors.onSurfaceVariant,
				textAlign = TextAlign.Center,
			)

			AsyncImagePainter.State.Empty, is AsyncImagePainter.State.Loading ->
				LoadingMark(Modifier.align(Alignment.Center))
		}
		Surface(
			modifier = Modifier
				.align(Alignment.BottomStart)
				.padding(12.dp),
			shape = RoundedCornerShape(14.dp),
			color = colors.surface,
		) {
			Text(
				text = label,
				modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
				style = MaterialTheme.typography.labelMedium,
			)
		}
	}
}

@Composable
private fun Options(
	filter: ReaderColorFilter?,
	isEnabled: Boolean,
	viewModel: ColorFilterConfigViewModel,
	modifier: Modifier,
) {
	val current = filter ?: ReaderColorFilter.EMPTY
	val rowColor = MaterialTheme.colorScheme.surfaceContainerLow
	Column(
		modifier = modifier.padding(bottom = FloatingBarSpace),
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
			SliderRow(
				title = stringResource(R.string.brightness),
				value = current.brightness,
				range = -1f..1f,
				valueText = current.brightness.toPercent(),
				corners = Corners.column(0, 2, 26.dp),
				onChange = viewModel::setBrightness,
				isEnabled = isEnabled,
				color = rowColor,
			)
			SliderRow(
				title = stringResource(R.string.contrast),
				value = current.contrast,
				range = -1f..1f,
				valueText = current.contrast.toPercent(),
				corners = Corners.column(1, 2, 26.dp),
				onChange = viewModel::setContrast,
				isEnabled = isEnabled,
				color = rowColor,
			)
		}
		Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
			SwitchRow(
				title = stringResource(R.string.book_effect),
				isChecked = current.isBookBackground,
				corners = Corners.column(0, 3, 26.dp),
				onChange = viewModel::setBookEffect,
				support = stringResource(R.string.book_effect_summary),
				isEnabled = isEnabled,
				color = rowColor,
			)
			SwitchRow(
				title = stringResource(R.string.grayscale),
				isChecked = current.isGrayscale,
				corners = Corners.column(1, 3, 26.dp),
				onChange = viewModel::setGrayscale,
				isEnabled = isEnabled,
				color = rowColor,
			)
			SwitchRow(
				title = stringResource(R.string.invert_colors),
				isChecked = current.isInverted,
				corners = Corners.column(2, 3, 26.dp),
				onChange = viewModel::setInversion,
				isEnabled = isEnabled,
				color = rowColor,
			)
		}
	}
}

@Composable
private fun BoxScope.ButtonBar(isEnabled: Boolean, onReset: () -> Unit, onDone: () -> Unit) {
	GlassSurface(
		shape = RoundedCornerShape(38.dp),
		modifier = Modifier
			.align(Alignment.BottomCenter)
			.windowInsetsPadding(WindowInsets.safeDrawing)
			.padding(horizontal = 12.dp, vertical = 12.dp)
			.widthIn(max = 480.dp),
	) {
		Row(
			modifier = Modifier.padding(8.dp),
			horizontalArrangement = Arrangement.spacedBy(4.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			TonalButton(stringResource(R.string.reset), onReset)
			PrimaryButton(stringResource(R.string.done), onDone, Modifier.weight(1f), isEnabled = isEnabled)
		}
	}
}

private fun Float.toPercent(): String = (this * 100).roundToInt().toString()
