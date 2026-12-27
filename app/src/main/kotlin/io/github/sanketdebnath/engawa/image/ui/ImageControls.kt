package io.github.sanketdebnath.engawa.image.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.GlassSurface
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import io.github.sanketdebnath.engawa.library.ui.hasRoomForPane

@Immutable
sealed interface ImageLoadState {

	data object Loading : ImageLoadState

	data object Ready : ImageLoadState

	data class Failed(val message: String) : ImageLoadState
}

/** @param onOpenBrowser null for an image that is not on a website */
@Composable
fun ImageControls(
	state: ImageLoadState,
	isSaving: Boolean,
	onBack: () -> Unit,
	onRetry: () -> Unit,
	onSave: () -> Unit,
	onShare: () -> Unit,
	onOpenBrowser: (() -> Unit)?,
) {
	Box(
		Modifier
			.fillMaxSize()
			.windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
			.padding(12.dp),
	) {
		when (state) {
			ImageLoadState.Loading -> LoadingMark(Modifier.align(Alignment.Center))
			ImageLoadState.Ready -> Unit
			is ImageLoadState.Failed -> LoadFailed(state.message, onRetry, Modifier.align(Alignment.Center))
		}
		GlassSurface(CircleShape, Modifier.align(Alignment.TopStart)) {
			HeaderButton(R.drawable.ic_arrow_back, stringResource(R.string.back), onClick = onBack)
		}
		// Beside the image of a tablet there is room, so the buttons do not have to cover it
		val isAtSide = LocalConfiguration.current.let { hasRoomForPane(it.screenWidthDp, it.screenHeightDp) }
		GlassSurface(CircleShape, Modifier.align(if (isAtSide) Alignment.CenterEnd else Alignment.BottomCenter)) {
			if (isAtSide) {
				Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
					ImageButtons(isSaving, onSave, onShare, onOpenBrowser)
				}
			} else {
				Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
					ImageButtons(isSaving, onSave, onShare, onOpenBrowser)
				}
			}
		}
	}
}

@Composable
private fun ImageButtons(isSaving: Boolean, onSave: () -> Unit, onShare: () -> Unit, onOpenBrowser: (() -> Unit)?) {
	if (isSaving) {
		LoadingMark(Modifier.size(48.dp))
	} else {
		HeaderButton(R.drawable.ic_save, stringResource(R.string.sheet_image_save), onClick = onSave)
	}
	HeaderButton(R.drawable.ic_share, stringResource(R.string.share), onClick = onShare)
	if (onOpenBrowser != null) {
		HeaderButton(
			icon = R.drawable.ic_open_external,
			label = stringResource(R.string.open_in_browser),
			onClick = onOpenBrowser,
		)
	}
}

@Composable
private fun LoadFailed(message: String, onRetry: () -> Unit, modifier: Modifier) {
	Column(
		modifier = modifier.padding(24.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		Text(
			text = message,
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurface,
			textAlign = TextAlign.Center,
		)
		TonalButton(stringResource(R.string.try_again), onRetry)
	}
}
