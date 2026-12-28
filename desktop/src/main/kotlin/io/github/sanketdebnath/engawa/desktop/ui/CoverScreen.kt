package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.sanketdebnath.engawa.core.ui.compose.GlassSurface
import io.github.sanketdebnath.engawa.core.ui.compose.LocalCoverLoader
import io.github.sanketdebnath.engawa.core.util.ext.toFileNameSafe
import io.github.sanketdebnath.engawa.desktop.Page
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.network.imageRequest
import io.github.sanketdebnath.engawa.desktop.network.loadPng
import io.github.sanketdebnath.engawa.desktop.resources.back
import io.github.sanketdebnath.engawa.desktop.resources.copy_picture
import io.github.sanketdebnath.engawa.desktop.resources.picture_copied
import io.github.sanketdebnath.engawa.desktop.resources.picture_failed
import io.github.sanketdebnath.engawa.desktop.resources.picture_saved
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.deck_load_failed
import io.github.sanketdebnath.engawa.ui.resources.details_cover_of
import io.github.sanketdebnath.engawa.ui.resources.ic_download
import io.github.sanketdebnath.engawa.ui.resources.open_in_browser
import io.github.sanketdebnath.engawa.ui.resources.sheet_image_save
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import io.github.sanketdebnath.engawa.desktop.resources.Res as DesktopRes

/** A cover in the whole window, to look at it, save it or copy it. */
@Composable
fun CoverScreen(page: Page.Cover, state: WindowState) {
	val images = LocalCoverLoader.current
	val scope = rememberCoroutineScope()
	val messages = remember { SnackbarHostState() }
	var hasFailed by remember { mutableStateOf(false) }

	fun handle(done: StringResource, action: suspend (ByteArray) -> Unit) = scope.launch {
		val result = runCatchingCancellable { action(images.loadPng(page.url, page.manga.source)) }
		messages.currentSnackbarData?.dismiss()
		messages.showSnackbar(getString(if (result.isSuccess) done else DesktopRes.string.picture_failed))
	}

	Box(Modifier.fillMaxSize()) {
		if (hasFailed) {
			Notice(stringResource(Res.string.deck_load_failed), text = null)
		} else {
			AsyncImage(
				model = remember(page) { imageRequest(page.url, page.manga.source) },
				contentDescription = stringResource(Res.string.details_cover_of, page.manga.title),
				imageLoader = images,
				modifier = Modifier
					.align(Alignment.Center)
					.padding(start = 120.dp, top = TitleBarHeight + 16.dp, end = 120.dp, bottom = 24.dp)
					// The width follows from the picture, so that its own corners are the round ones
					.fillMaxHeight()
					.clip(RoundedCornerShape(32.dp)),
				onError = { hasFailed = true },
			)
		}
		RoundButton(
			Icons.ArrowBack,
			stringResource(DesktopRes.string.back),
			{ state.goBack() },
			Modifier.offset(x = 32.dp, y = TitleBarHeight + 16.dp),
		)
		GlassSurface(CircleShape, Modifier.align(Alignment.CenterEnd).padding(end = 40.dp)) {
			Column(Modifier.padding(8.dp), Arrangement.spacedBy(4.dp)) {
				val saveTitle = stringResource(Res.string.sheet_image_save)
				RoundButton(vectorResource(Res.drawable.ic_download), saveTitle, onClick = {
					choosePlace(saveTitle, "${page.manga.title.toFileNameSafe()}.png")?.let { file ->
						handle(DesktopRes.string.picture_saved) { png ->
							withContext(Dispatchers.IO) { file.writeBytes(png) }
						}
					}
				})
				RoundButton(Icons.Share, stringResource(DesktopRes.string.copy_picture), onClick = {
					handle(DesktopRes.string.picture_copied) { png -> withContext(Dispatchers.IO) { copyPicture(png) } }
				})
				webAddress(page.url)?.let {
					RoundButton(Icons.OpenExternal, stringResource(Res.string.open_in_browser), onClick = { openWebsite(it) })
				}
			}
		}
		SnackbarHost(messages, Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp).widthIn(max = 440.dp)) { data ->
			Snackbar(data, shape = CircleShape, actionColor = MaterialTheme.colorScheme.inverseOnSurface)
		}
	}
}
