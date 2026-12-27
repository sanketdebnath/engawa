package io.github.sanketdebnath.engawa.core.network.cookies

import androidx.annotation.WorkerThread
import androidx.collection.ArrayMap
import io.github.sanketdebnath.engawa.core.prefs.KeyValueStore
import io.github.sanketdebnath.engawa.core.util.ext.printStackTraceDebug
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.HttpUrl

class PreferencesCookieJar(private val prefs: KeyValueStore) : MutableCookieJar {

	private val cache = ArrayMap<String, CookieWrapper>()
	private var isLoaded = false

	@WorkerThread
	@Synchronized
	override fun loadForRequest(url: HttpUrl): List<Cookie> {
		loadPersistent()
		val expired = HashSet<String>()
		val result = ArrayList<Cookie>()
		for ((key, cookie) in cache) {
			if (cookie.isExpired()) {
				expired += key
			} else if (cookie.cookie.matches(url)) {
				result += cookie.cookie
			}
		}
		removeAll(expired)
		return result
	}

	@WorkerThread
	@Synchronized
	override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
		// Otherwise the stored ones would replace the new ones later
		loadPersistent()
		prefs.edit {
			for (cookie in cookies) {
				val wrapped = CookieWrapper(cookie)
				val key = wrapped.key()
				cache[key] = wrapped
				if (cookie.persistent) {
					putString(key, wrapped.encode())
				}
			}
		}
	}

	@Synchronized
	@WorkerThread
	override fun removeCookies(url: HttpUrl, predicate: ((Cookie) -> Boolean)?) {
		loadPersistent()
		val toRemove = HashSet<String>()
		for ((key, cookie) in cache) {
			if (cookie.isExpired() || cookie.cookie.matches(url)) {
				if (predicate == null || predicate(cookie.cookie)) {
					toRemove += key
				}
			}
		}
		removeAll(toRemove)
	}

	override suspend fun clear(): Boolean {
		withContext(Dispatchers.IO) { clearNow() }
		return true
	}

	@Synchronized
	private fun clearNow() {
		cache.clear()
		prefs.edit { clear() }
	}

	private fun loadPersistent() {
		if (isLoaded) {
			return
		}
		for ((key, value) in prefs.all) {
			try {
				cache[key] = CookieWrapper(value as String)
			} catch (e: Exception) {
				e.printStackTraceDebug()
			}
		}
		isLoaded = true
	}

	private fun removeAll(keys: Set<String>) {
		if (keys.isEmpty()) {
			return
		}
		cache.removeAll(keys)
		prefs.edit { keys.forEach(::remove) }
	}
}
