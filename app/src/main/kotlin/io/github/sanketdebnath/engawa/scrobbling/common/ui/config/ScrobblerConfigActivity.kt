package io.github.sanketdebnath.engawa.scrobbling.common.ui.config

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.SnackbarErrorObserver
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeActivity
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.settings.sources.catalog.ConfirmDialog
import io.github.sanketdebnath.engawa.settings.sources.catalog.SourceScreen

@AndroidEntryPoint
class ScrobblerConfigActivity : ComposeActivity() {

	private val viewModel: ScrobblerConfigViewModel by viewModels()

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setTitle(viewModel.titleResId)
		setScreen { AccountScreen() }

		viewModel.onError.observeEvent(this, SnackbarErrorObserver(snackbarHost, null))
		viewModel.onLoggedOut.observeEvent(this) {
			finishAfterTransition()
		}

		processIntent(intent)
	}

	override fun onNewIntent(intent: Intent) {
		super.onNewIntent(intent)
		setIntent(intent)
		processIntent(intent)
	}

	@Composable
	private fun AccountScreen() {
		val user by viewModel.user.collectAsStateWithLifecycle()
		val content by viewModel.content.collectAsStateWithLifecycle()
		val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
		val untracked by viewModel.untracked.collectAsStateWithLifecycle()
		val chapterTotals by viewModel.chapterTotals.collectAsStateWithLifecycle()
		var isLogoutAsked by rememberSaveable { mutableStateOf(false) }
		val title = stringResource(viewModel.titleResId)
		SourceScreen(title = title, onBack = { dispatchNavigateUp() }) {
			ScrobblerAccountContent(
				service = viewModel.service,
				user = user,
				items = content,
				isLoading = isLoading,
				onAccountClick = { isLogoutAsked = true },
				onLogoutClick = { isLogoutAsked = true },
				onMangaClick = { router.openDetails(it.mangaId) },
				untracked = untracked,
				chapterTotals = chapterTotals,
				onTrackClick = { router.showScrobblingSelectorSheet(it, viewModel.service) },
			)
		}
		if (isLogoutAsked) {
			ConfirmDialog(
				title = title,
				text = user?.let { stringResource(R.string.logged_in_as, it.nickname) } ?: title,
				action = stringResource(R.string.logout),
				onConfirm = {
					isLogoutAsked = false
					viewModel.logout()
				},
				onDismiss = { isLogoutAsked = false },
			)
		}
	}

	private fun processIntent(intent: Intent) {
		if (intent.action == Intent.ACTION_VIEW) {
			val uri = intent.data ?: return
			val code = uri.getQueryParameter("code")
			if (!code.isNullOrEmpty()) {
				viewModel.onAuthCodeReceived(code)
			}
		}
	}

	companion object {
		const val HOST_SHIKIMORI_AUTH = "shikimori-auth"
		const val HOST_ANILIST_AUTH = "anilist-auth"
		const val HOST_MAL_AUTH = "mal-auth"
		const val HOST_KITSU_AUTH = "kitsu-auth"
	}
}
