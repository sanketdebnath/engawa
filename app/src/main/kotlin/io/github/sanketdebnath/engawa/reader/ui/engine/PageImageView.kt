package io.github.sanketdebnath.engawa.reader.ui.engine

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PointF
import android.view.MotionEvent
import androidx.compose.ui.geometry.Offset
import com.davemorrissey.labs.subscaleview.DefaultOnImageEventListener
import com.davemorrissey.labs.subscaleview.OnImageEventListener
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView
import io.github.sanketdebnath.engawa.BuildConfig
import io.github.sanketdebnath.engawa.core.util.ext.isLowRamDevice
import io.github.sanketdebnath.engawa.reader.ui.config.ReaderSettings

private const val DOWN_SAMPLING_DEBUG = 32
private const val DOWN_SAMPLING_LOW_RAM = 8
private const val DOWN_SAMPLING_DEFAULT = 4

/**
 * Decodes a page in tiles, only as sharp and as much of it as is visible. It never handles touches: gestures belong to
 * the composables around it, which know whether the page moves or gets turned.
 */
internal class PageImageView(context: Context) : SubsamplingScaleImageView(context), PageSurface {

	/** The view is reused for many pages, so the page of the moment listens here. */
	var events: OnImageEventListener? = null

	private val centerPoint = PointF()

	override val hasImage: Boolean
		get() = isReady

	override val imageWidth: Int
		get() = sWidth

	override val imageHeight: Int
		get() = sHeight

	override val viewWidth: Int
		get() = width

	override val viewHeight: Int
		get() = height

	override val imageScale: Float
		get() = scale

	override val imageCenter: Offset?
		get() = getCenter()?.let { Offset(it.x, it.y) }

	init {
		isEagerLoadingEnabled = !context.isLowRamDevice()
		isFocusable = false
		addOnImageEventListener(
			object : DefaultOnImageEventListener {
				override fun onReady() {
					events?.onReady()
				}

				override fun onImageLoaded() {
					events?.onImageLoaded()
				}

				override fun onImageLoadError(e: Throwable) {
					events?.onImageLoadError(e)
				}
			},
		)
	}

	@SuppressLint("ClickableViewAccessibility")
	override fun onTouchEvent(event: MotionEvent): Boolean = false

	fun release() {
		events = null
		recycle()
	}

	/** Pages in the background can take less memory. */
	fun setForeground(isForeground: Boolean, settings: ReaderSettings) {
		downSampling = when {
			isForeground || !settings.isReaderOptimizationEnabled -> 1
			BuildConfig.DEBUG -> DOWN_SAMPLING_DEBUG
			context.isLowRamDevice() -> DOWN_SAMPLING_LOW_RAM
			else -> DOWN_SAMPLING_DEFAULT
		}
	}

	override fun limitScale(min: Float, max: Float) {
		maxScale = max
		minimumScaleType = SCALE_TYPE_CUSTOM
		minScale = min
	}

	override fun showAt(scale: Float, x: Float, y: Float) {
		centerPoint.set(x, y)
		setScaleAndCenter(scale, centerPoint)
	}

	override fun showStrip(top: Int, viewWidth: Int, viewHeight: Int) {
		if (!isReady || sWidth <= 0) {
			return
		}
		val fitScale = viewWidth / sWidth.toFloat()
		limitScale(fitScale, fitScale)
		showAt(fitScale, sWidth / 2f, (viewHeight / 2f + top) / fitScale)
	}
}
