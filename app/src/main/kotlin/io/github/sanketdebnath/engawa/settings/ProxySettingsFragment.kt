package io.github.sanketdebnath.engawa.settings

import android.os.Bundle
import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.fragment.app.viewModels
import androidx.lifecycle.ViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.network.BaseHttpClient
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.ui.compose.DialogAction
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.compose.SegmentedRow
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.ui.compose.showDialog
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayMessage
import io.github.sanketdebnath.engawa.core.util.ext.printStackTraceDebug
import io.github.sanketdebnath.engawa.core.util.ext.viewLifecycleScope
import io.github.sanketdebnath.engawa.library.ui.PrivateTextInput
import org.koitharu.kotatsu.parsers.util.await
import io.github.sanketdebnath.engawa.settings.compose.KeepTogether
import io.github.sanketdebnath.engawa.settings.compose.SettingsPageFragment
import io.github.sanketdebnath.engawa.settings.compose.setting
import io.github.sanketdebnath.engawa.settings.protect.FormField
import io.github.sanketdebnath.engawa.settings.utils.validation.DomainValidator
import java.net.Proxy
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

@AndroidEntryPoint
class ProxySettingsFragment : SettingsPageFragment(R.string.proxy) {

	private var testJob: Job? = null
	private var isTesting by mutableStateOf(false)

	@Inject
	@BaseHttpClient
	lateinit var okHttpClient: OkHttpClient

