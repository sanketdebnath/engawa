package org.koitharu.kotatsu.settings

import android.os.Bundle
import android.view.View
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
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
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.network.BaseHttpClient
import org.koitharu.kotatsu.core.prefs.AppSettings
import org.koitharu.kotatsu.core.ui.compose.DialogAction
import org.koitharu.kotatsu.core.ui.compose.PrimaryButton
import org.koitharu.kotatsu.core.ui.compose.SectionTitle
import org.koitharu.kotatsu.core.ui.compose.SegmentedRow
import org.koitharu.kotatsu.core.ui.compose.TonalButton
import org.koitharu.kotatsu.core.ui.compose.showDialog
import org.koitharu.kotatsu.core.util.ext.getDisplayMessage
import org.koitharu.kotatsu.core.util.ext.printStackTraceDebug
import org.koitharu.kotatsu.core.util.ext.viewLifecycleScope
import org.koitharu.kotatsu.library.ui.PrivateTextInput
import org.koitharu.kotatsu.library.ui.searchFieldColors
import org.koitharu.kotatsu.parsers.util.await
import org.koitharu.kotatsu.settings.compose.SettingsPageFragment
import org.koitharu.kotatsu.settings.compose.setting
import org.koitharu.kotatsu.settings.utils.validation.DomainValidator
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

	@Composable
	override fun ColumnScope.Page() {
		val type = settingOf(AppSettings.KEY_PROXY_TYPE) { proxyType }
		val isEnabled = type != Proxy.Type.DIRECT
		val typeNames = stringArrayResource(R.array.proxy_types)
		val isAddressValid = isValidProxyAddress(form.address)
		val isPortValid = isValidProxyPort(form.port)
		val isValid = isAddressValid && isPortValid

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
				nameOf = { typeNames.getOrElse(it.ordinal) { _ -> it.name } },
				onClick = { prefs.edit { putString(AppSettings.KEY_PROXY_TYPE, it.name) } },
			)
		}
		Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
			Field(
				value = form.address,
				onChange = { form.address = it },
				label = R.string.address,
				isEnabled = isEnabled,
				error = if (isAddressValid) null else R.string.invalid_domain_message,
				keyboardType = KeyboardType.Uri,
				modifier = Modifier
					.weight(2f)
					.setting(AppSettings.KEY_PROXY_ADDRESS),
			)
			Field(
				value = form.port,
				onChange = { form.port = it },
				label = R.string.port,
				isEnabled = isEnabled,
				error = if (isPortValid) null else R.string.invalid_port_number,
				keyboardType = KeyboardType.Number,
				modifier = Modifier
					.weight(1f)
					.setting(AppSettings.KEY_PROXY_PORT),
			)
		}
		Column(
			modifier = Modifier.setting(AppSettings.KEY_PROXY_AUTH),
			verticalArrangement = Arrangement.spacedBy(10.dp),
		) {
			SectionTitle(stringResource(R.string.authorization_optional))
			PrivateTextInput(isPrivate = true) {
				Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
					Field(
						value = form.login,
						onChange = { form.login = it },
						label = R.string.username,
						isEnabled = isEnabled,
						modifier = Modifier
							.fillMaxWidth()
							.setting(AppSettings.KEY_PROXY_LOGIN),
					)
					Field(
						value = form.password,
						onChange = { form.password = it },
						label = R.string.password,
						isEnabled = isEnabled,
						keyboardType = KeyboardType.Password,
						visualTransformation = PasswordVisualTransformation(),
						modifier = Modifier
							.fillMaxWidth()
							.setting(AppSettings.KEY_PROXY_PASSWORD),
					)
				}
			}
		}
		Row(
			modifier = Modifier.setting(AppSettings.KEY_PROXY_TEST),
			horizontalArrangement = Arrangement.spacedBy(8.dp),
		) {
			TonalButton(
				title = stringResource(if (isTesting) R.string.loading_ else R.string.test_connection),
				onClick = {
					// The client reads the saved values
					save()
					testConnection()
				},
				modifier = Modifier.weight(1f),
				isEnabled = isEnabled && isValid && !isTesting,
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
	}

	@Composable
	private fun Field(
		value: String,
		onChange: (String) -> Unit,
		@StringRes label: Int,
		isEnabled: Boolean,
		modifier: Modifier,
		@StringRes error: Int? = null,
		keyboardType: KeyboardType = KeyboardType.Text,
		visualTransformation: VisualTransformation = VisualTransformation.None,
	) {
		TextField(
			value = value,
			onValueChange = onChange,
			modifier = modifier,
			enabled = isEnabled,
			label = { Text(stringResource(label)) },
			supportingText = error?.let { { Text(stringResource(it)) } },
			isError = error != null,
			singleLine = true,
			keyboardOptions = KeyboardOptions(keyboardType = keyboardType, autoCorrectEnabled = false),
			visualTransformation = visualTransformation,
			shape = RoundedCornerShape(20.dp),
			colors = searchFieldColors(),
		)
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
