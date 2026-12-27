package io.github.sanketdebnath.engawa.core.network

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.sanketdebnath.engawa.BuildConfig
import io.github.sanketdebnath.engawa.core.network.cookies.AndroidCookieJar
import io.github.sanketdebnath.engawa.core.network.cookies.MutableCookieJar
import io.github.sanketdebnath.engawa.core.network.cookies.PreferencesCookieJar
import io.github.sanketdebnath.engawa.core.network.imageproxy.ImageProxyInterceptor
import io.github.sanketdebnath.engawa.core.network.imageproxy.RealImageProxyInterceptor
import io.github.sanketdebnath.engawa.core.network.proxy.ProxyProvider
import io.github.sanketdebnath.engawa.core.parser.MangaRepository
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.PreferencesStore
import io.github.sanketdebnath.engawa.core.util.ext.assertNotInMainThread
import io.github.sanketdebnath.engawa.core.util.ext.printStackTraceDebug
import io.github.sanketdebnath.engawa.local.data.LocalStorageManager
import okhttp3.Cache
import okhttp3.CookieJar
import okhttp3.OkHttpClient
import org.koitharu.kotatsu.parsers.MangaLoaderContext
import javax.inject.Provider
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
interface NetworkModule {

	@Binds
	fun bindCookieJar(androidCookieJar: MutableCookieJar): CookieJar

	@Binds
	fun bindImageProxyInterceptor(impl: RealImageProxyInterceptor): ImageProxyInterceptor

	companion object {

		@Provides
		@Singleton
		fun provideCookieJar(
			@ApplicationContext context: Context
		): MutableCookieJar = runCatching {
			AndroidCookieJar()
		}.getOrElse { e ->
			e.printStackTraceDebug()
			// WebView is not available
			PreferencesCookieJar(PreferencesStore(context.getSharedPreferences("cookies", Context.MODE_PRIVATE)))
		}

		@Provides
		@Singleton
		fun provideProxyProvider(settings: AppSettings) = ProxyProvider(settings)

		@Provides
		@Singleton
		fun provideHttpCache(
			localStorageManager: LocalStorageManager,
		): Cache = localStorageManager.createHttpCache()

		@Provides
		@Singleton
		@BaseHttpClient
		fun provideBaseHttpClient(
			@ApplicationContext contextProvider: Provider<Context>,
			cache: Cache,
			cookieJar: CookieJar,
			settings: AppSettings,
			proxyProvider: ProxyProvider,
		): OkHttpClient {
			assertNotInMainThread()
			return baseHttpClient(cache, cookieJar, settings, proxyProvider).apply {
				installExtraCertificates(contextProvider.get())
				if (BuildConfig.DEBUG) {
					addInterceptor(CurlLoggingInterceptor())
				}
			}.build()
		}

		@Provides
		@Singleton
		@MangaHttpClient
		fun provideMangaHttpClient(
			@BaseHttpClient baseClient: OkHttpClient,
			repositories: Provider<MangaRepository.Factory>,
			loaderContext: Provider<MangaLoaderContext>,
		): OkHttpClient = baseClient.forManga(CommonHeadersInterceptor(repositories::get, loaderContext::get))
	}
}
