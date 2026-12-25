package io.github.sanketdebnath.engawa.settings.about

import android.Manifest
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.github.AppVersion
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.ui.compose.BottomActions
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeActivity
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.util.FileSize
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayMessage
import io.github.sanketdebnath.engawa.core.util.ext.observe
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.core.util.ext.printStackTraceDebug
import io.github.sanketdebnath.engawa.library.ui.HeaderButton

@AndroidEntryPoint
class AppUpdateActivity : ComposeActivity() {

	private val viewModel: AppUpdateViewModel by viewModels()
	private val coversViewModel: ReleaseCoversViewModel by viewModels()
	private lateinit var downloadReceiver: UpdateDownloadReceiver
	private var errorText by mutableStateOf<String?>(null)

	private val permissionRequest = registerForActivityResult(
		ActivityResultContracts.RequestPermission(),
	) {
		if (it) {
			viewModel.startDownload()
		} else {
			openInBrowser()
		}
	}

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setScreen { Screen() }
		downloadReceiver = UpdateDownloadReceiver(viewModel)
		ContextCompat.registerReceiver(
			this,
			downloadReceiver,
			IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
			ContextCompat.RECEIVER_EXPORTED,
		)
		viewModel.downloadState.observe(this, ::onDownloadStateChanged)
		viewModel.onError.observeEvent(this, ::onError)
		viewModel.onDownloadDone.observeEvent(this) { intent ->
			try {
				startActivity(intent)
			} catch (e: ActivityNotFoundException) {
				e.printStackTraceDebug()
			}
		}
	}

	override fun onDestroy() {
		unregisterReceiver(downloadReceiver)
		super.onDestroy()
	}

	@Composable
	private fun Screen() {
		val version by viewModel.nextVersion.collectAsStateWithLifecycle()
		val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
		val progress by viewModel.downloadProgress.collectAsStateWithLifecycle()
		Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
			Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
				Row(
					modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
					horizontalArrangement = Arrangement.spacedBy(4.dp),
					verticalAlignment = Alignment.CenterVertically,
				) {
					HeaderButton(R.drawable.ic_arrow_back, stringResource(R.string.back)) {
						finishAfterTransition()
					}
					Text(
						text = stringResource(R.string.update),
						modifier = Modifier.semantics { heading() },
						style = MaterialTheme.typography.titleLarge,
					)
				}
				Column(
					modifier = Modifier
						.weight(1f)
						.verticalScroll(rememberScrollState())
						.padding(horizontal = 16.dp),
					verticalArrangement = Arrangement.spacedBy(16.dp),
				) {
					Hero(version)
					if (isLoading) {
						DownloadProgress(progress)
					}
					errorText?.let {
						Text(
							text = it,
							modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
							style = MaterialTheme.typography.bodyMedium,
							color = MaterialTheme.colorScheme.error,
						)
					}
					Details(version)
				}
				BottomActions(Modifier.align(Alignment.CenterHorizontally)) {
					TonalButton(
						title = stringResource(R.string.update_later),
						onClick = ::finishAfterTransition,
					)
					PrimaryButton(
						title = stringResource(R.string.update),
						onClick = ::doUpdate,
						modifier = Modifier.weight(1f),
						icon = R.drawable.ic_download,
						isEnabled = version != null && !isLoading,
					)
				}
			}
		}
	}

	@Composable
	private fun Hero(version: AppVersion?) {
		val covers by coversViewModel.covers.collectAsStateWithLifecycle()
		val headline = version?.let { releaseHeadline(it.description) }
		val name = version?.let { stringResource(R.string.app_version, it.name) }
		ReleaseHero(
			title = headline ?: name ?: stringResource(R.string.app_update_available),
			// Says what the title does not
			text = when {
				headline != null -> name
				version != null -> stringResource(R.string.app_update_available)
				else -> null
			},
			covers = covers,
		)
	}

	@Composable
	private fun DownloadProgress(progress: Float) {
		if (progress > 0f) {
			LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
		} else {
			LinearProgressIndicator(Modifier.fillMaxWidth())
		}
	}

	@Composable
	private fun Details(version: AppVersion?) {
		if (version == null) {
			Text(stringResource(R.string.loading_), style = MaterialTheme.typography.bodyMedium)
			return
		}
		val context = LocalContext.current
		Text(
			text = stringResource(R.string.about_update_size, FileSize.BYTES.format(context, version.apkSize)),
			modifier = Modifier.padding(horizontal = 2.dp),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		MarkdownText(releaseBody(version.description),onOpenLink = ::openLink)
	}

	private fun doUpdate() {
		viewModel.installIntent.value?.let { intent ->
			try {
				startActivity(intent)
			} catch (e: Exception) {
				onError(e)
			}
			return
		}
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
			permissionRequest.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
		} else {
			viewModel.startDownload()
		}
	}

	private fun openInBrowser() {
		val latestVersion = viewModel.nextVersion.value ?: return
		openLink(latestVersion.url)
	}

	private fun openLink(url: String) {
		if (!router.openExternalBrowser(url, getString(R.string.open_in_browser))) {
			Snackbar.make(snackbarHost, R.string.operation_not_supported, Snackbar.LENGTH_SHORT).show()
		}
	}

	private fun onDownloadStateChanged(state: Int) {
		errorText = when (state) {
			DownloadManager.STATUS_FAILED -> getString(R.string.error_occurred)
			DownloadManager.STATUS_PAUSED -> getString(R.string.downloads_paused)
			else -> null
		}
	}

	private fun onError(e: Throwable) {
		errorText = e.getDisplayMessage(resources)
	}

	private class UpdateDownloadReceiver(
		private val viewModel: AppUpdateViewModel,
	) : BroadcastReceiver() {

		override fun onReceive(context: Context, intent: Intent) {
			when (intent.action) {
				DownloadManager.ACTION_DOWNLOAD_COMPLETE -> {
					viewModel.onDownloadComplete(intent)
				}
			}
		}
	}
}
