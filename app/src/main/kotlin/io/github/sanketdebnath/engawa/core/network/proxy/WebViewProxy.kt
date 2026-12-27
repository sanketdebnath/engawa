package io.github.sanketdebnath.engawa.core.network.proxy

import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import java.net.Proxy
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

suspend fun ProxyProvider.applyWebViewConfig() {
	val type = settings.proxyType
	if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
		require(type == Proxy.Type.DIRECT) { "Proxy for WebView is not supported" } // TODO localize
		return
	}
	val controller = ProxyController.getInstance()
	if (type == Proxy.Type.DIRECT) {
		suspendCoroutine { cont ->
			controller.clearProxyOverride(
				(cont.context[CoroutineDispatcher] ?: Dispatchers.Main).asExecutor(),
			) {
				cont.resume(Unit)
			}
		}
		return
	}
	val scheme = when (type) {
		Proxy.Type.DIRECT -> ""
		Proxy.Type.HTTP -> "http"
		Proxy.Type.SOCKS -> "socks"
	}
	if (type == Proxy.Type.SOCKS) {
		System.setProperty("java.net.socks.username", settings.proxyLogin)
		System.setProperty("java.net.socks.password", settings.proxyPassword)
	}
	val proxyConfig = ProxyConfig.Builder()
		.addProxyRule("$scheme://${settings.proxyAddress}:${settings.proxyPort}")
		.build()
	suspendCoroutine { cont ->
		controller.setProxyOverride(
			proxyConfig,
			(cont.context[CoroutineDispatcher] ?: Dispatchers.Main).asExecutor(),
		) {
			cont.resume(Unit)
		}
	}
}
