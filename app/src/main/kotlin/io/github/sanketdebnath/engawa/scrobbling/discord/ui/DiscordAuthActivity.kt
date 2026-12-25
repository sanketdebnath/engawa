package io.github.sanketdebnath.engawa.scrobbling.discord.ui

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup.LayoutParams
import androidx.compose.ui.platform.ComposeView
import androidx.core.content.edit
import androidx.core.view.WindowInsetsCompat
import androidx.preference.PreferenceManager
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.browser.BaseBrowserActivity
import io.github.sanketdebnath.engawa.core.parser.ParserMangaRepository
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.ui.compose.EngawaTheme
import org.koitharu.kotatsu.parsers.model.MangaSource
import javax.inject.Inject

@AndroidEntryPoint
class DiscordAuthActivity : BaseBrowserActivity(), DiscordTokenWebClient.Callback {

	@Inject
	lateinit var settings: AppSettings

	private var isIntroShown = false

	override fun onCreate2(
		savedInstanceState: Bundle?,
		source: MangaSource,
		repository: ParserMangaRepository?
	) {
		setDisplayHomeAsUp(isEnabled = true, showUpAsClose = true)
		viewBinding.webView.settings.userAgentString = USER_AGENT
		viewBinding.webView.webViewClient = DiscordTokenWebClient(this)
		if (savedInstanceState == null || savedInstanceState.getBoolean(KEY_INTRO)) {
			showIntro()
		}
	}

	override fun onSaveInstanceState(outState: Bundle) {
		super.onSaveInstanceState(outState)
		outState.putBoolean(KEY_INTRO, isIntroShown)
	}

	override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
		android.R.id.home -> {
			viewBinding.webView.stopLoading()
			finishAfterTransition()
			true
		}

		else -> super.onOptionsItemSelected(item)
	}

	override fun onTokenObtained(token: String) {
		settings.discordToken = token
		setResult(RESULT_OK)
		finish()
	}

	/** The intro draws behind the system bars and keeps clear of them itself. */
	override fun onApplyWindowInsets(v: View, insets: WindowInsetsCompat): WindowInsetsCompat {
		if (isIntroShown) {
			viewBinding.root.setPadding(0, 0, 0, 0)
			return insets
		}
		return super.onApplyWindowInsets(v, insets)
	}

	private fun showIntro() {
		isIntroShown = true
		val intro = ComposeView(this)
		// Touches and screen readers must not reach the empty page below
		intro.isClickable = true
		setPageAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS)
		intro.setContent {
			EngawaTheme(imageLoader) {
				DiscordSignInIntro(
					isSkipNsfw = settings.isDiscordRpcSkipNsfw,
					isRpcEnabled = settings.isDiscordRpcEnabled,
					onSkipNsfwChange = ::setSkipNsfw,
					onBack = ::finishAfterTransition,
					onContinue = { openSignInPage(intro) },
				)
			}
		}
		viewBinding.root.addView(intro, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
	}

	private fun setSkipNsfw(isSkipped: Boolean) {
		PreferenceManager.getDefaultSharedPreferences(this).edit {
			putBoolean(AppSettings.KEY_DISCORD_RPC_SKIP_NSFW, isSkipped)
		}
	}

	private fun openSignInPage(intro: View) {
		isIntroShown = false
		viewBinding.root.removeView(intro)
		viewBinding.root.requestApplyInsets()
		setPageAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO)
		viewBinding.webView.loadUrl(BASE_URL)
	}

	private fun setPageAccessibility(mode: Int) {
		viewBinding.webView.importantForAccessibility = mode
		viewBinding.barView.importantForAccessibility = mode
		viewBinding.navigationView.importantForAccessibility = mode
	}

	private companion object {

		const val KEY_INTRO = "intro"
		const val BASE_URL = "https://discord.com/login"
		private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14; SM-S921U; Build/UP1A.231005.007) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/129.0.0.0 Mobile Safari/537.363"
	}
}
