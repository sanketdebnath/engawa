package io.github.sanketdebnath.engawa.settings

import android.accounts.AccountManager
import android.os.Bundle
import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.DialogAction
import io.github.sanketdebnath.engawa.core.ui.compose.InkSwitch
import io.github.sanketdebnath.engawa.core.ui.compose.SwitchRow
import io.github.sanketdebnath.engawa.core.ui.compose.showDialog
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayMessage
import io.github.sanketdebnath.engawa.core.util.ext.printStackTraceDebug
import io.github.sanketdebnath.engawa.core.util.ext.viewLifecycleScope
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.ScrobblerService
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.iconResId
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.titleResId
import io.github.sanketdebnath.engawa.scrobbling.common.ui.ScrobblerAuthHelper
import io.github.sanketdebnath.engawa.scrobbling.common.ui.config.brandColor
import io.github.sanketdebnath.engawa.settings.compose.DisabledRow
import io.github.sanketdebnath.engawa.settings.compose.LinkRow
import io.github.sanketdebnath.engawa.settings.compose.SettingsGroup
import io.github.sanketdebnath.engawa.settings.compose.SettingsPageFragment
import io.github.sanketdebnath.engawa.settings.compose.setting
import io.github.sanketdebnath.engawa.settings.discord.DiscordSettingsFragment
import io.github.sanketdebnath.engawa.sync.domain.SyncController
import javax.inject.Inject

@AndroidEntryPoint
class ServicesSettingsFragment : SettingsPageFragment(R.string.services) {

	@Inject
	lateinit var syncController: SyncController

	@Inject
	lateinit var scrobblerAuthHelper: ScrobblerAuthHelper

