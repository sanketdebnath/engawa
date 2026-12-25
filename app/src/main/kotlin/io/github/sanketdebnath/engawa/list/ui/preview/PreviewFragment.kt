package io.github.sanketdebnath.engawa.list.ui.preview

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.exceptions.resolve.SnackbarErrorObserver
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.ui.BaseFragment
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeBinding
import io.github.sanketdebnath.engawa.core.ui.compose.EngawaTheme
import io.github.sanketdebnath.engawa.core.ui.widgets.ChipsView
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.filter.ui.FilterCoordinator
import org.koitharu.kotatsu.parsers.model.MangaTag
import org.koitharu.kotatsu.parsers.util.ifNullOrEmpty
import io.github.sanketdebnath.engawa.search.ui.MangaListActivity
import javax.inject.Inject

@AndroidEntryPoint
class PreviewFragment : BaseFragment<ComposeBinding>(), PreviewListener {

	@Inject
	lateinit var imageLoader: ImageLoader

	private val viewModel: PreviewViewModel by viewModels()

	override fun onCreateViewBinding(inflater: LayoutInflater, container: ViewGroup?) =
		ComposeBinding(ComposeView(inflater.context))

	override fun onViewBindingCreated(binding: ComposeBinding, savedInstanceState: Bundle?) {
		super.onViewBindingCreated(binding, savedInstanceState)
		binding.composeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
		binding.composeView.setContent {
			EngawaTheme(imageLoader) {
				val manga by viewModel.manga.collectAsStateWithLifecycle()
				val footer by viewModel.footer.collectAsStateWithLifecycle()
				val isLoadEnded by viewModel.isLoadEnded.collectAsStateWithLifecycle()
				val tags by viewModel.tagsChips.collectAsStateWithLifecycle()
				val description by viewModel.description.collectAsStateWithLifecycle()
				PreviewScreen(manga, footer, isLoadEnded, tags, description, this)
			}
		}
		viewModel.onError.observeEvent(viewLifecycleOwner, SnackbarErrorObserver(binding.composeView, this))
	}

	override fun onApplyWindowInsets(v: View, insets: WindowInsetsCompat): WindowInsetsCompat = insets

	override fun onClose() = closeSelf()

	override fun onCoverClick() {
		val manga = viewModel.manga.value
		router.openImage(
			url = manga.largeCoverUrl.ifNullOrEmpty { manga.coverUrl } ?: return,
			source = manga.source,
			anchor = viewBinding?.composeView,
		)
	}

	override fun onAuthorClick() {
		val manga = viewModel.manga.value
		router.showAuthorDialog(
			author = manga.authors.firstOrNull() ?: return,
			source = manga.source,
		)
	}

	override fun onReadClick() = router.openReader(viewModel.manga.value)

	override fun onOpenClick() = router.openDetails(viewModel.manga.value)

	override fun onTagClick(tag: ChipsView.ChipModel) {
		val mangaTag = tag.data as? MangaTag ?: return
		val filter = FilterCoordinator.find(this)
		if (filter == null) {
			router.openList(mangaTag)
		} else {
			filter.toggleTag(mangaTag, true)
			closeSelf()
		}
	}

	override fun onLinkClick(url: String) {
		if (!router.openExternalBrowser(url)) {
			val host = viewBinding?.composeView ?: return
			Snackbar.make(host, R.string.operation_not_supported, Snackbar.LENGTH_SHORT).show()
		}
	}

	private fun closeSelf() {
		(activity as? MangaListActivity)?.hidePreview()
	}
}
