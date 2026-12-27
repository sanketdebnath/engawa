package io.github.sanketdebnath.engawa.reader.ui

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Rect
import android.os.BatteryManager
import android.os.Build
import android.view.RoundedCorner
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.util.ext.isNightMode
import io.github.sanketdebnath.engawa.core.util.ext.printStackTraceDebug
import org.koitharu.kotatsu.parsers.util.format
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private const val BACKGROUND_ALPHA = 180 / 255f

/** Wide enough to carry the letters over a busy or a bright page. */
private val OutlineWidth = 2.dp

private val BarPadding = 6.dp

/** Chapter, page and progress above the page, and in fullscreen also the battery and the clock. */
@Composable
fun ReaderInfoBar(viewModel: ReaderViewModel, controller: ReaderOverlayController) {
	val context = LocalContext.current
	val colors = MaterialTheme.colorScheme
	val settings by viewModel.readerSettingsProducer.collectAsStateWithLifecycle()
	val isTransparent by viewModel.isInfoBarTransparent.collectAsStateWithLifecycle()
	// The bar is read against the page, which does not have to match the theme
	val isNight = context.resources.isNightMode
	val isInverted = settings.background.isLight(isNight) == isNight
	val textColor = if (isInverted) colors.inverseOnSurface else colors.onSurface
	val background = if (isInverted) colors.inverseSurface else colors.surface
	val outline = if (isTransparent) background else null
	val style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 14.sp)

	BoxWithConstraints(Modifier.fillMaxWidth()) {
		val insets = rememberCornerInsets(constraints.maxWidth, controller)
		val density = LocalDensity.current
		Row(
			modifier = with(density) {
				Modifier
					.fillMaxWidth()
					.background(if (isTransparent) Color.Transparent else background.copy(alpha = BACKGROUND_ALPHA))
					.absolutePadding(
						left = insets.left.toDp() + BarPadding,
						// Without a status bar the letters still need room below the edge of the screen
						top = insets.top.toDp() + maxOf(controller.statusBarHeight.toDp(), BarPadding),
						right = insets.right.toDp() + BarPadding,
						bottom = BarPadding,
					)
			},
			horizontalArrangement = Arrangement.spacedBy(8.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			// Gives way and wraps at large font sizes, instead of running into the clock
			Box(Modifier.weight(1f)) {
				val width = insets.textWidth?.let { with(density) { it.toDp() } } ?: Dp.Unspecified
				Position(viewModel, style, textColor, outline, Modifier.widthIn(max = width))
			}
			if (controller.isTimeVisible) {
				SystemState(style, textColor, outline)
			}
		}
	}
}

@SuppressLint("StringFormatMatches")
@Composable
private fun Position(viewModel: ReaderViewModel, style: TextStyle, color: Color, outline: Color?, modifier: Modifier) {
	val uiState by viewModel.uiState.collectAsStateWithLifecycle()
	val text = uiState?.let { state ->
		val position = stringResource(
			R.string.reader_info_pattern,
			state.chapterNumber,
			state.chaptersTotal,
			state.currentPage + 1,
			state.totalPages,
		)
		if (state.percent in 0f..1f) {
			position + "     " + stringResource(R.string.percent_string_pattern, (state.percent * 100).format())
		} else {
			position
		}
	}.orEmpty()
	OutlinedText(text, style, color, outline, modifier, maxLines = 2)
}

@Composable
private fun SystemState(style: TextStyle, color: Color, outline: Color?) {
	val context = LocalContext.current
	val timeFormat = remember { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT) }
	var time by remember { mutableStateOf(timeFormat.format(LocalTime.now())) }
	var battery by remember { mutableStateOf<Int?>(null) }
	DisposableEffect(context) {
		val receiver = object : BroadcastReceiver() {
			override fun onReceive(context: Context, intent: Intent) {
				val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
				val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
				if (level != -1 && scale != -1) {
					battery = level * 100 / scale
				}
				time = timeFormat.format(LocalTime.now())
			}
		}
		ContextCompat.registerReceiver(
			context,
			receiver,
			IntentFilter().apply {
				addAction(Intent.ACTION_TIME_TICK)
				addAction(Intent.ACTION_BATTERY_CHANGED)
			},
			ContextCompat.RECEIVER_EXPORTED,
		)
		onDispose { context.unregisterReceiver(receiver) }
	}
	Row(verticalAlignment = Alignment.CenterVertically) {
		battery?.let { level ->
			val size = with(LocalDensity.current) { style.fontSize.toDp() }
			val icon = painterResource(R.drawable.ic_battery_outline)
			Box(Modifier.size(size)) {
				if (outline != null) {
					val grown = (size + OutlineWidth) / size
					Icon(icon, contentDescription = null, Modifier.size(size).scale(grown), tint = outline)
					Icon(icon, contentDescription = null, Modifier.size(size).scale(1f / grown), tint = outline)
				}
				Icon(icon, contentDescription = null, Modifier.size(size), tint = color)
			}
			OutlinedText(
				text = stringResource(R.string.percent_string_pattern, level.toString()),
				style = style,
				color = color,
				outline = outline,
			)
			Spacer(Modifier.width(size * 0.6f))
		}
		OutlinedText(time, style, color, outline)
	}
}

