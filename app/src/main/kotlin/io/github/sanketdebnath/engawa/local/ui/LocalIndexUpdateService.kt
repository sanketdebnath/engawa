package io.github.sanketdebnath.engawa.local.ui

import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.core.ui.CoroutineIntentService
import io.github.sanketdebnath.engawa.local.data.index.LocalMangaIndex
import javax.inject.Inject

@AndroidEntryPoint
class LocalIndexUpdateService : CoroutineIntentService() {

	@Inject
	lateinit var localMangaIndex: LocalMangaIndex

	override suspend fun IntentJobContext.processIntent(intent: Intent) {
		localMangaIndex.update()
	}

	override fun IntentJobContext.onError(error: Throwable) = Unit
}
