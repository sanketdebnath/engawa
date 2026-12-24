package org.koitharu.kotatsu.settings

import android.accounts.AccountManager
import android.os.Bundle
import android.view.View
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.nav.router
import org.koitharu.kotatsu.core.prefs.AppSettings
import org.koitharu.kotatsu.core.ui.compose.ActionRow
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.DialogAction
import org.koitharu.kotatsu.core.ui.compose.InkSwitch
import org.koitharu.kotatsu.core.ui.compose.PressableSurface
import org.koitharu.kotatsu.core.ui.compose.SwitchRow
import org.koitharu.kotatsu.core.ui.compose.showDialog
import org.koitharu.kotatsu.core.util.ext.getDisplayMessage
import org.koitharu.kotatsu.core.util.ext.printStackTraceDebug
import org.koitharu.kotatsu.core.util.ext.viewLifecycleScope
import org.koitharu.kotatsu.scrobbling.common.domain.model.ScrobblerService
import org.koitharu.kotatsu.scrobbling.common.ui.ScrobblerAuthHelper
import org.koitharu.kotatsu.settings.compose.DisabledRow
import org.koitharu.kotatsu.settings.compose.LinkRow
import org.koitharu.kotatsu.settings.compose.SettingsGroup
import org.koitharu.kotatsu.settings.compose.SettingsPageFragment
import org.koitharu.kotatsu.settings.compose.setting
import org.koitharu.kotatsu.settings.discord.DiscordSettingsFragment
import org.koitharu.kotatsu.sync.domain.SyncController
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
		Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
			SettingsGroup(stringResource(R.string.tracking)) {
				connected.forEach { service ->
					row { corners ->
						LinkRow(
							title = stringResource(service.titleResId),
							corners = corners,
							onClick = { onTrackerClick(service) },
							modifier = Modifier.setting(keyOf(service)),
							support = accounts[service],
							icon = service.iconResId,
						)
					}
				}
			}
			// Discord is the last tile, so it has no service of its own here
			(others + null).chunked(2).forEach { pair ->
				Row(
					modifier = Modifier
						.height(IntrinsicSize.Max)
						.padding(top = 5.dp),
					horizontalArrangement = Arrangement.spacedBy(8.dp),
				) {
					pair.forEach { service ->
						val modifier = Modifier
							.weight(1f)
							.fillMaxHeight()
						if (service != null) {
							TrackerTile(
								title = stringResource(service.titleResId),
								icon = service.iconResId,
								onClick = { onTrackerClick(service) },
								modifier = modifier.setting(keyOf(service)),
							)
						} else {
							val isDiscordOn = settingOf(AppSettings.KEY_DISCORD_RPC) { isDiscordRpcEnabled }
							TrackerTile(
								title = stringResource(R.string.discord),
								icon = R.drawable.ic_discord,
								onClick = { openPage(DiscordSettingsFragment::class.java) },
								modifier = modifier.setting(AppSettings.KEY_DISCORD_RPC),
								support = stringResource(
									if (isDiscordOn) R.string.enabled else R.string.connect_account,
								),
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
	private fun TrackerTile(
		title: String,
		@DrawableRes icon: Int,
		onClick: () -> Unit,
		modifier: Modifier,
		support: String = stringResource(R.string.connect_account),
	) {
		PressableSurface(
			onClick = onClick,
			corners = Corners(30.dp),
			color = MaterialTheme.colorScheme.surfaceContainerLow,
			modifier = modifier,
		) {
			Column(
				modifier = Modifier
					.heightIn(min = 104.dp)
					.padding(16.dp),
				verticalArrangement = Arrangement.spacedBy(8.dp),
			) {
				Icon(painterResource(icon), contentDescription = null, Modifier.size(28.dp))
				Column {
					Text(title, style = MaterialTheme.typography.titleSmall)
					Text(
						text = support,
						style = MaterialTheme.typography.bodyMedium,
						color = MaterialTheme.colorScheme.onSurfaceVariant,
					)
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
					title = stringResource(R.string.sync),
					support = syncSummary ?: stringResource(R.string.sync_title),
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
					support = stringResource(if (isSuggestionsEnabled) R.string.enabled else R.string.disabled),
				)
			}
			row { corners ->
				SwitchRow(
					title = stringResource(R.string.related_manga),
					isChecked = isRelatedEnabled,
					corners = corners,
					onChange = { prefs.edit().putBoolean(AppSettings.KEY_RELATED_MANGA, it).apply() },
					modifier = Modifier.setting(AppSettings.KEY_RELATED_MANGA),
					support = stringResource(R.string.related_manga_summary),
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
					support = stringResource(R.string.reading_time_estimation_summary),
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
			support = stringResource(if (isEnabled) R.string.enabled else R.string.disabled),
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
	) {
		if (isEnabled) {
			LinkRow(title, corners, onClick, modifier, support)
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
				account == null -> getString(R.string.sync_title)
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
