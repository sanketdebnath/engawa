package io.github.sanketdebnath.engawa.details.ui.dialog

import android.os.Bundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ShareCompat
import androidx.fragment.app.viewModels
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.appUrl
import io.github.sanketdebnath.engawa.core.model.parcelable.ParcelableManga
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.ui.compose.ActionTile
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet
import io.github.sanketdebnath.engawa.core.ui.compose.SheetScaffold
import io.github.sanketdebnath.engawa.core.util.FileSize
import io.github.sanketdebnath.engawa.core.util.ShareHelper
import io.github.sanketdebnath.engawa.core.util.ext.require
import io.github.sanketdebnath.engawa.core.util.ext.requireParcelable
import io.github.sanketdebnath.engawa.core.util.ext.withArgs
import io.github.sanketdebnath.engawa.local.data.LocalMangaRepository
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.util.ellipsize
import javax.inject.Inject

private const val TYPE_TEXT = "text/plain"
private const val CHOOSER_TITLE_LENGTH = 12

/** Shares a link to a manga: to its website, or one that opens in the app. */
@AndroidEntryPoint
class ShareSheet : ComposeSheet() {

	private lateinit var manga: Manga

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		manga = requireArguments().requireParcelable<ParcelableManga>(AppRouter.KEY_MANGA).manga
	}

	private val viewModel: ShareViewModel by viewModels<ShareHiltViewModel>()

	@Composable
	override fun Content() {
		val files by viewModel.files.collectAsStateWithLifecycle()
		val context = LocalContext.current
		SheetScaffold(title = stringResource(R.string.share)) {
			SharedManga(manga)
			Row(
				modifier = Modifier.height(IntrinsicSize.Max),
				horizontalArrangement = Arrangement.spacedBy(6.dp),
			) {
				val tile = Modifier
					.weight(1f)
					.fillMaxHeight()
				ActionTile(
					title = stringResource(R.string.sheet_share_website),
					icon = R.drawable.ic_web,
					onClick = { shareLink(manga.publicUrl) },
					modifier = tile,
				)
				ActionTile(
					title = stringResource(R.string.sheet_share_app),
					icon = R.drawable.ic_book_page,
					onClick = { shareLink(manga.appUrl) },
					modifier = tile,
				)
				files?.let { saved ->
					ActionTile(
						title = stringResource(R.string.sheet_share_files, FileSize.BYTES.format(context, saved.size)),
						icon = R.drawable.ic_file_zip,
						onClick = {
							ShareHelper(requireContext()).shareCbz(saved.files)
							dismiss()
						},
						modifier = tile,
					)
				}
			}
		}
	}

	private fun shareLink(link: String) {
		ShareCompat.IntentBuilder(requireContext())
			.setText(link)
			.setType(TYPE_TEXT)
			.setChooserTitle(getString(R.string.share_s, manga.title.ellipsize(CHOOSER_TITLE_LENGTH)))
			.startChooser()
		dismiss()
	}

	companion object {

		fun create(manga: Manga) = ShareSheet().withArgs(1) {
			putParcelable(AppRouter.KEY_MANGA, ParcelableManga(manga, withDescription = false))
		}
	}
}

@HiltViewModel
class ShareHiltViewModel @Inject constructor(
	savedStateHandle: SavedStateHandle,
	localMangaRepository: LocalMangaRepository,
) : ShareViewModel(savedStateHandle.require<ParcelableManga>(AppRouter.KEY_MANGA).manga, localMangaRepository)
