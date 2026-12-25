package io.github.sanketdebnath.engawa.reader.ui.engine

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PointF
import android.view.MotionEvent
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
internal class PageImageView(context: Context) : SubsamplingScaleImageView(context) {

	/** The view is reused for many pages, so the page of the moment listens here. */
	var events: OnImageEventListener? = null

	private val center = PointF()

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

	/** Fits the image to [viewWidth] and shows the part of it that starts [top] pixels down. */
	fun showStrip(top: Int, viewWidth: Int, viewHeight: Int) {
		if (!isReady || sWidth <= 0) {
			return
		}
		val fitScale = viewWidth / sWidth.toFloat()
		minimumScaleType = SCALE_TYPE_CUSTOM
		minScale = fitScale
		maxScale = fitScale
		center.set(sWidth / 2f, (viewHeight / 2f + top) / fitScale)
		setScaleAndCenter(fitScale, center)
	}
}
