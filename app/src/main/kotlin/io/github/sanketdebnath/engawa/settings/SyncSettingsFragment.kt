package io.github.sanketdebnath.engawa.settings

import android.os.Bundle
import android.view.View
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentResultListener
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.util.ext.viewLifecycleScope
import io.github.sanketdebnath.engawa.settings.compose.LinkRow
import io.github.sanketdebnath.engawa.settings.compose.SettingsGroup
import io.github.sanketdebnath.engawa.settings.compose.SettingsPageFragment
import io.github.sanketdebnath.engawa.settings.compose.setting
import io.github.sanketdebnath.engawa.sync.data.SyncSettings
import io.github.sanketdebnath.engawa.sync.ui.SyncHostDialogFragment
import javax.inject.Inject

@AndroidEntryPoint
class SyncSettingsFragment : SettingsPageFragment(R.string.sync_settings), FragmentResultListener {

	@Inject
	lateinit var syncSettings: SyncSettings

	private var serverAddress by mutableStateOf("")

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		loadServerAddress()
		childFragmentManager.setFragmentResultListener(SyncHostDialogFragment.REQUEST_KEY, viewLifecycleOwner, this)
	}

	@Composable
	override fun ColumnScope.Page() {
		SettingsGroup(null) {
			row { corners ->
				LinkRow(
					title = stringResource(R.string.server_address),
					corners = corners,
					onClick = { SyncHostDialogFragment.show(childFragmentManager, null) },
					modifier = Modifier.setting(SyncSettings.KEY_SYNC_URL),
					support = serverAddress,
				)
			}
		}
	}

	override fun onFragmentResult(requestKey: String, result: Bundle) {
		loadServerAddress()
	}

	private fun loadServerAddress() {
		viewLifecycleScope.launch {
			serverAddress = withContext(Dispatchers.Default) { syncSettings.syncUrl }
		}
	}
}
