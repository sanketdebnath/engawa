package io.github.sanketdebnath.engawa.picker.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.fragment.app.commit
import coil3.ImageLoader
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.BuildConfig
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.DialogErrorObserver
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.ui.BaseActivity
import io.github.sanketdebnath.engawa.core.ui.compose.EngawaTheme
import io.github.sanketdebnath.engawa.core.util.ext.consume
import io.github.sanketdebnath.engawa.core.util.ext.observe
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.databinding.ActivityPickerBinding
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import org.koitharu.kotatsu.parsers.model.Manga
import io.github.sanketdebnath.engawa.picker.ui.manga.MangaPickerFragment
import io.github.sanketdebnath.engawa.picker.ui.page.PagePickerFragment
import io.github.sanketdebnath.engawa.reader.ui.PageSaveHelper
import io.github.sanketdebnath.engawa.reader.ui.pager.ReaderPage
import java.io.File
import javax.inject.Inject

@AndroidEntryPoint
class PageImagePickActivity : BaseActivity<ActivityPickerBinding>() {

	@Inject
	lateinit var pageSaveHelperFactory: PageSaveHelper.Factory

	@Inject
	lateinit var imageLoader: ImageLoader

	private lateinit var pageSaveHelper: PageSaveHelper
	private val viewModel by viewModels<PageImagePickViewModel>()
	private var headerTitle by mutableStateOf("")

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setContentView(ActivityPickerBinding.inflate(layoutInflater))
		viewBinding.header.setContent {
			EngawaTheme(imageLoader) { Header() }
		}
		viewBinding.progress.setContent {
			EngawaTheme(imageLoader) { LoadingMark(Modifier.fillMaxSize()) }
		}
		pageSaveHelper = pageSaveHelperFactory.create(this)
		viewModel.onError.observeEvent(this, DialogErrorObserver(viewBinding.container, null))
		viewModel.onFileReady.observeEvent(this, ::finishWithResult)
		viewModel.isLoading.observe(this, ::onLoadingStateChanged)
		val fm = supportFragmentManager
		if (fm.findFragmentById(R.id.container) == null) {
			fm.commit {
				setReorderingAllowed(true)
				if (intent?.hasExtra(AppRouter.KEY_MANGA) == true) {
					replace(R.id.container, PagePickerFragment::class.java, intent.extras)
				} else {
					replace(R.id.container, MangaPickerFragment::class.java, null)
				}
			}
		}
	}

	override fun onApplyWindowInsets(v: View, insets: WindowInsetsCompat): WindowInsetsCompat {
		val typeMask = WindowInsetsCompat.Type.systemBars()
		val bars = insets.getInsets(typeMask)
		viewBinding.header.updatePadding(
			left = bars.left,
			right = bars.right,
			top = bars.top,
		)
		return insets.consume(v, typeMask, top = true)
	}

	/** Each step sets the title of the activity. */
	override fun onTitleChanged(title: CharSequence?, color: Int) {
		super.onTitleChanged(title, color)
		headerTitle = title?.toString().orEmpty()
	}

	@Composable
	private fun Header() {
		Row(
			modifier = Modifier
				.fillMaxWidth()
				.padding(start = 8.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
			horizontalArrangement = Arrangement.spacedBy(4.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			HeaderButton(R.drawable.ic_arrow_back, stringResource(R.string.back)) {
				onBackPressedDispatcher.onBackPressed()
			}
			Text(
				text = headerTitle,
				modifier = Modifier.semantics { heading() },
				color = MaterialTheme.colorScheme.onSurface,
				style = MaterialTheme.typography.titleLarge,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
			)
		}
	}

	fun onMangaPicked(manga: Manga) {
		val args = Bundle(1)
		args.putLong(AppRouter.KEY_ID, manga.id)
		supportFragmentManager.commit {
			setReorderingAllowed(true)
			replace(R.id.container, PagePickerFragment::class.java, args)
			addToBackStack(null)
		}
	}

	fun onPagePicked(manga: Manga, page: ReaderPage) {
		val task = PageSaveHelper.Task(
			manga = manga,
			chapterId = page.chapterId,
			pageNumber = page.index + 1,
			page = page.toMangaPage(),
		)
		viewModel.savePageToTempFile(pageSaveHelper, task)
	}

	private fun onLoadingStateChanged(isLoading: Boolean) {
		viewBinding.container.isGone = isLoading
		viewBinding.progress.isVisible = isLoading
	}

	private fun finishWithResult(file: File) {
		val uri = FileProvider.getUriForFile(applicationContext, "${BuildConfig.APPLICATION_ID}.files", file)
		val result = Intent()
		result.setData(uri)
		result.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
		setResult(RESULT_OK, result)
		finish()
	}
}