	/** What to say under each tracker that is signed in. The others have no entry. */
	private val accounts = mutableStateMapOf<ScrobblerService, String>()
	private var syncSummary by mutableStateOf<String?>(null)
	private var hasSyncAccount by mutableStateOf(false)
	private val viewModel by viewModels<ServicesSettingsViewModel>()

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		SERVICES.forEach(::bindAccount)
	}

	override fun onResume() {
		super.onResume()
		SERVICES.forEach(::bindAccount)
		bindSyncSummary()
	}

	@Composable
	override fun ColumnScope.Page() {
		TrackerGroup()
		SyncGroup()
		ExtrasGroup()
	}

	@Composable
	private fun TrackerGroup() {
		val (connected, others) = SERVICES.partition { it in accounts }
		val tracked by viewModel.tracked.collectAsStateWithLifecycle()
		Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
			connected.forEach { service ->
				val summary = tracked[service]
				val account = accounts[service].orEmpty()
				ConnectedTrackerCard(
					title = stringResource(service.titleResId),
					support = if (summary == null) {
						account
					} else {
						stringResource(
							R.string.services_joined,
							account,
							pluralStringResource(R.plurals.services_manga_tracked, summary.count, summary.count),
						)
					},
					icon = service.iconResId,
					color = service.brandColor,
					covers = summary?.covers.orEmpty(),
					onClick = { onTrackerClick(service) },
					modifier = Modifier.setting(keyOf(service)),
				)
			}
			// Discord is the last tile, so it has no service of its own here
			(others + null).chunked(2).forEach { pair ->
				Row(
					modifier = Modifier.height(IntrinsicSize.Max),
					horizontalArrangement = Arrangement.spacedBy(8.dp),
				) {
					pair.forEach { service ->
						val modifier = Modifier
							.weight(1f)
							.fillMaxHeight()
						if (service != null) {
							ServiceTile(
								title = stringResource(service.titleResId),
								support = stringResource(R.string.connect_account),
								icon = service.iconResId,
								color = service.brandColor,
								onClick = { onTrackerClick(service) },
								modifier = modifier.setting(keyOf(service)),
							)
						} else {
							val isDiscordOn = settingOf(AppSettings.KEY_DISCORD_RPC) { isDiscordRpcEnabled }
							ServiceTile(
								title = stringResource(R.string.discord),
								support = stringResource(
									if (isDiscordOn) R.string.services_on else R.string.connect_account,
								),
								icon = R.drawable.ic_discord,
								color = DiscordBrandColor,
								onClick = { openPage(DiscordSettingsFragment::class.java) },
								modifier = modifier.setting(AppSettings.KEY_DISCORD_RPC),
							)
						}
					}
					if (pair.size == 1) {
						Spacer(Modifier.weight(1f))
					}
				}
			}
		}
	}

	@Composable
	private fun SyncGroup() {
		val isSyncAvailable = resources.getBoolean(R.bool.is_sync_enabled)
		SettingsGroup(stringResource(R.string.your_other_devices)) {
			row { corners ->
				DisableableRow(
					title = stringResource(R.string.services_sync),
					support = syncSummary ?: stringResource(R.string.services_sync_needs_server),
					icon = R.drawable.ic_devices,
					isEnabled = isSyncAvailable,
					corners = corners,
					onClick = ::onSyncClick,
					modifier = Modifier.setting(AppSettings.KEY_SYNC),
				)
			}
			row { corners ->
				DisableableRow(
					title = stringResource(R.string.sync_settings),
					support = null,
					isEnabled = hasSyncAccount,
					corners = corners,
					onClick = { openPage(SyncSettingsFragment::class.java) },
					modifier = Modifier.setting(AppSettings.KEY_SYNC_SETTINGS),
				)
			}
		}
	}

	@Composable
	private fun ExtrasGroup() {
		val isSuggestionsEnabled = settingOf(AppSettings.KEY_SUGGESTIONS) { isSuggestionsEnabled }
		val isRelatedEnabled = settingOf(AppSettings.KEY_RELATED_MANGA) { isRelatedMangaEnabled }
		val isStatsEnabled = settingOf(AppSettings.KEY_STATS_ENABLED) { isStatsEnabled }
		val isReadingTimeEnabled = settingOf(AppSettings.KEY_READING_TIME) { isReadingTimeEstimationEnabled }
		SettingsGroup(stringResource(R.string.extras)) {
			row { corners ->
				LinkRow(
					title = stringResource(R.string.suggestions),
					corners = corners,
					onClick = { openPage(SuggestionsSettingsFragment::class.java) },
					modifier = Modifier.setting(AppSettings.KEY_SUGGESTIONS),
					support = stringResource(if (isSuggestionsEnabled) R.string.services_on else R.string.services_off),
				)
			}
			row { corners ->
				SwitchRow(
					title = stringResource(R.string.related_manga),
					isChecked = isRelatedEnabled,
					corners = corners,
					onChange = { prefs.edit().putBoolean(AppSettings.KEY_RELATED_MANGA, it).apply() },
					modifier = Modifier.setting(AppSettings.KEY_RELATED_MANGA),
					color = MaterialTheme.colorScheme.surfaceContainerLow,
				)
			}
			row { corners -> StatsRow(isStatsEnabled, corners) }
			row { corners ->
				SwitchRow(
					title = stringResource(R.string.reading_time_estimation),
					isChecked = isReadingTimeEnabled,
					corners = corners,
					onChange = { prefs.edit().putBoolean(AppSettings.KEY_READING_TIME, it).apply() },
					modifier = Modifier.setting(AppSettings.KEY_READING_TIME),
					color = MaterialTheme.colorScheme.surfaceContainerLow,
				)
			}
		}
	}

	/** The row opens the statistics, and only the switch turns them on or off. */
	@Composable
	private fun StatsRow(isEnabled: Boolean, corners: Corners) {
		val title = stringResource(R.string.reading_stats)
		ActionRow(
			title = title,
			corners = corners,
			onClick = { router.openStatistic() },
			modifier = Modifier.setting(AppSettings.KEY_STATS_ENABLED),
			color = MaterialTheme.colorScheme.surfaceContainerLow,
			trailing = {
				Box(
					modifier = Modifier
						.size(56.dp, 48.dp)
						.toggleable(
							value = isEnabled,
							role = Role.Switch,
							onValueChange = { prefs.edit().putBoolean(AppSettings.KEY_STATS_ENABLED, it).apply() },
						)
						.semantics { contentDescription = title },
					contentAlignment = Alignment.Center,
				) {
					InkSwitch(isEnabled)
				}
			},
		)
	}

	@Composable
	private fun DisableableRow(
		title: String,
		support: String?,
		isEnabled: Boolean,
		corners: Corners,
		onClick: () -> Unit,
		modifier: Modifier,
		icon: Int = 0,
	) {
		if (isEnabled) {
			LinkRow(title, corners, onClick, modifier, support, icon)
		} else {
			DisabledRow(title, support, corners, modifier)
		}
	}

	private fun openPage(fragment: Class<out Fragment>) {
		(activity as? SettingsActivity)?.openFragment(fragment, null, false)
	}

	private fun keyOf(service: ScrobblerService) = when (service) {
		ScrobblerService.SHIKIMORI -> AppSettings.KEY_SHIKIMORI
		ScrobblerService.ANILIST -> AppSettings.KEY_ANILIST
		ScrobblerService.MAL -> AppSettings.KEY_MAL
		ScrobblerService.KITSU -> AppSettings.KEY_KITSU
	}

	private fun onSyncClick() {
		val am = AccountManager.get(requireContext())
		val accountType = getString(R.string.account_type_sync)
		val account = am.getAccountsByType(accountType).firstOrNull()
		if (account == null) {
			am.addAccount(accountType, accountType, null, null, requireActivity(), null, null)
		} else if (!router.openSystemSyncSettings(account)) {
			Snackbar.make(snackbarHost, R.string.operation_not_supported, Snackbar.LENGTH_SHORT).show()
		}
	}

	private fun bindAccount(service: ScrobblerService) {
		if (!scrobblerAuthHelper.isAuthorized(service)) {
			accounts.remove(service)
			return
		}
		val username = scrobblerAuthHelper.getCachedUser(service)?.nickname
		if (username != null) {
			accounts[service] = getString(R.string.logged_in_as, username)
		} else {
			accounts[service] = getString(R.string.loading_)
			viewLifecycleScope.launch {
				accounts[service] = withContext(Dispatchers.Default) {
					runCatching {
						val user = scrobblerAuthHelper.getUser(service)
						getString(R.string.logged_in_as, user.nickname)
					}.getOrElse {
						it.printStackTraceDebug()
						it.getDisplayMessage(resources)
					}
				}
			}
		}
	}

	private fun onTrackerClick(service: ScrobblerService) {
		if (!scrobblerAuthHelper.isAuthorized(service)) {
			confirmScrobblerAuth(service)
		} else {
			router.openScrobblerSettings(service)
		}
	}

	private fun bindSyncSummary() {
		viewLifecycleScope.launch {
			val account = withContext(Dispatchers.Default) {
				val type = getString(R.string.account_type_sync)
				AccountManager.get(requireContext()).getAccountsByType(type).firstOrNull()
			}
			syncSummary = when {
				account == null -> getString(R.string.services_sync_needs_server)
				syncController.isEnabled(account) -> account.name
				else -> getString(R.string.disabled)
			}
			hasSyncAccount = account != null
		}
	}

	private fun confirmScrobblerAuth(service: ScrobblerService) {
		val context = context ?: return
		val signIn = DialogAction(getString(R.string.sign_in), isPrimary = true) {
			scrobblerAuthHelper.startAuth(context, service).onFailure {
				Snackbar.make(snackbarHost, it.getDisplayMessage(resources), Snackbar.LENGTH_LONG).show()
			}
		}
		context.showDialog(
			title = getString(service.titleResId),
			message = getString(R.string.scrobbler_auth_intro, getString(service.titleResId)),
			actions = listOf(DialogAction(getString(android.R.string.cancel)), signIn),
		)
	}

	private companion object {

		val SERVICES = listOf(
			ScrobblerService.MAL,
			ScrobblerService.ANILIST,
			ScrobblerService.KITSU,
			ScrobblerService.SHIKIMORI,
		)
	}
}
