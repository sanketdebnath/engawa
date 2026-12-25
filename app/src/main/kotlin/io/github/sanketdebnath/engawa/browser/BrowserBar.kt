package io.github.sanketdebnath.engawa.browser

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.library.ui.HeaderButton

/** What the bars around the page show. The activity keeps it in step with the page. */
@Stable
class BrowserBarState {

	var title by mutableStateOf("")
	var hint by mutableStateOf<String?>(null)
	var address by mutableStateOf<PageAddress?>(null)
	var canGoBack by mutableStateOf(false)
	var canGoForward by mutableStateOf(false)
	var isLoading by mutableStateOf(false)
	var progress by mutableIntStateOf(0)
}

private const val PROGRESS_MAX = 100

/** The bar, with a line below it while the page loads. */
@Composable
fun BrowserBar(state: BrowserBarState, onClose: () -> Unit, onReload: () -> Unit) {
	Column {
		AddressBar(state, onClose, onReload)
		// The room is kept also when nothing loads, so that the page does not jump
		Box(
			modifier = Modifier
				.fillMaxWidth()
				.height(12.dp)
				.padding(horizontal = 40.dp),
			contentAlignment = Alignment.Center,
		) {
			if (state.isLoading) {
				LoadingLine(state.progress)
			}
		}
	}
}

@Composable
private fun LoadingLine(progress: Int) {
	val color = MaterialTheme.colorScheme.onSurface
	val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
	if (progress in 1 until PROGRESS_MAX) {
		LinearProgressIndicator(
			progress = { progress / PROGRESS_MAX.toFloat() },
			modifier = Modifier.fillMaxWidth(),
			color = color,
			trackColor = trackColor,
		)
	} else {
		LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = color, trackColor = trackColor)
	}
}

@Composable
private fun AddressBar(state: BrowserBarState, onClose: () -> Unit, onReload: () -> Unit) {
	Surface(
		modifier = Modifier
			.fillMaxWidth()
			.padding(start = 12.dp, end = 12.dp, top = 6.dp),
		shape = RoundedCornerShape(28.dp),
		color = MaterialTheme.colorScheme.surfaceContainerHigh,
		contentColor = MaterialTheme.colorScheme.onSurface,
	) {
		Row(
			modifier = Modifier
				.heightIn(min = 56.dp)
				.padding(horizontal = 4.dp),
			horizontalArrangement = Arrangement.spacedBy(4.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			HeaderButton(R.drawable.ic_close, stringResource(R.string.close), onClick = onClose)
			Column(
				Modifier
					.weight(1f)
					.padding(vertical = 6.dp),
			) {
				Text(
					text = state.title,
					modifier = Modifier.semantics { heading() },
					style = MaterialTheme.typography.labelLarge,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
				)
				AddressLine(state.address)
				state.hint?.let {
					Text(
						text = it,
						style = MaterialTheme.typography.bodySmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant,
					)
				}
			}
			HeaderButton(R.drawable.ic_refresh, stringResource(R.string.browser_reload), onClick = onReload)
		}
	}
}

@Composable
private fun AddressLine(address: PageAddress?) {
	val colors = MaterialTheme.colorScheme
	if (address == null) {
		Text(
			text = stringResource(R.string.loading_),
			style = MaterialTheme.typography.bodySmall,
			color = colors.onSurfaceVariant,
		)
		return
	}
	Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
		Icon(
			painter = painterResource(if (address.isSecure) R.drawable.ic_lock else R.drawable.ic_alert_outline),
			contentDescription = if (address.isSecure) stringResource(R.string.browser_secure) else null,
			modifier = Modifier.size(16.dp),
			tint = if (address.isSecure) colors.onSurfaceVariant else colors.error,
		)
		if (!address.isSecure) {
			Text(
				text = stringResource(R.string.browser_not_secure),
				style = MaterialTheme.typography.labelMedium,
				color = colors.error,
				maxLines = 1,
			)
		}
		Text(
			text = address.host,
			modifier = Modifier.weight(1f, fill = false),
			style = MaterialTheme.typography.labelMedium,
			color = colors.onSurface,
			maxLines = 1,
			// The end of a host says whose site it is, so a long one loses its start
			overflow = TextOverflow.StartEllipsis,
		)
	}
}

/** @param onOpenExternal null where another browser would be of no use */
@Composable
fun BrowserNavigation(
	state: BrowserBarState,
	onBack: () -> Unit,
	onForward: () -> Unit,
	onOpenExternal: (() -> Unit)?,
) {
	Box(
		modifier = Modifier
			.fillMaxWidth()
			.padding(vertical = 8.dp),
		contentAlignment = Alignment.Center,
	) {
		Surface(
			shape = RoundedCornerShape(32.dp),
			color = MaterialTheme.colorScheme.surfaceContainerHigh,
			contentColor = MaterialTheme.colorScheme.onSurface,
		) {
			Row(Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
				PageButton(R.drawable.ic_arrow_back, stringResource(R.string.browser_previous), state.canGoBack, onBack)
				PageButton(
					icon = R.drawable.ic_arrow_forward,
					label = stringResource(R.string.browser_next),
					isEnabled = state.canGoForward,
					onClick = onForward,
				)
				if (onOpenExternal != null) {
					PageButton(
						icon = R.drawable.ic_open_external,
						label = stringResource(R.string.open_in_browser),
						isEnabled = state.address != null,
						onClick = onOpenExternal,
					)
				}
			}
		}
	}
}

@Composable
private fun PageButton(@DrawableRes icon: Int, label: String, isEnabled: Boolean, onClick: () -> Unit) {
	IconButton(onClick = onClick, modifier = Modifier.size(48.dp), enabled = isEnabled) {
		Icon(painterResource(icon), contentDescription = label)
	}
}
