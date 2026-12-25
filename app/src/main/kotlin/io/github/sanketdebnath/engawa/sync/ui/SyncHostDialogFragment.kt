package io.github.sanketdebnath.engawa.sync.ui

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.URLUtil
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.os.bundleOf
import androidx.fragment.app.FragmentManager
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.ChoiceChip
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeBinding
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.SheetScaffold
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.util.ext.isHttpUrl
import io.github.sanketdebnath.engawa.core.util.ext.withArgs
import org.koitharu.kotatsu.parsers.util.ifNullOrEmpty
import io.github.sanketdebnath.engawa.settings.protect.FormField
import io.github.sanketdebnath.engawa.settings.utils.validation.DomainValidator
import io.github.sanketdebnath.engawa.sync.data.SyncSettings
import javax.inject.Inject

@AndroidEntryPoint
class SyncHostDialogFragment : ComposeSheet() {

	@Inject
	lateinit var syncSettings: SyncSettings

	override fun onViewBindingCreated(binding: ComposeBinding, savedInstanceState: Bundle?) {
		super.onViewBindingCreated(binding, savedInstanceState)
		isCancelable = false
	}

	@Composable
	override fun Content() {
		var address by rememberSaveable {
			mutableStateOf(arguments?.getString(KEY_SYNC_URL).ifNullOrEmpty { syncSettings.syncUrl })
		}
		SheetScaffold(
			title = stringResource(R.string.server_address),
			footer = {
				Row(
					horizontalArrangement = Arrangement.spacedBy(4.dp),
					verticalAlignment = Alignment.CenterVertically,
				) {
					TonalButton(title = stringResource(android.R.string.cancel), onClick = ::dismiss)
					PrimaryButton(
						title = stringResource(R.string.save),
						onClick = { save(address) },
						modifier = Modifier.weight(1f),
					)
				}
			},
		) {
			Text(stringResource(R.string.sync_host_description), style = MaterialTheme.typography.bodyMedium)
			FormField(
				label = stringResource(R.string.address),
				value = address,
				onValueChange = { address = it },
				error = if (isAcceptableAddress(address)) {
					null
				} else {
					stringResource(R.string.invalid_server_address_message)
				},
				keyboardType = KeyboardType.Uri,
				onImeAction = { save(address) },
			)
			FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
				stringArrayResource(R.array.sync_url_list).forEach { entry ->
					ChoiceChip(title = entry, isSelected = address == entry, onClick = { address = entry })
				}
			}
		}
	}

	/** An invalid address is only marked, not refused, because a local server can have any name. */
	private fun isAcceptableAddress(address: String): Boolean {
		val text = address.trim()
		return text.isEmpty() || URLUtil.isValidUrl(text) || DomainValidator.isValidDomain(text)
	}

	// ponytail: one short account write on the main thread, move it if the sheet ever stutters
	@SuppressLint("ThreadConstraint")
	private fun save(address: String) {
		val url = if (address.isHttpUrl()) address else "https://$address"
		syncSettings.syncUrl = url
		parentFragmentManager.setFragmentResult(REQUEST_KEY, bundleOf(KEY_SYNC_URL to url))
		dismiss()
	}

	companion object {

		private const val TAG = "SyncHostDialogFragment"
		const val REQUEST_KEY = "host"
		const val KEY_SYNC_URL = "host"

		fun show(fm: FragmentManager, syncURL: String?) = SyncHostDialogFragment().withArgs(1) {
			putString(KEY_SYNC_URL, syncURL)
		}.show(fm, TAG)
	}
}
