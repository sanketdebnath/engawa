package io.github.sanketdebnath.engawa.core.network

import io.github.sanketdebnath.engawa.core.network.proxy.ProxyProvider
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import okhttp3.Cache
import okhttp3.ConnectionSpec
import okhttp3.CookieJar
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

fun baseHttpClient(
	cache: Cache,
	cookieJar: CookieJar,
	settings: AppSettings,
	proxyProvider: ProxyProvider,
): OkHttpClient.Builder = OkHttpClient.Builder()
	.connectTimeout(20, TimeUnit.SECONDS)
	.readTimeout(60, TimeUnit.SECONDS)
	.writeTimeout(20, TimeUnit.SECONDS)
	.cookieJar(cookieJar)
	.proxySelector(proxyProvider.selector)
	.proxyAuthenticator(proxyProvider.authenticator)
	.dns(DoHManager(cache, settings))
	// This client carries account credentials, so plain http must fail instead of leaking them
	.connectionSpecs(listOf(ConnectionSpec.MODERN_TLS, ConnectionSpec.COMPATIBLE_TLS))
	.cache(cache)
	.addInterceptor(proxyProvider.configCheck)
	.addInterceptor(GZipInterceptor())
	.addInterceptor(CloudFlareInterceptor())
	.addInterceptor(RateLimitInterceptor())

fun OkHttpClient.forManga(commonHeadersInterceptor: CommonHeadersInterceptor): OkHttpClient = newBuilder()
	// Some manga sites and image hosts are still http-only
	.connectionSpecs(connectionSpecs + ConnectionSpec.CLEARTEXT)
	.addNetworkInterceptor(CacheLimitInterceptor())
	.addInterceptor(commonHeadersInterceptor)
	.build()
