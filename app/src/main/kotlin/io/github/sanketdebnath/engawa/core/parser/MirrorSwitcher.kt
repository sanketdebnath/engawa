package io.github.sanketdebnath.engawa.core.parser

import android.util.Log
import okhttp3.OkHttpClient
import okhttp3.Request
import io.github.sanketdebnath.engawa.BuildConfig
import io.github.sanketdebnath.engawa.core.network.MangaHttpClient
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.util.MultiMutex
import org.koitharu.kotatsu.parsers.model.ParserMangaSource
import org.koitharu.kotatsu.parsers.util.await
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

class MirrorSwitcher @Inject constructor(
	private val settings: AppSettings,
	@MangaHttpClient private val okHttpClient: OkHttpClient,
) {

	// Concurrent, because different sources now switch at the same time
	private val blacklist: MutableSet<ParserMangaSource> = ConcurrentHashMap.newKeySet()
	private val mutex = MultiMutex<ParserMangaSource>()

	val isEnabled: Boolean
		get() = settings.isMirrorSwitchingEnabled

	suspend fun <T : Any> trySwitchMirror(repository: ParserMangaRepository, loader: suspend () -> T?): T? {
		val source = repository.source
		if (!isEnabled || source in blacklist) {
			return null
		}
		val availableMirrors = repository.domains
		val currentHost = repository.domain
		if (availableMirrors.size <= 1 || currentHost !in availableMirrors) {
			return null
		}
		mutex.withLock(source) {
			if (source in blacklist) {
				return null
			}
			logd { "Looking for mirrors for ${source}..." }
			var isSwitched = false
			try {
				findRedirect(repository)?.let { mirror ->
					repository.domain = mirror
					runCatchingCancellable {
						loader()?.takeIfValid()
					}.getOrNull()?.let {
						logd { "Found redirect for $source: $mirror" }
						isSwitched = true
						return it
					}
				}
				for (mirror in availableMirrors) {
					repository.domain = mirror
					runCatchingCancellable {
						loader()?.takeIfValid()
					}.getOrNull()?.let {
						logd { "Found mirror for $source: $mirror" }
						isSwitched = true
						return it
					}
				}
			} finally {
				if (!isSwitched) {
					repository.domain = currentHost // rollback
				}
			}
			blacklist.add(source)
			logd { "$source blacklisted" }
			return null
		}
	}

	suspend fun findRedirect(repository: ParserMangaRepository): String? {
		if (!isEnabled) {
			return null
		}
		val currentHost = repository.domain
		val newHost = okHttpClient.newCall(
			Request.Builder()
				.url("https://$currentHost")
				.head()
				.build(),
		).await().use {
			if (it.isSuccessful) {
				it.request.url.host
			} else {
				null
			}
		}
		return if (newHost != currentHost) {
			newHost
		} else {
			null
		}
	}

	private fun <T : Any> T.takeIfValid() = takeIf {
		when (it) {
			is Collection<*> -> it.isNotEmpty()
			else -> true
		}
	}

	private companion object {

		const val TAG = "MirrorSwitcher"

		inline fun logd(message: () -> String) {
			if (BuildConfig.DEBUG) {
				Log.d(TAG, message())
			}
		}
	}
}
