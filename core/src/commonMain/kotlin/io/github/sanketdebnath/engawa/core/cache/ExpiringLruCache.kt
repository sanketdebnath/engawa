package io.github.sanketdebnath.engawa.core.cache

import io.github.sanketdebnath.engawa.core.util.SynchronizedSieveCache
import org.koitharu.kotatsu.parsers.model.MangaSource
import java.util.concurrent.TimeUnit
import io.github.sanketdebnath.engawa.core.cache.MemoryContentCache.Key as CacheKey

class ExpiringLruCache<T>(
	val maxSize: Int,
	private val lifetime: Long,
	private val timeUnit: TimeUnit,
	private val uptime: () -> Long,
) {

	private val cache = SynchronizedSieveCache<CacheKey, ExpiringValue<T>>(maxSize)

	operator fun get(key: CacheKey): T? {
		val value = cache[key] ?: return null
		if (value.isExpired) {
			cache.remove(key)
		}
		return value.get()
	}

	operator fun set(key: CacheKey, value: T) {
		cache.put(key, ExpiringValue(value, uptime() + timeUnit.toMillis(lifetime), uptime))
	}

	fun clear() {
		cache.evictAll()
	}

	fun trimToSize(size: Int) {
		cache.trimToSize(size)
	}

	fun remove(key: CacheKey) {
		cache.remove(key)
	}

	fun removeAll(source: MangaSource) {
		cache.removeIf { key, _ -> key.source == source }
	}
}
