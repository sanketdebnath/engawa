package io.github.sanketdebnath.engawa.main.ui.welcome

import android.accounts.AccountManager
import android.content.DialogInterface
import android.net.Uri
import androidx.activity.result.ActivityResultCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet
import io.github.sanketdebnath.engawa.core.util.ext.tryLaunch
import io.github.sanketdebnath.engawa.main.ui.MainActivity

@AndroidEntryPoint
class WelcomeSheet : ComposeSheet(), ActivityResultCallback<Uri?> {

	private val viewModel by viewModels<WelcomeViewModel>()

	private val backupSelectCall = registerForActivityResult(
		ActivityResultContracts.OpenDocument(),
		this,
	)

	// There is nothing behind it yet
	override val isPageOnTablets = true

	@Composable
	override fun Content() {
		val locales by viewModel.locales.collectAsStateWithLifecycle()
		val types by viewModel.types.collectAsStateWithLifecycle()
		WelcomeContent(
			isFullWindow = isFullWindow,
			locales = locales,
			types = types,
			onLocaleClick = { viewModel.setLocaleChecked(it, it !in locales.selectedItems) },
			onTypeClick = { viewModel.setTypeChecked(it, it !in types.selectedItems) },
			onRestoreClick = ::selectBackup,
			onSyncClick = ::signInToSync,
			onFoldersClick = { router.openDirectoriesSettings() },
			onStartClick = ::dismiss,
		)
	}

	override fun onDismiss(dialog: DialogInterface) {
		super.onDismiss(dialog)
		(activity as? MainActivity)?.requestNotificationsPermission()
	}

	override fun onActivityResult(result: Uri?) {
		if (result != null) {
			router.showBackupRestoreDialog(result)
		}
	}

	private fun selectBackup() {
		if (!backupSelectCall.tryLaunch(arrayOf("*/*"))) {
			Snackbar.make(requireView(), R.string.operation_not_supported, Snackbar.LENGTH_SHORT).show()
		}
	}

	private fun signInToSync() {
		val accountType = getString(R.string.account_type_sync)
		AccountManager.get(requireContext())
			.addAccount(accountType, accountType, null, null, requireActivity(), null, null)
	}
}
