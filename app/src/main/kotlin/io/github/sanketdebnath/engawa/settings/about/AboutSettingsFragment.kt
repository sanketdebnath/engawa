package io.github.sanketdebnath.engawa.settings.about

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.BuildConfig
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.SnackbarErrorObserver
import io.github.sanketdebnath.engawa.core.github.AppVersion
import io.github.sanketdebnath.engawa.core.github.VersionId
import io.github.sanketdebnath.engawa.core.github.isStable
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.ui.compose.DISABLED_ALPHA
import io.github.sanketdebnath.engawa.core.ui.compose.SwitchRow
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.settings.SettingsActivity
import io.github.sanketdebnath.engawa.settings.about.changelog.ChangelogFragment
import io.github.sanketdebnath.engawa.settings.compose.LinkRow
import io.github.sanketdebnath.engawa.settings.compose.SettingsGroup
import io.github.sanketdebnath.engawa.settings.compose.SettingsPageFragment
import io.github.sanketdebnath.engawa.settings.compose.setting

@AndroidEntryPoint
class AboutSettingsFragment : SettingsPageFragment(R.string.about) {

	private val viewModel by viewModels<AboutSettingsViewModel>()

	/** Unstable builds always take unstable updates. */
	private val isStableBuild = VersionId(BuildConfig.VERSION_NAME).isStable

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		if (!isStableBuild) {
			prefs.edit().putBoolean(AppSettings.KEY_UPDATES_UNSTABLE, true).apply()
		}
		viewModel.onUpdateAvailable.observeEvent(viewLifecycleOwner, ::onUpdateAvailable)
		viewModel.onError.observeEvent(viewLifecycleOwner, SnackbarErrorObserver(snackbarHost, this))
	}

	@Composable
	override fun ColumnScope.Page() {
		val isUpdateSupported by viewModel.isUpdateSupported.collectAsStateWithLifecycle()
		val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
		val isUnstable = settingOf(AppSettings.KEY_UPDATES_UNSTABLE) { isUnstableUpdatesAllowed }
		Header()
		SettingsGroup(null) {
			row { corners ->
				val canCheck = isUpdateSupported && !isLoading
				LinkRow(
					title = stringResource(R.string.app_version, BuildConfig.VERSION_NAME),
					corners = corners,
					onClick = { if (canCheck) viewModel.checkForUpdates() },
					modifier = Modifier
						.setting(AppSettings.KEY_APP_VERSION)
						.alpha(if (canCheck) 1f else DISABLED_ALPHA)
						.semantics { if (!canCheck) disabled() },
					support = stringResource(if (isLoading) R.string.loading_ else R.string.check_for_updates),
				)
			}
			if (isUpdateSupported) {
				row { corners ->
					SwitchRow(
						title = stringResource(R.string.allow_unstable_updates),
						isChecked = isUnstable || !isStableBuild,
						corners = corners,
						onChange = { prefs.edit().putBoolean(AppSettings.KEY_UPDATES_UNSTABLE, it).apply() },
						modifier = Modifier.setting(AppSettings.KEY_UPDATES_UNSTABLE),
						support = stringResource(R.string.allow_unstable_updates_summary),
						isEnabled = isStableBuild,
						color = MaterialTheme.colorScheme.surfaceContainerLow,
					)
				}
			}
			row { corners ->
				LinkRow(
					title = stringResource(R.string.changelog),
					corners = corners,
					onClick = {
						(activity as? SettingsActivity)?.openFragment(ChangelogFragment::class.java, null, false)
					},
					modifier = Modifier.setting(KEY_CHANGELOG),
					support = stringResource(R.string.changelog_summary),
				)
			}
			row { corners ->
				val title = stringResource(R.string.source_code)
				LinkRow(
					title = title,
					corners = corners,
					onClick = { openSourceCode(title) },
					modifier = Modifier.setting(AppSettings.KEY_LINK_GITHUB),
				)
			}
		}
	}

	@Composable
	private fun Header() {
		Row(
			modifier = Modifier.padding(horizontal = 4.dp),
			horizontalArrangement = Arrangement.spacedBy(16.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			// painterResource cannot draw an adaptive icon
			AndroidView(
				factory = { ImageView(it).apply { setImageResource(R.mipmap.ic_launcher) } },
				modifier = Modifier.size(72.dp),
			)
			Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
				Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
				Text(
					text = stringResource(R.string.about_tagline),
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
		}
	}

	private fun onUpdateAvailable(version: AppVersion?) {
		if (version == null) {
			Snackbar.make(snackbarHost, R.string.no_update_available, Snackbar.LENGTH_SHORT).show()
		} else {
			router.openAppUpdate()
		}
	}

	private fun openSourceCode(title: String) {
		if (!router.openExternalBrowser(getString(R.string.url_github), title)) {
			Snackbar.make(snackbarHost, R.string.operation_not_supported, Snackbar.LENGTH_SHORT).show()
		}
	}

	private companion object {

		/** The key in pref_about.xml, which the search in settings uses. */
		const val KEY_CHANGELOG = "changelog"
	}
}
