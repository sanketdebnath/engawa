package io.github.sanketdebnath.engawa.settings.about.changelog

import android.os.Bundle
import android.view.View
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.BuildConfig
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.DialogErrorObserver
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.settings.about.MarkdownText
import io.github.sanketdebnath.engawa.settings.about.ReleaseCoversViewModel
import io.github.sanketdebnath.engawa.settings.about.ReleaseHero
import io.github.sanketdebnath.engawa.settings.about.releaseHeadline
import io.github.sanketdebnath.engawa.settings.compose.SettingsPageFragment

@AndroidEntryPoint
class ChangelogFragment : SettingsPageFragment(R.string.changelog) {

	private val viewModel: ChangelogViewModel by viewModels()
	private val coversViewModel: ReleaseCoversViewModel by viewModels()

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		viewModel.onError.observeEvent(viewLifecycleOwner, DialogErrorObserver(snackbarHost, this))
	}

	@Composable
	override fun ColumnScope.Page() {
		val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
		val changelog by viewModel.changelog.collectAsStateWithLifecycle()
		if (isLoading) {
			LinearProgressIndicator(Modifier.fillMaxWidth())
		}
		val latest by viewModel.latest.collectAsStateWithLifecycle()
		val covers by coversViewModel.covers.collectAsStateWithLifecycle()
		latest?.let { version ->
			val headline = releaseHeadline(version.description)
			val name = stringResource(R.string.app_version, version.name)
			ReleaseHero(title = headline ?: name, text = name.takeIf { headline != null }, covers = covers)
		}
		changelog?.let {
			if (it.isBlank()) {
				ReleaseHero(
					title = stringResource(R.string.app_version, BuildConfig.VERSION_NAME),
					text = stringResource(R.string.no_release_notes),
					covers = covers,
				)
			} else {
				MarkdownText(it, onOpenLink = ::openLink, isSelectable = true)
			}
		}
	}

	private fun openLink(link: String) {
		if (!router.openExternalBrowser(link)) {
			Snackbar.make(snackbarHost, R.string.operation_not_supported, Snackbar.LENGTH_SHORT).show()
		}
	}
}
