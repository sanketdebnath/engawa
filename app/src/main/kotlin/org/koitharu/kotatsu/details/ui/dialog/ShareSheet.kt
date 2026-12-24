package org.koitharu.kotatsu.details.ui.dialog

import android.os.Bundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ShareCompat
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.util.FileSize
import org.koitharu.kotatsu.core.util.ShareHelper
import org.koitharu.kotatsu.core.model.appUrl
import org.koitharu.kotatsu.core.model.parcelable.ParcelableManga
import org.koitharu.kotatsu.core.nav.AppRouter
import org.koitharu.kotatsu.core.ui.compose.ActionTile
import org.koitharu.kotatsu.core.ui.compose.ComposeSheet
import org.koitharu.kotatsu.core.ui.compose.SheetScaffold
import org.koitharu.kotatsu.core.util.ext.requireParcelable
import org.koitharu.kotatsu.core.util.ext.withArgs
import org.koitharu.kotatsu.explore.ui.cardColor
import org.koitharu.kotatsu.library.ui.Cover
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.util.ellipsize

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

	private val viewModel: ShareViewModel by viewModels()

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
					onClick = { shareLink(manga.appUrl.toString()) },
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

@Composable
private fun SharedManga(manga: Manga) {
	Surface(
		modifier = Modifier.fillMaxWidth(),
		shape = RoundedCornerShape(38.dp),
		color = manga.source.cardColor(),
		contentColor = Color.White,
	) {
		Row(
			modifier = Modifier.padding(18.dp),
			horizontalArrangement = Arrangement.spacedBy(18.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Cover(
				manga = manga,
				coverUrl = manga.coverUrl,
				modifier = Modifier
					.size(110.dp, 158.dp)
					.clip(RoundedCornerShape(26.dp)),
			)
			Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
				Text(
					text = manga.title,
					style = MaterialTheme.typography.headlineSmall.copy(fontSize = 23.sp, lineHeight = 27.sp),
					maxLines = 4,
					overflow = TextOverflow.Ellipsis,
				)
				if (manga.authors.isNotEmpty()) {
					Text(
						text = manga.authors.joinToString(),
						style = MaterialTheme.typography.bodyMedium,
						maxLines = 2,
						overflow = TextOverflow.Ellipsis,
					)
				}
			}
		}
	}
}
