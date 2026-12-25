package io.github.sanketdebnath.engawa.browser

import android.os.Bundle
import android.view.View
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import coil3.ImageLoader
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.core.model.MangaSource
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.network.CommonHeaders
import io.github.sanketdebnath.engawa.core.network.proxy.ProxyProvider
import io.github.sanketdebnath.engawa.core.network.webview.adblock.AdBlock
import io.github.sanketdebnath.engawa.core.parser.MangaRepository
import io.github.sanketdebnath.engawa.core.parser.ParserMangaRepository
import io.github.sanketdebnath.engawa.core.ui.BaseActivity
import io.github.sanketdebnath.engawa.core.ui.compose.EngawaTheme
import io.github.sanketdebnath.engawa.core.util.ext.configureForParser
import io.github.sanketdebnath.engawa.core.util.ext.consumeAll
import io.github.sanketdebnath.engawa.databinding.ActivityBrowserBinding
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.util.nullIfEmpty
import javax.inject.Inject

@AndroidEntryPoint
abstract class BaseBrowserActivity : BaseActivity<ActivityBrowserBinding>(), BrowserCallback {

	@Inject
	lateinit var proxyProvider: ProxyProvider

	@Inject
	lateinit var mangaRepositoryFactory: MangaRepository.Factory

	@Inject
	lateinit var adBlock: AdBlock

	@Inject
	lateinit var imageLoader: ImageLoader

	protected val barState = BrowserBarState()

	/** Null where another browser would be of no use, because its cookies stay there. */
	protected open val onOpenExternal: (() -> Unit)?
		get() = null

	private lateinit var onBackPressedCallback: WebViewBackPressedCallback

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		if (!setContentViewWebViewSafe { ActivityBrowserBinding.inflate(layoutInflater) }) {
			return
		}
		setBars()
		// Rounds the corners of the page along with its frame
		viewBinding.webFrame.clipToOutline = true
		viewBinding.webView.webChromeClient = ProgressChromeClient(barState)
		onBackPressedCallback = WebViewBackPressedCallback(viewBinding.webView)
		onBackPressedDispatcher.addCallback(onBackPressedCallback)

		val mangaSource = MangaSource(intent?.getStringExtra(AppRouter.KEY_SOURCE))
		val repository = mangaRepositoryFactory.create(mangaSource) as? ParserMangaRepository
		val userAgent = intent?.getStringExtra(AppRouter.KEY_USER_AGENT)?.nullIfEmpty()
			?: repository?.getRequestHeaders()?.get(CommonHeaders.USER_AGENT)
		viewBinding.webView.configureForParser(userAgent)

		onCreate2(savedInstanceState, mangaSource, repository)
	}

	protected abstract fun onCreate2(
		savedInstanceState: Bundle?,
		source: MangaSource,
		repository: ParserMangaRepository?
	)

	protected open fun onCloseClick() {
		viewBinding.webView.stopLoading()
		finishAfterTransition()
	}

	protected open fun onReloadClick() {
		viewBinding.webView.reload()
	}

	private fun setBars() {
		barState.title = title?.toString().orEmpty()
		viewBinding.barView.setContent {
			EngawaTheme(imageLoader) {
				BrowserBar(barState, onClose = ::onCloseClick, onReload = ::onReloadClick)
			}
		}
		viewBinding.navigationView.setContent {
			EngawaTheme(imageLoader) {
				BrowserNavigation(
					state = barState,
					onBack = viewBinding.webView::goBack,
					onForward = viewBinding.webView::goForward,
					onOpenExternal = onOpenExternal,
				)
			}
		}
	}

	private fun updateBars() {
		val webView = viewBinding.webView
		// Asked from the page itself. The address that was requested can differ after a redirect.
		barState.address = pageAddressOf(webView.url)
		barState.canGoBack = webView.canGoBack()
		barState.canGoForward = webView.canGoForward()
	}

	override fun onApplyWindowInsets(
		v: View,
		insets: WindowInsetsCompat
	): WindowInsetsCompat {
		val type = WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
		val barsInsets = insets.getInsets(type)
		viewBinding.root.updatePadding(
			left = barsInsets.left,
			top = barsInsets.top,
			right = barsInsets.right,
			bottom = barsInsets.bottom,
		)
		// Leaves more of the page visible while someone types in it
		viewBinding.navigationView.isVisible = !insets.isVisible(WindowInsetsCompat.Type.ime())
		return insets.consumeAll(type)
	}

	override fun onPause() {
		viewBinding.webView.onPause()
		super.onPause()
	}

	override fun onResume() {
		super.onResume()
		viewBinding.webView.onResume()
	}

	override fun onDestroy() {
		super.onDestroy()
		if (hasViewBinding()) {
			viewBinding.webView.stopLoading()
			viewBinding.webView.destroy()
		}
	}

	override fun onLoadingStateChanged(isLoading: Boolean) {
		barState.isLoading = isLoading
	}

	override fun onTitleChanged(title: CharSequence, subtitle: CharSequence?) {
		this.title = title
		barState.title = title.toString()
		updateBars()
	}

	override fun onHistoryChanged() {
		onBackPressedCallback.onHistoryChanged()
		updateBars()
	}
}
