package io.github.sanketdebnath.engawa.settings

import android.os.Bundle
import android.view.View
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.SnackbarErrorObserver
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.network.DoHProvider
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.NetworkPolicy
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.SwitchRow
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.settings.compose.ChoiceRow
import io.github.sanketdebnath.engawa.settings.compose.LinkRow
import io.github.sanketdebnath.engawa.settings.compose.SettingsGroup
import io.github.sanketdebnath.engawa.settings.compose.SettingsPageFragment
import io.github.sanketdebnath.engawa.settings.compose.setting
import io.github.sanketdebnath.engawa.settings.userdata.storage.DataCleanupSettingsFragment
import java.net.Proxy

@AndroidEntryPoint
class StorageAndNetworkSettingsFragment : SettingsPageFragment(R.string.storage_and_network) {

	private val viewModel by viewModels<StorageAndNetworkSettingsViewModel>()

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		viewModel.onError.observeEvent(viewLifecycleOwner, SnackbarErrorObserver(view, this))
	}

	@Composable
	override fun ColumnScope.Page() {
		val usage by viewModel.storageUsage.collectAsStateWithLifecycle()
		val saved by viewModel.savedManga.collectAsStateWithLifecycle()
		UsageCard(
			usage = usage,
			onFreeUpClick = {
				(activity as? SettingsActivity)?.openFragment(DataCleanupSettingsFragment::class.java, null, false)
			},
			modifier = Modifier.setting(AppSettings.KEY_STORAGE_USAGE),
		)
		BiggestManga(saved.orEmpty()) { router.openDetails(it) }
		LoadingGroup()
		ConnectionGroup()
	}

	@Composable
	private fun LoadingGroup() {
		val prefetch = settingOf(AppSettings.KEY_PREFETCH_CONTENT) {
			storedPolicy(AppSettings.KEY_PREFETCH_CONTENT, NetworkPolicy.NEVER)
		}
		val preload = settingOf(AppSettings.KEY_PAGES_PRELOAD) {
			storedPolicy(AppSettings.KEY_PAGES_PRELOAD, NetworkPolicy.NON_METERED)
		}
		val imagesProxy = settingOf(AppSettings.KEY_IMAGES_PROXY) { imagesProxy }
		val proxyNames = stringArrayResource(R.array.image_proxies)
		val proxyValues = stringArrayResource(R.array.values_image_proxies).map { it.toInt() }
		SettingsGroup(stringResource(R.string.loading_group)) {
			row { corners -> PolicyRow(R.string.prefetch_content, AppSettings.KEY_PREFETCH_CONTENT, prefetch, corners) }
			row { corners -> PolicyRow(R.string.preload_pages, AppSettings.KEY_PAGES_PRELOAD, preload, corners) }
			row { corners ->
				ChoiceRow(
					title = stringResource(R.string.images_proxy_title),
					items = proxyValues,
					selected = imagesProxy,
					nameOf = { proxyNames.getOrElse(proxyValues.indexOf(it)) { _ -> "" } },
					corners = corners,
					onSelect = { putString(AppSettings.KEY_IMAGES_PROXY, it.toString()) },
					modifier = Modifier.setting(AppSettings.KEY_IMAGES_PROXY),
				)
			}
		}
	}

	@Composable
	private fun PolicyRow(@StringRes title: Int, key: String, selected: NetworkPolicy, corners: Corners) {
		ChoiceRow(
			title = stringResource(title),
			items = listOf(NetworkPolicy.ALWAYS, NetworkPolicy.NON_METERED, NetworkPolicy.NEVER),
			selected = selected,
			nameOf = {
				stringResource(
					when (it) {
						NetworkPolicy.ALWAYS -> R.string.always
						NetworkPolicy.NON_METERED -> R.string.only_using_wifi
						NetworkPolicy.NEVER -> R.string.never
					},
				)
			},
			corners = corners,
			// The stored numbers are those of values_network_policy
			onSelect = {
				val value = when (it) {
					NetworkPolicy.NEVER -> "0"
					NetworkPolicy.ALWAYS -> "1"
					NetworkPolicy.NON_METERED -> "2"
				}
				putString(key, value)
			},
			modifier = Modifier.setting(key),
		)
	}

	@Composable
	private fun ConnectionGroup() {
		val proxyType = settingOf(AppSettings.KEY_PROXY_TYPE) { proxyType }
		val proxyAddress = settingOf(AppSettings.KEY_PROXY_ADDRESS) { proxyAddress }
		val proxyPort = settingOf(AppSettings.KEY_PROXY_PORT) { proxyPort }
		val doh = settingOf(AppSettings.KEY_DOH) { dnsOverHttps }
		val isOfflineCheckDisabled = settingOf(AppSettings.KEY_OFFLINE_DISABLED) { isOfflineCheckDisabled }
		val isAdBlockEnabled = settingOf(AppSettings.KEY_ADBLOCK) { isAdBlockEnabled }
		val dohNames = stringArrayResource(R.array.doh_providers)
		SettingsGroup(stringResource(R.string.connection)) {
			row { corners ->
				LinkRow(
					title = stringResource(R.string.proxy),
					corners = corners,
					onClick = {
						(activity as? SettingsActivity)?.openFragment(ProxySettingsFragment::class.java, null, false)
					},
					modifier = Modifier.setting(AppSettings.KEY_PROXY),
					support = when (proxyState(proxyType, proxyAddress, proxyPort)) {
						ProxyState.DISABLED -> stringResource(R.string.disabled)
						ProxyState.INVALID -> stringResource(R.string.invalid_proxy_configuration)
						ProxyState.ACTIVE -> "$proxyAddress:$proxyPort"
					},
				)
			}
			row { corners ->
				ChoiceRow(
					title = stringResource(R.string.dns_over_https),
					items = DoHProvider.entries,
					selected = doh,
					nameOf = { dohNames.getOrElse(it.ordinal) { _ -> it.name } },
					corners = corners,
					onSelect = { putString(AppSettings.KEY_DOH, it.name) },
					modifier = Modifier.setting(AppSettings.KEY_DOH),
				)
			}
			row { corners ->
				SwitchRow(
					title = stringResource(R.string.disable_connectivity_check),
					isChecked = isOfflineCheckDisabled,
					corners = corners,
					onChange = { putBoolean(AppSettings.KEY_OFFLINE_DISABLED, it) },
					modifier = Modifier.setting(AppSettings.KEY_OFFLINE_DISABLED),
					support = stringResource(R.string.disable_connectivity_check_summary),
					color = MaterialTheme.colorScheme.surfaceContainerLow,
				)
			}
			row { corners ->
				SwitchRow(
					title = stringResource(R.string.adblock),
					isChecked = isAdBlockEnabled,
					corners = corners,
					onChange = { putBoolean(AppSettings.KEY_ADBLOCK, it) },
					modifier = Modifier.setting(AppSettings.KEY_ADBLOCK),
					support = stringResource(R.string.adblock_summary),
					color = MaterialTheme.colorScheme.surfaceContainerLow,
				)
			}
		}
	}

	/** The getters of [AppSettings] answer whether loading is allowed now, not what was chosen. */
	private fun storedPolicy(key: String, default: NetworkPolicy) = NetworkPolicy.from(prefs.getString(key, null), default)

	private fun putString(key: String, value: String) = prefs.edit { putString(key, value) }

	private fun putBoolean(key: String, value: Boolean) = prefs.edit { putBoolean(key, value) }
}

internal enum class ProxyState { DISABLED, INVALID, ACTIVE }

internal fun proxyState(type: Proxy.Type, address: String?, port: Int): ProxyState = when {
	type == Proxy.Type.DIRECT -> ProxyState.DISABLED
	address.isNullOrEmpty() || port == 0 -> ProxyState.INVALID
	else -> ProxyState.ACTIVE
}
