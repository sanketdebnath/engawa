package io.github.sanketdebnath.engawa.browser

import android.webkit.WebChromeClient
import android.webkit.WebView

class ProgressChromeClient(
	private val state: BrowserBarState,
) : WebChromeClient() {

	override fun onProgressChanged(view: WebView?, newProgress: Int) {
		super.onProgressChanged(view, newProgress)
		state.progress = newProgress
	}
}
