package io.github.sanketdebnath.engawa.core.parser

import android.app.Application
import android.os.SystemClock
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.sanketdebnath.engawa.core.cache.CacheTrimmer
import io.github.sanketdebnath.engawa.core.cache.MemoryContentCache
import io.github.sanketdebnath.engawa.core.model.LocalMangaSource
import io.github.sanketdebnath.engawa.core.model.TestMangaSource
import io.github.sanketdebnath.engawa.core.network.MangaHttpClient
import io.github.sanketdebnath.engawa.core.parser.external.ExternalMangaRepository
import io.github.sanketdebnath.engawa.core.parser.external.ExternalMangaSource
import io.github.sanketdebnath.engawa.core.parser.external.isAvailable
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.util.ext.isLowRamDevice
import io.github.sanketdebnath.engawa.core.util.ext.processLifecycleScope
import io.github.sanketdebnath.engawa.local.data.LocalMangaRepository
import okhttp3.OkHttpClient
import org.koitharu.kotatsu.parsers.MangaLoaderContext
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SourcesModule {

	@Provides
	@Singleton
	fun provideContentCache(application: Application): MemoryContentCache = MemoryContentCache(
		scope = processLifecycleScope,
		isLowRam = application.isLowRamDevice(),
		uptime = SystemClock::elapsedRealtime,
	).also { application.registerComponentCallbacks(CacheTrimmer(it)) }

	@Provides
	@Singleton
	fun provideMangaRepositoryFactory(
		application: Application,
		settings: AppSettings,
		@MangaHttpClient httpClient: OkHttpClient,
		localMangaRepository: LocalMangaRepository,
		loaderContext: MangaLoaderContext,
		contentCache: MemoryContentCache,
	) = MangaRepository.Factory(loaderContext, contentCache, MirrorSwitcher(settings, httpClient)) { source ->
		when (source) {
			LocalMangaSource -> localMangaRepository
			TestMangaSource -> TestMangaRepository(loaderContext, contentCache)
			is ExternalMangaSource -> if (source.isAvailable(application)) {
				ExternalMangaRepository(application.contentResolver, source, contentCache)
			} else {
				EmptyMangaRepository(source)
			}

			else -> null
		}
	}
}
