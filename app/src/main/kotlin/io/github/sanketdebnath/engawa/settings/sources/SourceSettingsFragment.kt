package io.github.sanketdebnath.engawa.settings.sources

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.SnackbarErrorObserver
import io.github.sanketdebnath.engawa.core.model.getTitle
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.parser.EmptyMangaRepository
import io.github.sanketdebnath.engawa.core.parser.ParserMangaRepository
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.SourceSettings
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.SwitchRow
import io.github.sanketdebnath.engawa.core.ui.util.ReversibleActionObserver
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.core.util.ext.withArgs
import io.github.sanketdebnath.engawa.explore.ui.SourceMark
import io.github.sanketdebnath.engawa.explore.ui.cardColor
import org.koitharu.kotatsu.parsers.config.ConfigKey
import org.koitharu.kotatsu.parsers.model.MangaSource
import io.github.sanketdebnath.engawa.settings.compose.DisabledRow
import io.github.sanketdebnath.engawa.settings.compose.LinkRow
import io.github.sanketdebnath.engawa.settings.compose.SettingsGroup
import io.github.sanketdebnath.engawa.settings.compose.SettingsPageFragment
import io.github.sanketdebnath.engawa.settings.compose.setting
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
		WebsiteCard()
		if (isValidSource && !isAllEnabled) {
			EnableGroup()
		}
		if (parser != null) {
			val (contentKeys, websiteKeys) = remember(parser) {
				parser.getConfigKeys().filter(::isShownConfigKey).partition(::isContentKey)
			}
			KeyGroup(stringResource(R.string.details_website), websiteKeys)
			KeyGroup(stringResource(R.string.chapters), contentKeys)
			AccountGroup(parser)
		}
		SettingsGroup(stringResource(R.string.source_trouble)) {
			row { corners ->
				SourceSwitchRow(
					title = stringResource(R.string.source_check_alerts),
					support = stringResource(R.string.source_check_alerts_hint),
					key = SourceSettings.KEY_NO_CAPTCHA,
					defaultValue = false,
					prefs = sourcePrefs,
					corners = corners,
					isInverted = true,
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
		SettingsGroup(stringResource(R.string.source_account)) {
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
				ActionRow(
					title = stringResource(R.string.clear_cookies),
					corners = corners,
					onClick = viewModel::clearCookies,
					modifier = Modifier.setting(AppSettings.KEY_COOKIES_CLEAR),
					support = stringResource(R.string.clear_source_cookies_summary),
					color = MaterialTheme.colorScheme.surfaceContainerLow,
				)
			}
		}
	}

	@Composable
	private fun KeyGroup(title: String, keys: List<ConfigKey<*>>) {
		if (keys.isEmpty()) {
			return
		}
		SettingsGroup(title) {
			keys.forEach { key -> row { corners -> ConfigKeyRow(key, sourcePrefs, corners) } }
		}
	}

	@Composable
	private fun WebsiteCard() {
		val url by viewModel.browserUrl.collectAsStateWithLifecycle()
		val browserUrl = url ?: return
		val context = LocalContext.current
		val source = viewModel.source
		val color = source.cardColor()
		PressableSurface(
			onClick = {
				router.openBrowser(url = browserUrl, source = source, title = source.getTitle(context))
			},
			corners = Corners(32.dp),
			color = color,
			modifier = Modifier
				.fillMaxWidth()
				.setting(AppSettings.KEY_OPEN_BROWSER),
			contentColor = Color.White,
		) {
			Row(
				modifier = Modifier.padding(18.dp),
				horizontalArrangement = Arrangement.spacedBy(14.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				SourceMark(
					source = source,
					size = 56.dp,
					modifier = Modifier.clearAndSetSemantics { },
					background = Color.White,
					textColor = color,
				)
				Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
					Text(
						text = stringResource(R.string.source_website),
						style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp),
					)
					Text(browserUrl.substringAfter("://"), style = MaterialTheme.typography.bodyMedium)
				}
				Icon(painterResource(R.drawable.ic_open_external), contentDescription = null)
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