/** Letters with an edge in the opposite colour stay legible on a page when there is no background. */
@Composable
private fun OutlinedText(
	text: String,
	style: TextStyle,
	color: Color,
	outline: Color?,
	modifier: Modifier = Modifier,
	maxLines: Int = 1,
) {
	Box(modifier) {
		if (outline != null) {
			Text(
				text = text,
				modifier = Modifier.clearAndSetSemantics { },
				color = outline,
				style = style.copy(
					drawStyle = Stroke(with(LocalDensity.current) { OutlineWidth.toPx() }, join = StrokeJoin.Round),
				),
				maxLines = maxLines,
				overflow = TextOverflow.Ellipsis,
			)
		}
		Text(text, color = color, style = style, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
	}
}

/** @param textWidth how far the text on the start side may reach before a camera, null without one there */
private data class CornerInsets(val left: Int, val top: Int, val right: Int, val textWidth: Int?)

/** Keeps the text out of the rounded corners and the camera cutout, which fullscreen reaches into. */
@Composable
private fun rememberCornerInsets(width: Int, controller: ReaderOverlayController): CornerInsets {
	val view = LocalView.current
	val edge = with(LocalDensity.current) { BarPadding.roundToPx() }
	val configuration = LocalConfiguration.current
	return remember(view, width, edge, configuration, controller.safeInsets) {
		view.cornerInsets(width, edge)
	}
}

private fun View.cornerInsets(width: Int, edge: Int): CornerInsets {
	val start = systemUiDimension("status_bar_padding_start").coerceAtLeast(0)
	val end = systemUiDimension("status_bar_padding_end").coerceAtLeast(0)
	val isRtl = layoutDirection == View.LAYOUT_DIRECTION_RTL
	var left = if (isRtl) end else start
	var right = if (isRtl) start else end
	val top = minOf(left, right)
	val insets = rootWindowInsets
	if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && insets != null) {
		left += insets.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius ?: 0
		right += insets.getRoundedCorner(RoundedCorner.POSITION_TOP_RIGHT)?.radius ?: 0
	} else {
		val corner = systemUiDimension("rounded_corner_content_padding")
		left += corner
		right += corner
	}
	val cutout = insets?.let { WindowInsetsCompat.toWindowInsetsCompat(it).displayCutout }
	val inTheWay = ArrayList<Rect>(1)
	for (rect in cutout?.boundingRects.orEmpty()) {
		val isAtLeft = rect.left <= edge
		val isAtRight = rect.right >= width - edge
		if (isAtLeft) {
			left += rect.width()
		}
		if (isAtRight) {
			right += rect.width()
		}
		// A camera between the edges, at the top: the start text has to end before it
		if (!isAtLeft && !isAtRight && rect.top <= edge) {
			inTheWay.add(rect)
		}
	}
	val textWidth = inTheWay.minOfOrNull {
		if (isRtl) width - it.right - right - edge else it.left - left - edge
	}
	return CornerInsets(left, top, right, textWidth?.takeIf { it > 0 })
}

@SuppressLint("DiscouragedApi")
private fun View.systemUiDimension(name: String): Int = runCatching {
	val resources = context.packageManager.getResourcesForApplication("com.android.systemui")
	resources.getDimensionPixelOffset(resources.getIdentifier(name, "dimen", "com.android.systemui"))
}.onFailure {
	it.printStackTraceDebug()
}.getOrDefault(0)
