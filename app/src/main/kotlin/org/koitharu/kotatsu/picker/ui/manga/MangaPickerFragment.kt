package org.koitharu.kotatsu.picker.ui.manga

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.ui.compose.EngawaTheme
import org.koitharu.kotatsu.core.ui.compose.FastScroller
import org.koitharu.kotatsu.library.ui.CoverGrid
import org.koitharu.kotatsu.library.ui.EmptyDeck
import org.koitharu.kotatsu.library.ui.LibraryContent
import org.koitharu.kotatsu.library.ui.LoadingMark
import org.koitharu.kotatsu.library.ui.toLibraryState
import org.koitharu.kotatsu.list.ui.model.EmptyState
import org.koitharu.kotatsu.picker.ui.PageImagePickActivity
import javax.inject.Inject

private val NothingToPick = EmptyState(
	icon = R.drawable.ic_history,
	textPrimary = R.string.nothing_found,
	textSecondary = R.string.text_history_holder_secondary,
	actionStringRes = 0,
)

/** The whole library, to choose the manga that a page is picked from. */
@AndroidEntryPoint
class MangaPickerFragment : Fragment() {

	@Inject
	lateinit var imageLoader: ImageLoader

	private val viewModel by viewModels<MangaPickerViewModel>()

	override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
		ComposeView(inflater.context).apply {
			setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
			setContent {
				EngawaTheme(imageLoader) { LibraryCovers() }
			}
		}

	override fun onResume() {
		super.onResume()
		activity?.setTitle(R.string.pick_manga_page)
	}

	@Composable
	private fun LibraryCovers() {
		val content by viewModel.content.collectAsStateWithLifecycle()
		val gridScale by viewModel.gridScale.collectAsStateWithLifecycle()
		val covers = remember(content) { content.toLibraryState().content as? LibraryContent.Covers }
		Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
			if (content.isEmpty()) {
				EmptyDeck(NothingToPick, firstCoverAction = null, onAction = {})
				return@Surface
			}
			if (covers == null) {
				LoadingMark(Modifier.fillMaxSize())
				return@Surface
			}
			val gridState = rememberLazyGridState()
			val bottomInset = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()
			val padding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomInset + 16.dp)
			Box {
				CoverGrid(
					rows = covers.rows,
					gridState = gridState,
					gridScale = gridScale,
					selectedIds = emptySet(),
					contentPadding = padding,
					onClick = { (activity as PageImagePickActivity).onMangaPicked(it.manga) },
					onLongClick = {},
					header = {},
				)
				FastScroller(gridState, padding)
			}
		}
	}
}
