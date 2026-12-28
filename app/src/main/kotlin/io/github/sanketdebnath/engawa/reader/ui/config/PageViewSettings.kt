package io.github.sanketdebnath.engawa.reader.ui.config

import android.graphics.Bitmap
import android.view.View
import androidx.annotation.CheckResult
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView
import com.davemorrissey.labs.subscaleview.decoder.SkiaImageDecoder
import com.davemorrissey.labs.subscaleview.decoder.SkiaImageRegionDecoder
import com.davemorrissey.labs.subscaleview.decoder.SkiaPooledImageRegionDecoder
import io.github.sanketdebnath.engawa.core.prefs.resolve
import io.github.sanketdebnath.engawa.core.util.ext.isLowRamDevice
import io.github.sanketdebnath.engawa.core.util.ext.isNightMode
import io.github.sanketdebnath.engawa.reader.domain.getBackgroundTint

val ReaderSettings.bitmapConfig: Bitmap.Config
	get() = if (is32BitColorsEnabled) Bitmap.Config.ARGB_8888 else Bitmap.Config.RGB_565

fun ReaderSettings.applyBackground(view: View) {
	view.background = background.resolve(view.context)
	view.backgroundTintList = if (background.isLight(view.resources.isNightMode)) {
		colorFilter?.getBackgroundTint()
	} else {
		null
	}
}

/** @return whether the image has to be loaded again */
@CheckResult
fun ReaderSettings.applyBitmapConfig(ssiv: SubsamplingScaleImageView): Boolean {
	val config = bitmapConfig
	return if (ssiv.regionDecoderFactory.bitmapConfig != config) {
		ssiv.regionDecoderFactory = if (ssiv.context.isLowRamDevice()) {
			SkiaImageRegionDecoder.Factory(config)
		} else {
			SkiaPooledImageRegionDecoder.Factory(config)
		}
		ssiv.bitmapDecoderFactory = SkiaImageDecoder.Factory(config)
		true
	} else {
		false
	}
}
