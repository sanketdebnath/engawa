package io.github.sanketdebnath.engawa.core.prefs

import androidx.annotation.FloatRange
import io.github.sanketdebnath.engawa.core.model.ZoomMode
import io.github.sanketdebnath.engawa.reader.domain.ReaderColorFilter
import org.koitharu.kotatsu.parsers.util.find
import java.util.EnumSet

/** The part of [AppSettings] that the reader follows. */
abstract class ReaderPreferences(protected val prefs: KeyValueStore) {

	var isReaderDoubleOnLandscape: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_READER_DOUBLE_PAGES, false)
		set(value) = prefs.edit { putBoolean(AppSettings.KEY_READER_DOUBLE_PAGES, value) }

	var isReaderDoubleOnFoldable: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_READER_DOUBLE_FOLDABLE, false)
		set(value) = prefs.edit { putBoolean(AppSettings.KEY_READER_DOUBLE_FOLDABLE, value) }

	@get:FloatRange(0.0, 1.0)
	var readerDoublePagesSensitivity: Float
		get() = prefs.getFloat(AppSettings.KEY_READER_DOUBLE_PAGES_SENSITIVITY, 0.5f)
		set(@FloatRange(0.0, 1.0) value) = prefs.edit {
			putFloat(AppSettings.KEY_READER_DOUBLE_PAGES_SENSITIVITY, value)
		}

	/** A number that Android defines, which is negative while nothing was chosen. */
	val readerScreenOrientation: Int
		get() = prefs.getString(AppSettings.KEY_READER_ORIENTATION, null)?.toIntOrNull() ?: -1

	val isReaderVolumeButtonsEnabled: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_READER_VOLUME_BUTTONS, false)

	val isReaderZoomButtonsEnabled: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_READER_ZOOM_BUTTONS, false)

	val isReaderControlAlwaysLTR: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_READER_CONTROL_LTR, false)

	val isReaderNavigationInverted: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_READER_NAVIGATION_INVERTED, false)

	val isReaderFullscreenEnabled: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_READER_FULLSCREEN, true)

	val isReaderOptimizationEnabled: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_READER_OPTIMIZE, false)

	val isNewReaderEngine: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_READER_NEW_ENGINE, true)

	val readerControls: Set<ReaderControl>
		get() = prefs.getStringSet(AppSettings.KEY_READER_CONTROLS, null)
			?.mapNotNullTo(EnumSet.noneOf(ReaderControl::class.java)) { ReaderControl.entries.find(it) }
			?: ReaderControl.DEFAULT

	val readerAnimation: ReaderAnimation
		get() = prefs.getEnumValue(AppSettings.KEY_READER_ANIMATION, ReaderAnimation.DEFAULT)

	val readerBackground: ReaderBackground
		get() = prefs.getEnumValue(AppSettings.KEY_READER_BACKGROUND, ReaderBackground.DEFAULT)

	val defaultReaderMode: ReaderMode
		get() = prefs.getEnumValue(AppSettings.KEY_READER_MODE, ReaderMode.STANDARD)

	val isReaderModeDetectionEnabled: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_READER_MODE_DETECT, true)

	val isReaderMultiTaskEnabled: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_READER_MULTITASK, false)

	val zoomMode: ZoomMode
		get() = prefs.getEnumValue(AppSettings.KEY_ZOOM_MODE, ZoomMode.FIT_CENTER)

	val isPagesNumbersEnabled: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_PAGES_NUMBERS, false)

	val isReaderBarEnabled: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_READER_BAR, true)

	val isReaderBarTransparent: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_READER_BAR_TRANSPARENT, true)

	val isReaderChapterToastEnabled: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_READER_CHAPTER_TOAST, true)

	val isReaderKeepScreenOn: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_READER_SCREEN_ON, true)

	var readerColorFilter: ReaderColorFilter?
		get() = runCatching {
			ReaderColorFilter(
				brightness = prefs.getFloat(AppSettings.KEY_CF_BRIGHTNESS, ReaderColorFilter.EMPTY.brightness),
				contrast = prefs.getFloat(AppSettings.KEY_CF_CONTRAST, ReaderColorFilter.EMPTY.contrast),
				isInverted = prefs.getBoolean(AppSettings.KEY_CF_INVERTED, ReaderColorFilter.EMPTY.isInverted),
				isGrayscale = prefs.getBoolean(AppSettings.KEY_CF_GRAYSCALE, ReaderColorFilter.EMPTY.isGrayscale),
				isBookBackground = prefs.getBoolean(AppSettings.KEY_CF_BOOK, ReaderColorFilter.EMPTY.isBookBackground),
			).takeUnless { it.isEmpty }
		}.getOrNull()
		set(value) {
			prefs.edit {
				if (value != null) {
					putFloat(AppSettings.KEY_CF_BRIGHTNESS, value.brightness)
					putFloat(AppSettings.KEY_CF_CONTRAST, value.contrast)
					putBoolean(AppSettings.KEY_CF_INVERTED, value.isInverted)
					putBoolean(AppSettings.KEY_CF_GRAYSCALE, value.isGrayscale)
					putBoolean(AppSettings.KEY_CF_BOOK, value.isBookBackground)
				} else {
					remove(AppSettings.KEY_CF_BRIGHTNESS)
					remove(AppSettings.KEY_CF_CONTRAST)
					remove(AppSettings.KEY_CF_INVERTED)
					remove(AppSettings.KEY_CF_GRAYSCALE)
					remove(AppSettings.KEY_CF_BOOK)
				}
			}
		}

	val isWebtoonZoomEnabled: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_WEBTOON_ZOOM, true)

	var isWebtoonGapsEnabled: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_WEBTOON_GAPS, false)
		set(value) = prefs.edit { putBoolean(AppSettings.KEY_WEBTOON_GAPS, value) }

	var isWebtoonPullGestureEnabled: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_WEBTOON_PULL_GESTURE, false)
		set(value) = prefs.edit { putBoolean(AppSettings.KEY_WEBTOON_PULL_GESTURE, value) }

	@get:FloatRange(from = 0.0, to = 0.5)
	val defaultWebtoonZoomOut: Float
		get() = prefs.getInt(AppSettings.KEY_WEBTOON_ZOOM_OUT, 0).coerceIn(0, 50) / 100f

	@get:FloatRange(from = 0.0, to = 1.0)
	var readerAutoscrollSpeed: Float
		get() = prefs.getFloat(AppSettings.KEY_READER_AUTOSCROLL_SPEED, 0f)
		set(@FloatRange(from = 0.0, to = 1.0) value) = prefs.edit {
			putFloat(AppSettings.KEY_READER_AUTOSCROLL_SPEED, value)
		}

	var isReaderAutoscrollFabVisible: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_READER_AUTOSCROLL_FAB, true)
		set(value) = prefs.edit { putBoolean(AppSettings.KEY_READER_AUTOSCROLL_FAB, value) }

	/** Whether pages are loaded ahead. */
	val pagesPreloadPolicy: NetworkPolicy
		get() = NetworkPolicy.from(prefs.getString(AppSettings.KEY_PAGES_PRELOAD, null), NetworkPolicy.NON_METERED)

	val is32BitColorsEnabled: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_32BIT_COLOR, false)

	val isPagesSavingAskEnabled: Boolean
		get() = prefs.getBoolean(AppSettings.KEY_PAGES_SAVE_ASK, true)

	/** The address of the folder, in the form of the system. */
	var pagesSaveLocation: String?
		get() = prefs.getString(AppSettings.KEY_PAGES_SAVE_DIR, null)
		set(value) = prefs.edit { putString(AppSettings.KEY_PAGES_SAVE_DIR, value) }

	fun isPagesCropEnabled(mode: ReaderMode): Boolean {
		val needle = if (mode == ReaderMode.WEBTOON) READER_CROP_WEBTOON else READER_CROP_PAGED
		return needle in prefs.getStringSet(AppSettings.KEY_READER_CROP, null).orEmpty()
	}

	private companion object {

		const val READER_CROP_PAGED = "1"
		const val READER_CROP_WEBTOON = "2"
	}
}
