package io.github.sanketdebnath.engawa.sync.ui

import android.accounts.Account
import android.accounts.AccountAuthenticatorResponse
import android.accounts.AccountManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentResultListener
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeActivity
import io.github.sanketdebnath.engawa.core.ui.compose.DialogAction
import io.github.sanketdebnath.engawa.core.ui.compose.showDialog
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayMessage
import io.github.sanketdebnath.engawa.core.util.ext.getParcelableExtraCompat
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.sync.data.SyncSettings
import io.github.sanketdebnath.engawa.sync.domain.SyncAuthResult

@AndroidEntryPoint
class SyncAuthActivity : ComposeActivity(), FragmentResultListener {

	private var accountAuthenticatorResponse: AccountAuthenticatorResponse? = null
	private var resultBundle: Bundle? = null

	private val viewModel by viewModels<SyncAuthViewModel>()

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		accountAuthenticatorResponse =
			intent.getParcelableExtraCompat(AccountManager.KEY_ACCOUNT_AUTHENTICATOR_RESPONSE)
		accountAuthenticatorResponse?.onRequestContinued()
		setScreen {
			val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
			SyncAuthScreen(
				isLoading = isLoading,
				onBack = { onBackPressedDispatcher.onBackPressed() },
				onChooseServer = { SyncHostDialogFragment.show(supportFragmentManager, viewModel.syncURL.value) },
				onSignIn = viewModel::obtainToken,
			)
		}

		viewModel.onTokenObtained.observeEvent(this, ::onTokenReceived)
		viewModel.onError.observeEvent(this, ::onError)
		viewModel.onAccountAlreadyExists.observeEvent(this) {
			onAccountAlreadyExists()
		}

		supportFragmentManager.setFragmentResultListener(SyncHostDialogFragment.REQUEST_KEY, this, this)
	}

	override fun onFragmentResult(requestKey: String, result: Bundle) {
		val syncURL = result.getString(SyncHostDialogFragment.KEY_SYNC_URL) ?: return
		viewModel.syncURL.value = syncURL
	}

	override fun finish() {
		accountAuthenticatorResponse?.let { response ->
			resultBundle?.also {
				response.onResult(it)
			} ?: response.onError(AccountManager.ERROR_CODE_CANCELED, getString(R.string.canceled))
		}
		super.finish()
	}

	private fun onError(error: Throwable) {
		showDialog(
			title = getString(R.string.error),
			message = error.getDisplayMessage(resources),
			actions = listOf(DialogAction(getString(R.string.close))),
		)
	}

	private fun onTokenReceived(authResult: SyncAuthResult) {
		val am = AccountManager.get(this)
		val account = Account(authResult.email, getString(R.string.account_type_sync))
		val userdata = Bundle(1)
		userdata.putString(SyncSettings.KEY_SYNC_URL, authResult.syncURL)
		val result = Bundle()
		if (am.addAccountExplicitly(account, authResult.password, userdata)) {
			result.putString(AccountManager.KEY_ACCOUNT_NAME, account.name)
			result.putString(AccountManager.KEY_ACCOUNT_TYPE, account.type)
			result.putString(AccountManager.KEY_AUTHTOKEN, authResult.token)
			am.setAuthToken(account, account.type, authResult.token)
		} else {
			result.putString(AccountManager.KEY_ERROR_MESSAGE, getString(R.string.account_already_exists))
		}
		resultBundle = result
		setResult(RESULT_OK)
		finish()
	}

	private fun onAccountAlreadyExists() {
		Toast.makeText(this, R.string.account_already_exists, Toast.LENGTH_SHORT)
			.show()
		accountAuthenticatorResponse?.onError(
			AccountManager.ERROR_CODE_UNSUPPORTED_OPERATION,
			getString(R.string.account_already_exists),
		)
		super.finishAfterTransition()
	}
}
