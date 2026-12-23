package org.koitharu.kotatsu.settings

import android.os.Bundle
import android.view.View
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.exceptions.resolve.SnackbarErrorObserver
import org.koitharu.kotatsu.core.network.DoHProvider
import org.koitharu.kotatsu.core.prefs.AppSettings
import org.koitharu.kotatsu.core.prefs.NetworkPolicy
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.SwitchRow
import org.koitharu.kotatsu.core.ui.compose.TonalButton
import org.koitharu.kotatsu.core.util.FileSize
import org.koitharu.kotatsu.core.util.ext.observeEvent
import org.koitharu.kotatsu.settings.compose.ChoiceRow
import org.koitharu.kotatsu.settings.compose.LinkRow
import org.koitharu.kotatsu.settings.compose.SettingsGroup
import org.koitharu.kotatsu.settings.compose.SettingsPageFragment
import org.koitharu.kotatsu.settings.compose.setting
import org.koitharu.kotatsu.settings.userdata.storage.DataCleanupSettingsFragment
import org.koitharu.kotatsu.settings.userdata.storage.StorageUsage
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
		UsageCard(usage)
		LoadingGroup()
		ConnectionGroup()
	}

	@OptIn(ExperimentalLayoutApi::class)
	@Composable
	private fun UsageCard(usage: StorageUsage?) {
		val context = LocalContext.current
		val colors = MaterialTheme.colorScheme
		Surface(
			modifier = Modifier
				.fillMaxWidth()
				.setting(AppSettings.KEY_STORAGE_USAGE),
			shape = RoundedCornerShape(32.dp),
			color = colors.surfaceContainerLow,
		) {
			Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
				val used = usage?.run { savedManga.bytes + pagesCache.bytes + otherCache.bytes }
				Text(
					text = used?.let {
						stringResource(R.string.storage_used_pattern, FileSize.BYTES.format(context, it))
					} ?: stringResource(R.string.computing_),
					style = MaterialTheme.typography.headlineMedium,
				)
				val parts = listOf(
					Triple(usage?.savedManga, R.string.saved_manga, colors.onSurface),
					Triple(usage?.pagesCache, R.string.pages_cache, colors.onSurfaceVariant),
					Triple(usage?.otherCache, R.string.other_cache, colors.outline),
					Triple(usage?.available, R.string.available, colors.secondaryContainer),
				)
				UsageBar(parts.map { (item, _, color) -> (item?.percent ?: 0f) to color })
				FlowRow(
					horizontalArrangement = Arrangement.spacedBy(16.dp),
					verticalArrangement = Arrangement.spacedBy(6.dp),
				) {
					parts.forEach { (item, label, color) -> UsageLabel(item, label, color) }
				}
				TonalButton(
					title = stringResource(R.string.free_up_space),
					onClick = {
						(activity as? SettingsActivity)
							?.openFragment(DataCleanupSettingsFragment::class.java, null, false)
					},
					modifier = Modifier.fillMaxWidth(),
				)
			}
		}
	}

	@Composable
	private fun UsageBar(parts: List<Pair<Float, Color>>) {
		Row(
			Modifier
				.fillMaxWidth()
				.height(24.dp)
				.clip(RoundedCornerShape(12.dp))
				.background(MaterialTheme.colorScheme.secondaryContainer),
		) {
			// A weight must be positive, which also leaves out the NaN of an empty disk
			parts.filter { it.first > 0f }.forEach { (percent, color) ->
				Box(
					Modifier
						.weight(percent)
						.fillMaxHeight()
						.background(color),
				)
			}
		}
	}

	@Composable
	private fun UsageLabel(item: StorageUsage.Item?, @StringRes label: Int, color: Color) {
		Row(
			horizontalArrangement = Arrangement.spacedBy(6.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Box(
				Modifier
					.size(10.dp)
					.clip(CircleShape)
					.background(color),
			)
			val name = stringResource(label)
			Text(
				text = if (item == null) {
					name
				} else {
					val size = FileSize.BYTES.format(LocalContext.current, item.bytes)
					stringResource(R.string.memory_usage_pattern, size, name)
				},
				style = MaterialTheme.typography.labelLarge,
			)
		}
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
