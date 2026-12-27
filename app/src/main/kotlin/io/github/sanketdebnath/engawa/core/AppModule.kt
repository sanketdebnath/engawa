package io.github.sanketdebnath.engawa.core

import android.app.Application
import android.content.Context
import android.os.Build
import android.provider.SearchRecentSuggestions
import android.text.Html
import androidx.collection.arraySetOf
import androidx.core.content.ContextCompat
import androidx.room.InvalidationTracker
import androidx.work.WorkManager
import coil3.ImageLoader
import coil3.Uri
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.fetch.Fetcher
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.intercept.Interceptor
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.allowRgb565
import coil3.svg.SvgDecoder
import coil3.util.DebugLogger
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.ElementsIntoSet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import okhttp3.OkHttpClient
import io.github.sanketdebnath.engawa.BuildConfig
import io.github.sanketdebnath.engawa.backups.domain.BackupObserver
import io.github.sanketdebnath.engawa.core.db.MangaDatabase
import io.github.sanketdebnath.engawa.core.exceptions.resolve.CaptchaHandler
import io.github.sanketdebnath.engawa.core.image.AvifImageDecoder
import io.github.sanketdebnath.engawa.core.image.CbzFetcher
import io.github.sanketdebnath.engawa.core.image.MangaSourceHeaderInterceptor
import io.github.sanketdebnath.engawa.core.network.MangaHttpClient
import io.github.sanketdebnath.engawa.core.network.imageproxy.ImageProxyInterceptor
import io.github.sanketdebnath.engawa.core.os.AppShortcutManager
import io.github.sanketdebnath.engawa.core.os.NetworkState
import io.github.sanketdebnath.engawa.core.parser.MangaLoaderContextImpl
import io.github.sanketdebnath.engawa.core.parser.favicon.FaviconFetcher
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.ui.image.CoilImageGetter
import io.github.sanketdebnath.engawa.core.ui.util.ActivityRecreationHandle
import io.github.sanketdebnath.engawa.core.util.FileSize
import io.github.sanketdebnath.engawa.core.util.ext.connectivityManager
import io.github.sanketdebnath.engawa.core.util.ext.isLowRamDevice
import io.github.sanketdebnath.engawa.details.ui.pager.pages.MangaPageFetcher
import io.github.sanketdebnath.engawa.details.ui.pager.pages.MangaPageKeyer
import io.github.sanketdebnath.engawa.local.data.CacheDir
import io.github.sanketdebnath.engawa.local.data.FaviconCache
import io.github.sanketdebnath.engawa.local.data.LocalStorageCache
import io.github.sanketdebnath.engawa.local.data.LocalStorageChanges
import io.github.sanketdebnath.engawa.local.data.PageCache
import io.github.sanketdebnath.engawa.local.domain.model.LocalManga
import io.github.sanketdebnath.engawa.main.domain.CoverRestoreInterceptor
import io.github.sanketdebnath.engawa.main.ui.protect.AppProtectHelper
import io.github.sanketdebnath.engawa.main.ui.protect.ScreenshotPolicyHelper
import org.koitharu.kotatsu.parsers.MangaLoaderContext
import org.koitharu.kotatsu.parsers.model.MangaPage
import io.github.sanketdebnath.engawa.search.ui.MangaSuggestionsProvider
import io.github.sanketdebnath.engawa.stats.data.StatsRepository
import io.github.sanketdebnath.engawa.sync.domain.SyncController
import io.github.sanketdebnath.engawa.widget.WidgetUpdater
import javax.inject.Provider
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
interface AppModule {

	@Binds
	fun bindMangaLoaderContext(mangaLoaderContextImpl: MangaLoaderContextImpl): MangaLoaderContext

	@Binds
	fun bindImageGetter(coilImageGetter: CoilImageGetter): Html.ImageGetter

