package io.github.sanketdebnath.engawa.list.ui.preview

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.core.ui.widgets.ChipsView
import io.github.sanketdebnath.engawa.details.ui.TagChips
import io.github.sanketdebnath.engawa.details.ui.withSafeLinks
import io.github.sanketdebnath.engawa.library.ui.Cover
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.util.ifNullOrEmpty

private const val STARS = 5

interface PreviewListener {

	fun onClose()

	fun onCoverClick()

	fun onAuthorClick()

	fun onReadClick()

	fun onOpenClick()

	fun onTagClick(tag: ChipsView.ChipModel)

	fun onLinkClick(url: String)
}

/** The pane beside a list on wide screens. */
@Composable
fun PreviewScreen(
	manga: Manga,
	footer: PreviewViewModel.FooterInfo?,
	isLoadEnded: Boolean,
	tags: List<ChipsView.ChipModel>,
	description: CharSequence?,
	listener: PreviewListener,
) {
	Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
		Column(
			modifier = Modifier
				.verticalScroll(rememberScrollState())
				.padding(20.dp),
			verticalArrangement = Arrangement.spacedBy(18.dp),
		) {
			Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
				Text(
					text = manga.title,
					modifier = Modifier
						.weight(1f)
						.semantics { heading() },
					style = MaterialTheme.typography.headlineSmall,
					maxLines = 5,
					overflow = TextOverflow.Ellipsis,
				)
				HeaderButton(R.drawable.ic_close, stringResource(R.string.close), onClick = listener::onClose)
			}
			Summary(manga, listener)
			Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
				PrimaryButton(
					title = stringResource(previewReadLabel(footer, isLoadEnded)),
					onClick = listener::onReadClick,
					modifier = Modifier.fillMaxWidth(),
					icon = R.drawable.ic_read,
					// The reader loads the chapters itself, so a failed load here must not block it
					isEnabled = footer != null || isLoadEnded,
				)
				TonalButton(
					title = stringResource(R.string.details),
					onClick = listener::onOpenClick,
					modifier = Modifier.fillMaxWidth(),
					icon = R.drawable.ic_expand,
				)
			}
			if (tags.isNotEmpty()) {
				TagChips(tags, listener::onTagClick)
			}
			Description(description, listener)
		}
	}
}

@Composable
private fun Summary(manga: Manga, listener: PreviewListener) {
	val coverLabel = stringResource(R.string.details_cover_of, manga.title)
	Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
		Cover(
			manga = manga,
			coverUrl = manga.largeCoverUrl.ifNullOrEmpty { manga.coverUrl },
			modifier = Modifier
				.size(104.dp, 149.dp)
				.clip(RoundedCornerShape(22.dp))
				.clickable(role = Role.Button, onClick = listener::onCoverClick)
				.semantics { contentDescription = coverLabel },
		)
		Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
			manga.altTitles.firstOrNull()?.takeIf { it.isNotEmpty() }?.let {
				Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
			}
			manga.authors.firstOrNull()?.takeIf { it.isNotEmpty() }?.let {
				Text(
					text = it,
					modifier = Modifier
						.clickable(role = Role.Button, onClick = listener::onAuthorClick)
						.padding(vertical = 14.dp),
					style = MaterialTheme.typography.labelLarge,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
				)
			}
			if (manga.hasRating) {
				Text(
					text = stringResource(R.string.rating) + ": " +
						stringResource(R.string.details_rating_value, manga.rating * STARS),
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
		}
	}
}

/** @param description null while it is loading */
@Composable
private fun Description(description: CharSequence?, listener: PreviewListener) {
	val linked = remember(description, listener) { description?.withSafeLinks(listener::onLinkClick) }
	val shown = when {
		linked == null -> AnnotatedString(stringResource(R.string.loading_))
		linked.isBlank() -> AnnotatedString(stringResource(R.string.no_description))
		else -> linked
	}
	SelectionContainer {
		Text(shown, style = MaterialTheme.typography.bodyLarge)
	}
}

/** @param footer null until the chapters are known, and after they failed to load */
@StringRes
internal fun previewReadLabel(footer: PreviewViewModel.FooterInfo?, isLoadEnded: Boolean): Int = when {
	footer == null -> if (isLoadEnded) R.string.read else R.string.loading_
	footer.isIncognito -> R.string.incognito
	footer.isInProgress() -> R.string._continue
	else -> R.string.read
}
