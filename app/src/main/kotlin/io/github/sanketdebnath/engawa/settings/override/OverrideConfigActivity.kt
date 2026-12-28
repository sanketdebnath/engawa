package io.github.sanketdebnath.engawa.settings.override

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.result.ActivityResultCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeActivity
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayMessage
import io.github.sanketdebnath.engawa.core.util.ext.observe
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.core.util.ext.tryLaunch
import org.koitharu.kotatsu.parsers.model.ContentRating
import io.github.sanketdebnath.engawa.picker.ui.PageImagePickContract

/** Lets the reader give a manga a name, a cover and a rating of their own. */
@AndroidEntryPoint
class OverrideConfigActivity : ComposeActivity(), ActivityResultCallback<Uri?>, OverrideListener {

	private val viewModel: OverrideConfigViewModel by viewModels<OverrideConfigHiltViewModel>()

	private val pickCoverFileLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument(), this)
	private val pickPageLauncher = registerForActivityResult(PageImagePickContract(), this)

	private var errorMessage by mutableStateOf<String?>(null)

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setScreen {
			val data by viewModel.data.collectAsStateWithLifecycle()
			val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
			var name by rememberSaveable { mutableStateOf<String?>(null) }
			LaunchedEffect(data == null) {
				if (name == null) {
					name = data?.second?.run { title.orEmpty() }
				}
			}
			OverrideScreen(
				data = data,
				name = name.orEmpty(),
				isLoading = isLoading,
				errorMessage = errorMessage,
				onNameChange = { name = it },
				listener = this,
			)
		}
		viewModel.onSaved.observeEvent(this) { onDataSaved() }
		viewModel.onError.observeEvent(this) { errorMessage = it.getDisplayMessage(resources) }
		viewModel.isLoading.observe(this) { isLoading ->
			if (isLoading) {
				errorMessage = null
			}
		}
	}

	override fun onActivityResult(result: Uri?) {
		if (result != null) {
			if (result.host?.startsWith(packageName) != true) {
				contentResolver.takePersistableUriPermission(result, Intent.FLAG_GRANT_READ_URI_PERMISSION)
			}
			viewModel.updateCover(result.toString())
		}
	}

	override fun onBack() = dispatchNavigateUp()

	override fun onPickFile() {
		if (!pickCoverFileLauncher.tryLaunch(arrayOf("image/*"))) {
			Snackbar.make(snackbarHost, R.string.operation_not_supported, Snackbar.LENGTH_SHORT).show()
		}
	}

	override fun onPickPage() = pickPageLauncher.launch(viewModel.data.value?.first)

	override fun onResetCover() = viewModel.updateCover(null)

	override fun onRatingChange(rating: ContentRating?) = viewModel.updateContentRating(rating)

	override fun onSave(name: String) = viewModel.save(title = name.trim())

	private fun onDataSaved() {
		setResult(RESULT_OK)
		finish()
	}
}
