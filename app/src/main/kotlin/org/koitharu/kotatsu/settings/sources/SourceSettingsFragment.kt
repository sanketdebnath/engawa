package org.koitharu.kotatsu.settings.sources

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.view.View
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.exceptions.resolve.SnackbarErrorObserver
import org.koitharu.kotatsu.core.model.getTitle
import org.koitharu.kotatsu.core.nav.AppRouter
import org.koitharu.kotatsu.core.nav.router
import org.koitharu.kotatsu.core.parser.EmptyMangaRepository
import org.koitharu.kotatsu.core.parser.ParserMangaRepository
import org.koitharu.kotatsu.core.prefs.AppSettings
import org.koitharu.kotatsu.core.prefs.SourceSettings
import org.koitharu.kotatsu.core.ui.compose.SwitchRow
import org.koitharu.kotatsu.core.ui.util.ReversibleActionObserver
import org.koitharu.kotatsu.core.util.ext.observeEvent
import org.koitharu.kotatsu.core.util.ext.withArgs
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.settings.compose.LinkRow
import org.koitharu.kotatsu.settings.compose.SettingsGroup
import org.koitharu.kotatsu.settings.compose.SettingsPageFragment
import org.koitharu.kotatsu.settings.compose.setting
import org.koitharu.kotatsu.settings.tracker.DisabledRow
import java.io.File

@AndroidEntryPoint
class SourceSettingsFragment : SettingsPageFragment(R.string.remote_sources) {

	private val viewModel: SourceSettingsViewModel by viewModels()

	/** The parser reads its settings from here, not from the preferences of the app. */
	private val sourcePrefs: SharedPreferences by lazy {
		requireContext().getSharedPreferences(
			viewModel.source.name.replace(File.separatorChar, '$'),
			Context.MODE_PRIVATE,
		)
	}

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		viewModel.onError.observeEvent(
			viewLifecycleOwner,
			SnackbarErrorObserver(view, this, exceptionResolver) { viewModel.onResume() },
		)
		viewModel.onActionDone.observeEvent(viewLifecycleOwner, ReversibleActionObserver(view))
	}

	override fun onResume() {
		super.onResume()
		activity?.title = context?.let { viewModel.source.getTitle(it) }
		viewModel.onResume()
	}

	@Composable
	override fun title(): String {
		val context = LocalContext.current
		return viewModel.source.getTitle(context)
	}

	@Composable
	override fun ColumnScope.Page() {
		val repository = viewModel.repository
		val parser = repository as? ParserMangaRepository
		val isValidSource = repository !is EmptyMangaRepository
		val isAllEnabled = settingOf(AppSettings.KEY_SOURCES_ENABLED_ALL) { isAllSourcesEnabled }
		if (isValidSource && !isAllEnabled) {
			EnableGroup()
		}
		if (parser != null) {
			val keys = remember(parser) { parser.getConfigKeys().filter(::isShownConfigKey) }
			SettingsGroup(null) {
				keys.forEach { key -> row { corners -> ConfigKeyRow(key, sourcePrefs, corners) } }
			}
			AccountGroup(parser)
		}
		SettingsGroup(null) {
			row { corners ->
				SourceSwitchRow(
					title = stringResource(R.string.disable_captcha_notifications),
					support = stringResource(R.string.disable_captcha_notifications_summary),
					key = SourceSettings.KEY_NO_CAPTCHA,
					defaultValue = false,
					prefs = sourcePrefs,
					corners = corners,
				)
			}
			if (isValidSource) {
				row { corners ->
					SourceSwitchRow(
						title = stringResource(R.string.download_slowdown),
						support = stringResource(R.string.download_slowdown_summary),
						key = SourceSettings.KEY_SLOWDOWN,
						defaultValue = false,
						prefs = sourcePrefs,
						corners = corners,
					)
				}
			}
		}
		BrowserGroup()
		if (!isValidSource) {
			Text(
				text = stringResource(R.string.unsupported_source),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
	}

	@Composable
	private fun EnableGroup() {
		val isEnabled by remember { viewModel.isEnabled }.collectAsStateWithLifecycle(false)
		SettingsGroup(null) {
			row { corners ->
				SwitchRow(
					title = stringResource(R.string.enable_source),
					isChecked = isEnabled,
					corners = corners,
					onChange = viewModel::setEnabled,
					modifier = Modifier.setting(KEY_ENABLE),
					color = MaterialTheme.colorScheme.surfaceContainerLow,
				)
			}
		}
	}

	@Composable
	private fun AccountGroup(parser: ParserMangaRepository) {
		val hasAuth = remember(parser) { parser.getAuthProvider() != null }
		val isAuthorized by viewModel.isAuthorized.collectAsStateWithLifecycle()
		val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
		val username by viewModel.username.collectAsStateWithLifecycle()
		SettingsGroup(null) {
			if (hasAuth) {
				row { corners ->
					val modifier = Modifier.setting(KEY_AUTH)
					val title = stringResource(R.string.sign_in)
					val support = username?.let { stringResource(R.string.logged_in_as, it) }
					if (!isLoading && isAuthorized != true) {
						LinkRow(
							title = title,
							corners = corners,
							onClick = { router.openSourceAuth(viewModel.source) },
							modifier = modifier,
							support = support,
						)
					} else {
						DisabledRow(title, support, corners, modifier)
					}
				}
			}
			row { corners ->
				LinkRow(
					title = stringResource(R.string.clear_cookies),
					corners = corners,
					onClick = viewModel::clearCookies,
					modifier = Modifier.setting(AppSettings.KEY_COOKIES_CLEAR),
					support = stringResource(R.string.clear_source_cookies_summary),
				)
			}
		}
	}

	@Composable
	private fun BrowserGroup() {
		val url by viewModel.browserUrl.collectAsStateWithLifecycle()
		val browserUrl = url ?: return
		val context = LocalContext.current
		SettingsGroup(null) {
			row { corners ->
				LinkRow(
					title = stringResource(R.string.open_in_browser),
					corners = corners,
					onClick = {
						router.openBrowser(
							url = browserUrl,
							source = viewModel.source,
							title = viewModel.source.getTitle(context),
						)
					},
					modifier = Modifier.setting(AppSettings.KEY_OPEN_BROWSER),
					support = browserUrl,
					icon = R.drawable.ic_open_external,
				)
			}
		}
	}

	companion object {

		private const val KEY_AUTH = "auth"
		private const val KEY_ENABLE = "enable"

		fun newInstance(source: MangaSource) = SourceSettingsFragment().withArgs(1) {
			putString(AppRouter.KEY_SOURCE, source.name)
		}
	}
}
