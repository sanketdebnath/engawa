package io.github.sanketdebnath.engawa.core.cache

import android.content.ComponentCallbacks2
import android.content.res.Configuration

/** Empties the [cache] when Android asks for memory back. */
class CacheTrimmer(private val cache: MemoryContentCache) : ComponentCallbacks2 {

	override fun onConfigurationChanged(newConfig: Configuration) = Unit

	override fun onLowMemory() = Unit

	override fun onTrimMemory(level: Int) = when (level) {
		ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL,
		ComponentCallbacks2.TRIM_MEMORY_COMPLETE,
		ComponentCallbacks2.TRIM_MEMORY_MODERATE -> cache.clear()

		ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN,
		ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW,
		ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> cache.trimToOne()

		else -> cache.trimToHalf()
	}
}