	private val form by viewModels<ProxyForm>()

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		if (!form.isFilled) {
			form.address = settings.proxyAddress.orEmpty()
			form.port = prefs.getString(AppSettings.KEY_PROXY_PORT, null).orEmpty()
			form.login = settings.proxyLogin.orEmpty()
			form.password = settings.proxyPassword.orEmpty()
			form.isFilled = true
		}
	}

	/** Leaving the page must not lose what was typed. */
	override fun onStop() {
		save()
		super.onStop()
	}

	override fun onDestroyView() {
		isTesting = false
		super.onDestroyView()
	}

	/** An invalid address or port is left as it was saved before. */
	private fun save() = prefs.edit {
		if (isValidProxyAddress(form.address)) {
			putString(AppSettings.KEY_PROXY_ADDRESS, form.address.trim())
		}
		if (isValidProxyPort(form.port)) {
			putString(AppSettings.KEY_PROXY_PORT, form.port.trim())
		}
		putString(AppSettings.KEY_PROXY_LOGIN, form.login)
		putString(AppSettings.KEY_PROXY_PASSWORD, form.password)
	}

	/** With two panes there may be no page to go back to, and going back would close the settings. */
	private fun leave() {
		val isTwoPane = activity?.findViewById<View>(R.id.container_master) != null
		if (!isTwoPane || parentFragmentManager.backStackEntryCount > 0) {
			requireActivity().onBackPressedDispatcher.onBackPressed()
		}
	}

	override val bottomActions: @Composable RowScope.() -> Unit = {
		val type = settingOf(AppSettings.KEY_PROXY_TYPE) { proxyType }
		val isValid = isValidProxyAddress(form.address) && isValidProxyPort(form.port)
		TonalButton(
			title = stringResource(if (isTesting) R.string.loading_ else R.string.proxy_test),
			onClick = {
				// The client reads the saved values
				save()
				testConnection()
			},
			modifier = Modifier.setting(AppSettings.KEY_PROXY_TEST),
			isEnabled = type != Proxy.Type.DIRECT && isValid && !isTesting,
		)
		PrimaryButton(
			title = stringResource(R.string.save),
			onClick = {
				save()
				leave()
			},
			modifier = Modifier.weight(1f),
			isEnabled = isValid,
		)
	}

	@Composable
	override fun ColumnScope.Page() {
		KeepTogether { Fields() }
	}

	@Composable
	private fun Fields() {
		val type = settingOf(AppSettings.KEY_PROXY_TYPE) { proxyType }
		val isEnabled = type != Proxy.Type.DIRECT

		Text(
			text = stringResource(R.string.proxy_description),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		Column(
			modifier = Modifier.setting(AppSettings.KEY_PROXY_TYPE),
			verticalArrangement = Arrangement.spacedBy(10.dp),
		) {
			SectionTitle(stringResource(R.string.type))
			SegmentedRow(
				items = Proxy.Type.entries,
				isSelected = { it == type },
				nameOf = {
					when (it) {
						Proxy.Type.DIRECT -> stringResource(R.string.off)
						Proxy.Type.HTTP, Proxy.Type.SOCKS -> it.name
					}
				},
				onClick = { prefs.edit { putString(AppSettings.KEY_PROXY_TYPE, it.name) } },
			)
		}
		Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
			FormField(
				label = stringResource(R.string.address),
				value = form.address,
				onValueChange = { form.address = it },
				modifier = Modifier
					.weight(2f)
					.setting(AppSettings.KEY_PROXY_ADDRESS),
				error = if (isValidProxyAddress(form.address)) null else stringResource(R.string.invalid_domain_message),
				isEnabled = isEnabled,
				keyboardType = KeyboardType.Uri,
				placeholder = stringResource(R.string.proxy_address_placeholder),
			)
			FormField(
				label = stringResource(R.string.port),
				value = form.port,
				onValueChange = { form.port = it },
				modifier = Modifier
					.weight(1f)
					.setting(AppSettings.KEY_PROXY_PORT),
				error = if (isValidProxyPort(form.port)) null else stringResource(R.string.invalid_port_number),
				isEnabled = isEnabled,
				keyboardType = KeyboardType.Number,
				placeholder = "8080",
			)
		}
		PrivateTextInput(isPrivate = true) {
			Column(
				modifier = Modifier.setting(AppSettings.KEY_PROXY_AUTH),
				verticalArrangement = Arrangement.spacedBy(14.dp),
			) {
				FormField(
					label = stringResource(R.string.proxy_login),
					value = form.login,
					onValueChange = { form.login = it },
					modifier = Modifier.setting(AppSettings.KEY_PROXY_LOGIN),
					isEnabled = isEnabled,
				)
				FormField(
					label = stringResource(R.string.proxy_password),
					value = form.password,
					onValueChange = { form.password = it },
					modifier = Modifier.setting(AppSettings.KEY_PROXY_PASSWORD),
					isEnabled = isEnabled,
					isSecret = true,
				)
			}
		}
	}

	private fun testConnection() {
		testJob?.cancel()
		testJob = viewLifecycleScope.launch {
			isTesting = true
			try {
				withContext(Dispatchers.Default) {
					val request = Request.Builder()
						.get()
						.url("https://example.com")
						.build()
					okHttpClient.newCall(request).await().use { response ->
						check(response.isSuccessful) { response.message }
					}
				}
				showTestResult(null)
			} catch (e: CancellationException) {
				throw e
			} catch (e: Throwable) {
				e.printStackTraceDebug()
				showTestResult(e)
			} finally {
				isTesting = false
			}
		}
	}

	private fun showTestResult(error: Throwable?) {
		requireContext().showDialog(
			title = getString(R.string.proxy),
			message = error?.getDisplayMessage(resources) ?: getString(R.string.connection_ok),
			actions = listOf(DialogAction(getString(android.R.string.ok), isPrimary = true)),
		)
	}
}

/** Holds what is typed over a rotation. The password must not reach the saved state, so this is not saved. */
class ProxyForm : ViewModel() {
	var isFilled = false
	var address by mutableStateOf("")
	var port by mutableStateOf("")
	var login by mutableStateOf("")
	var password by mutableStateOf("")
}

/** Empty is allowed, the proxy is then reported as not configured. */
internal fun isValidProxyAddress(text: String): Boolean =
	text.isBlank() || DomainValidator.isValidDomain(text.trim())

internal fun isValidProxyPort(text: String): Boolean =
	text.isBlank() || text.trim().toIntOrNull() in 1..65535
