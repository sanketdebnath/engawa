package io.github.sanketdebnath.engawa.picker.ui.page

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.SnackbarErrorObserver
import io.github.sanketdebnath.engawa.core.ui.BaseFragment
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeBinding
import io.github.sanketdebnath.engawa.core.ui.compose.EngawaTheme
import io.github.sanketdebnath.engawa.core.util.ext.consumeAll
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.details.ui.pager.pages.ThumbGrid
import io.github.sanketdebnath.engawa.details.ui.pager.pages.ThumbRow
import io.github.sanketdebnath.engawa.details.ui.pager.pages.toThumbRows
import io.github.sanketdebnath.engawa.picker.ui.PageImagePickActivity
import javax.inject.Inject

private const val COVER_CHOICE_SCALE = 1.5f

@AndroidEntryPoint
class PagePickerFragment : BaseFragment<ComposeBinding>() {

	@Inject
	lateinit var imageLoader: ImageLoader

	private val viewModel by viewModels<PagePickerViewModel>()

	override fun onCreateViewBinding(inflater: LayoutInflater, container: ViewGroup?) =
		ComposeBinding(ComposeView(inflater.context))

	override fun onViewBindingCreated(binding: ComposeBinding, savedInstanceState: Bundle?) {
		super.onViewBindingCreated(binding, savedInstanceState)
		binding.composeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
		binding.composeView.setContent {
			EngawaTheme(imageLoader) { Content() }
		}
		viewModel.onError.observeEvent(viewLifecycleOwner, SnackbarErrorObserver(binding.composeView, this))
	}

	// The manga list before this step may set a title of its own when it comes back
	override fun onResume() {
		super.onResume()
		activity?.setTitle(R.string.pick_manga_page)
	}

	override fun onApplyWindowInsets(v: View, insets: WindowInsetsCompat): WindowInsetsCompat {
		val typeMask = WindowInsetsCompat.Type.systemBars()
		val bars = insets.getInsets(typeMask)
		viewBinding?.composeView?.setPadding(bars.left, bars.top, bars.right, bars.bottom)
		return insets.consumeAll(typeMask)
	}

	@Composable
	private fun Content() {
		val thumbnails by viewModel.thumbnails.collectAsStateWithLifecycle()
		val rows = remember(thumbnails) { thumbnails.toThumbRows() }
		val scale by viewModel.gridScale.collectAsStateWithLifecycle()
		val isNoChapters by viewModel.isNoChapters.collectAsStateWithLifecycle(false)
		val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
		val isLoadingDown by viewModel.isLoadingDown.collectAsStateWithLifecycle()
		// Other apps ask for a picture too, and for them it is not a cover
		val isForCover = remember { activity?.intent?.action != Intent.ACTION_GET_CONTENT }
		Surface(color = MaterialTheme.colorScheme.surface) {
			Column(Modifier.padding(horizontal = 16.dp)) {
				if (isForCover && rows.isNotEmpty()) {
					Text(
						text = stringResource(R.string.pick_page_hint),
						modifier = Modifier.padding(vertical = 12.dp),
						style = MaterialTheme.typography.bodyLarge,
						color = MaterialTheme.colorScheme.onSurfaceVariant,
					)
				}
				ThumbGrid(
					rows = rows,
					// A cover is chosen by looking at it, so the pages are larger than in the pages tab
					scale = scale * COVER_CHOICE_SCALE,
					cornerRadius = 28.dp,
					gap = 12.dp,
					selectedIds = emptySet(),
					// A failed load leaves the grid empty, and the error is in a snackbar
					message = when {
						isNoChapters -> stringResource(R.string.chapters_empty)
						isLoading -> null
						else -> ""
					},
					onClick = ::onPageClick,
					onLongClick = {},
					isLoadingAfter = isLoadingDown,
					onReachEnd = viewModel::loadNextChapter,
				)
			}
		}
	}

	private fun onPageClick(row: ThumbRow) {
		val page = (row as? ThumbRow.Page)?.thumbnail?.page ?: return
		val manga = viewModel.manga.value?.toManga() ?: return
		(activity as PageImagePickActivity).onPagePicked(manga, page)
	}
}
