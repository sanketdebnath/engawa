package io.github.sanketdebnath.engawa.core.ui.dialog

import android.os.Bundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.github.AppUpdateRepository
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.SheetScaffold
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.util.ext.copyToClipboard
import io.github.sanketdebnath.engawa.core.util.ext.getCauseUrl
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayMessage
import io.github.sanketdebnath.engawa.core.util.ext.isHttpUrl
import io.github.sanketdebnath.engawa.core.util.ext.requireSerializable
import java.net.SocketTimeoutException
import javax.inject.Inject

@AndroidEntryPoint
class ErrorDetailsDialog : ComposeSheet() {

	private lateinit var exception: Throwable

	@Inject
	lateinit var appUpdateRepository: AppUpdateRepository

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		val args = requireArguments()
		exception = args.requireSerializable(AppRouter.KEY_ERROR)
	}

	@Composable
	override fun Content() {
		val url = exception.getCauseUrl()?.takeIf { it.isHttpUrl() }
		val isUpdateAvailable = appUpdateRepository.isUpdateAvailable
		val host = url?.toUri()?.host
		val sentence = if (exception is SocketTimeoutException && host != null) {
			stringResource(R.string.error_timeout, host)
		} else {
			exception.getDisplayMessage(LocalResources.current)
		}
		val technical = listOfNotNull(exception.javaClass.simpleName, exception.message).joinToString(": ")
		SheetScaffold(
			title = stringResource(if (url != null) R.string.error_headline_page else R.string.error_occurred),
			footer = {
				Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
					// Only one button can be the primary one, and updating is the better fix
					if (isUpdateAvailable) {
						PrimaryButton(
							title = stringResource(R.string.update),
							onClick = {
								router.openAppUpdate()
								dismiss()
							},
							modifier = Modifier.fillMaxWidth(),
						)
					}
					if (url != null) {
						BrowserButton(url, isPrimary = !isUpdateAvailable)
					}
					Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
						TonalButton(
							title = stringResource(androidx.preference.R.string.copy),
							onClick = ::copyDetails,
							modifier = Modifier.weight(1f),
						)
						TonalButton(
							title = stringResource(R.string.close),
							onClick = ::dismiss,
							modifier = Modifier.weight(1f),
						)
					}
				}
			},
		) {
			Text(sentence, style = MaterialTheme.typography.bodyLarge)
			Surface(
				modifier = Modifier.fillMaxWidth(),
				shape = RoundedCornerShape(18.dp),
				color = MaterialTheme.colorScheme.surfaceContainerHigh,
				contentColor = MaterialTheme.colorScheme.onSurface,
			) {
				SelectionContainer {
					Text(
						text = technical,
						modifier = Modifier.padding(16.dp),
						style = MaterialTheme.typography.bodyMedium,
					)
				}
			}
			if (url != null) {
				Text(stringResource(R.string.error_disclaimer_manga), style = MaterialTheme.typography.bodySmall)
			}
			if (isUpdateAvailable) {
				Text(stringResource(R.string.error_disclaimer_app_outdated), style = MaterialTheme.typography.bodySmall)
			}
		}
	}

	@Composable
	private fun BrowserButton(url: String, isPrimary: Boolean) {
		val onClick = { router.openBrowser(url = url, source = null, title = null) }
		if (isPrimary) {
			PrimaryButton(stringResource(R.string.open_in_browser), onClick, Modifier.fillMaxWidth())
		} else {
			TonalButton(stringResource(R.string.open_in_browser), onClick, Modifier.fillMaxWidth())
		}
	}

	private fun copyDetails() {
		context?.copyToClipboard(getString(R.string.error), exception.stackTraceToString())
		dismiss()
	}
}
