package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.exceptions.CloudFlareException
import io.github.sanketdebnath.engawa.core.exceptions.InteractiveActionRequiredException
import io.github.sanketdebnath.engawa.desktop.network.BrowserRequiredException
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.failed_browser
import io.github.sanketdebnath.engawa.desktop.resources.failed_offline
import io.github.sanketdebnath.engawa.desktop.resources.failed_slow
import io.github.sanketdebnath.engawa.desktop.resources.failed_status
import io.github.sanketdebnath.engawa.desktop.resources.failed_unexpected
import io.github.sanketdebnath.engawa.core.exceptions.UnsupportedFileException
import io.github.sanketdebnath.engawa.ui.resources.text_file_not_supported
import org.jetbrains.compose.resources.stringResource
import org.jsoup.HttpStatusException
import io.github.sanketdebnath.engawa.ui.resources.Res as SharedRes
import java.io.InterruptedIOException
import java.net.SocketException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/** Says in the middle of the screen what is going on there, and what can be done. */
@Composable
fun Notice(title: String, text: String?, actions: (@Composable () -> Unit)? = null) {
	Box(Modifier.fillMaxSize().padding(horizontal = 40.dp), contentAlignment = Alignment.Center) {
		Column(
			Modifier.widthIn(max = 440.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(12.dp),
		) {
			Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
			text?.let {
				Text(
					it,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					style = MaterialTheme.typography.bodyLarge,
					textAlign = TextAlign.Center,
				)
			}
			actions?.invoke()
		}
	}
}

/** Why a website could not be read, in words that tell the reader what to do about it. */
@Composable
fun failureText(error: Throwable): String {
	val cause = generateSequence(error) { it.cause }.last()
	return when {
		error.needsBrowser() -> stringResource(Res.string.failed_browser)
		cause is InterruptedIOException -> stringResource(Res.string.failed_slow)
		cause is UnknownHostException || cause is SocketException || cause is SSLException ->
			stringResource(Res.string.failed_offline)

		cause is HttpStatusException -> stringResource(Res.string.failed_status, cause.statusCode)
		cause is UnsupportedFileException -> stringResource(SharedRes.string.text_file_not_supported)
		else -> stringResource(Res.string.failed_unexpected)
	}
}

/** Trying again cannot help there. */
fun Throwable.needsBrowser(): Boolean = generateSequence(this) { it.cause }
	.any { it is BrowserRequiredException || it is InteractiveActionRequiredException || it is CloudFlareException }
