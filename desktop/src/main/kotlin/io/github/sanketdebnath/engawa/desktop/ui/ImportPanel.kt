package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.desktop.FileImporter
import io.github.sanketdebnath.engawa.desktop.Panel
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import io.github.sanketdebnath.engawa.local.ui.ImportChoices
import io.github.sanketdebnath.engawa.ui.resources.comics_archive
import io.github.sanketdebnath.engawa.ui.resources.folder_with_images
import io.github.sanketdebnath.engawa.ui.resources.import_title
import io.github.sanketdebnath.engawa.ui.resources.importing_manga
import kotlinx.coroutines.Deferred
import org.jetbrains.compose.resources.stringResource
import java.io.File
import io.github.sanketdebnath.engawa.ui.resources.Res as SharedRes

/** Closing it while files are copied does not stop that. */
@Composable
fun BoxScope.ImportPanel(importer: FileImporter, state: WindowState) {
	var running by remember { mutableStateOf<Deferred<List<Throwable>>?>(null) }
	var failure by remember { mutableStateOf<Throwable?>(null) }
	LaunchedEffect(running) {
		val failures = running?.await() ?: return@LaunchedEffect
		running = null
		failure = failures.firstOrNull()
		if (failures.isEmpty() && state.panel == Panel.Import) state.panel = null
	}
	val start = { files: List<File> ->
		if (files.isNotEmpty()) {
			failure = null
			running = importer.start(files)
		}
	}
	SidePanel(stringResource(SharedRes.string.import_title), onClose = { state.panel = null }) {
		val inset = Modifier.padding(horizontal = PanelPadding)
		if (running != null) {
			Text(stringResource(SharedRes.string.importing_manga), inset, style = MaterialTheme.typography.bodyLarge)
			LoadingMark(inset.fillMaxWidth().height(160.dp))
			return@SidePanel
		}
		val filesTitle = stringResource(SharedRes.string.comics_archive)
		val folderTitle = stringResource(SharedRes.string.folder_with_images)
		ImportChoices(
			onFiles = { start(chooseComics(filesTitle)) },
			onFolder = { start(listOfNotNull(chooseFolder(folderTitle))) },
			modifier = inset,
		)
		failure?.let {
			Text(failureText(it), inset, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge)
		}
	}
}