	companion object {

		@Provides
		@LocalizedAppContext
		fun provideLocalizedContext(
			@ApplicationContext context: Context,
		): Context = ContextCompat.getContextForLanguage(context)

		@Provides
		@Singleton
		fun provideAppSettings(@ApplicationContext context: Context): AppSettings = AppSettings(context)

		@Provides
		@Singleton
		fun provideNetworkState(
			@ApplicationContext context: Context,
			settings: AppSettings,
		) = NetworkState(context.connectivityManager, settings)

		@Provides
		@Singleton
		fun provideMangaDatabase(
			@ApplicationContext context: Context,
		): MangaDatabase = MangaDatabase(context)

		@Provides
		fun provideStatsRepository(db: MangaDatabase) = StatsRepository(db)

		@Provides
		@Singleton
		fun provideCoil(
			@LocalizedAppContext context: Context,
			@MangaHttpClient okHttpClientProvider: Provider<OkHttpClient>,
			faviconFetcherFactoryProvider: Provider<FaviconFetcher.Factory>,
			imageProxyInterceptor: ImageProxyInterceptor,
			pageFetcherFactoryProvider: Provider<MangaPageFetcher.Factory>,
			coverRestoreInterceptorProvider: Provider<CoverRestoreInterceptor>,
			networkStateProvider: Provider<NetworkState>,
			captchaHandler: CaptchaHandler,
		): ImageLoader {
			val diskCacheFactory = {
				val rootDir = context.externalCacheDir ?: context.cacheDir
				DiskCache.Builder()
					.directory(rootDir.resolve(CacheDir.THUMBS.dir))
					.build()
			}
			val okHttpClientLazy = lazy {
				okHttpClientProvider.get().newBuilder().cache(null).build()
			}
			// All three lead to the network client. The first screen asks for this loader on the main thread,
			// where building that client would hold up the start
			val faviconFetcherFactory by lazy { faviconFetcherFactoryProvider.get() }
			val pageFetcherFactory by lazy { pageFetcherFactoryProvider.get() }
			val coverRestoreInterceptor by lazy { coverRestoreInterceptorProvider.get() }
			return ImageLoader.Builder(context)
				.interceptorCoroutineContext(Dispatchers.Default)
				.diskCache(diskCacheFactory)
				.logger(if (BuildConfig.DEBUG) DebugLogger() else null)
				.allowRgb565(context.isLowRamDevice())
				.eventListener(captchaHandler)
				.components {
					add(
						OkHttpNetworkFetcherFactory(
							callFactory = okHttpClientLazy::value,
							connectivityChecker = { networkStateProvider.get() },
						),
					)
					if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
						add(AnimatedImageDecoder.Factory())
					} else {
						add(GifDecoder.Factory())
					}
					add(SvgDecoder.Factory())
					add(CbzFetcher.Factory())
					add(AvifImageDecoder.Factory())
					add(Fetcher.Factory<Uri> { data, options, loader -> faviconFetcherFactory.create(data, options, loader) })
					add(MangaPageKeyer())
					add(Fetcher.Factory<MangaPage> { data, options, loader -> pageFetcherFactory.create(data, options, loader) })
					add(imageProxyInterceptor)
					add(Interceptor { chain -> coverRestoreInterceptor.intercept(chain) })
					add(MangaSourceHeaderInterceptor())
				}.build()
		}

		@Provides
		fun provideSearchSuggestions(
			@ApplicationContext context: Context,
		): SearchRecentSuggestions = MangaSuggestionsProvider.createSuggestions(context)

		@Provides
		@ElementsIntoSet
		fun provideDatabaseObservers(
			widgetUpdater: WidgetUpdater,
			appShortcutManager: AppShortcutManager,
			backupObserver: BackupObserver,
			syncController: SyncController,
		): Set<@JvmSuppressWildcards InvalidationTracker.Observer> = arraySetOf(
			widgetUpdater,
			appShortcutManager,
			backupObserver,
			syncController,
		)

		@Provides
		@ElementsIntoSet
		fun provideActivityLifecycleCallbacks(
			appProtectHelper: AppProtectHelper,
			activityRecreationHandle: ActivityRecreationHandle,
			screenshotPolicyHelper: ScreenshotPolicyHelper,
		): Set<@JvmSuppressWildcards Application.ActivityLifecycleCallbacks> = arraySetOf(
			appProtectHelper,
			activityRecreationHandle,
			screenshotPolicyHelper,
		)

		@Provides
		@Singleton
		@LocalStorageChanges
		fun provideMutableLocalStorageChangesFlow(): MutableSharedFlow<LocalManga?> = MutableSharedFlow()

		@Provides
		@LocalStorageChanges
		fun provideLocalStorageChangesFlow(
			@LocalStorageChanges flow: MutableSharedFlow<LocalManga?>,
		): SharedFlow<LocalManga?> = flow.asSharedFlow()

		@Provides
		fun provideWorkManager(
			@ApplicationContext context: Context,
		): WorkManager = WorkManager.getInstance(context)

		@Provides
		@Singleton
		@PageCache
		fun providePageCache(
			@ApplicationContext context: Context,
		) = LocalStorageCache(
			context = context,
			dir = CacheDir.PAGES,
			defaultSize = FileSize.MEGABYTES.convert(200, FileSize.BYTES),
			minSize = FileSize.MEGABYTES.convert(20, FileSize.BYTES),
		)

		@Provides
		@Singleton
		@FaviconCache
		fun provideFaviconCache(
			@ApplicationContext context: Context,
		) = LocalStorageCache(
			context = context,
			dir = CacheDir.FAVICONS,
			defaultSize = FileSize.MEGABYTES.convert(8, FileSize.BYTES),
			minSize = FileSize.MEGABYTES.convert(2, FileSize.BYTES),
		)
	}
}
