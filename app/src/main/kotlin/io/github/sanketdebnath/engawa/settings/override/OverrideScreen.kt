package io.github.sanketdebnath.engawa.settings.override

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.GlassSurface
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.glassSource
import io.github.sanketdebnath.engawa.core.ui.model.MangaOverride
import io.github.sanketdebnath.engawa.library.ui.Cover
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import io.github.sanketdebnath.engawa.library.ui.hasRoomForPane
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.util.ifNullOrEmpty

/** @param data null until the changes made before are loaded */
@Composable
fun OverrideScreen(
	data: Pair<Manga, MangaOverride>?,
	name: String,
	isLoading: Boolean,
	errorMessage: String?,
	onNameChange: (String) -> Unit,
	listener: OverrideListener,
) {
	val insets = WindowInsets.systemBars.union(WindowInsets.displayCutout).union(WindowInsets.ime)
	val isWide = LocalConfiguration.current.let { hasRoomForPane(it.screenWidthDp, it.screenHeightDp) }
	val saveButton: @Composable (Modifier) -> Unit = { modifier ->
		PrimaryButton(
			title = stringResource(R.string.save),
			onClick = { listener.onSave(name) },
			modifier = modifier,
			isEnabled = data != null && !isLoading,
		)
	}
	Box(Modifier.fillMaxSize()) {
		Surface(
			modifier = Modifier
				.fillMaxSize()
				.glassSource(),
			color = MaterialTheme.colorScheme.surface,
		) {
			Column(
				modifier = Modifier
					.verticalScroll(rememberScrollState())
					.windowInsetsPadding(insets)
					// Room for the floating button
					.padding(bottom = if (isWide) 16.dp else 104.dp),
				horizontalAlignment = if (isWide) Alignment.Start else Alignment.CenterHorizontally,
			) {
				Row(
					modifier = Modifier
						.fillMaxWidth()
						.padding(8.dp),
					horizontalArrangement = Arrangement.spacedBy(4.dp),
					verticalAlignment = Alignment.CenterVertically,
				) {
					HeaderButton(R.drawable.ic_arrow_back, stringResource(R.string.back), onClick = listener::onBack)
					Text(
						text = stringResource(R.string.sheet_edit_title),
						modifier = Modifier.semantics { heading() },
						style = MaterialTheme.typography.titleLarge,
					)
				}
				if (data == null) {
					LoadingMark(
						Modifier
							.fillMaxWidth()
							.height(295.dp),
					)
				} else {
					// The cover stands beside the fields instead of above them
					EditFrame(isWide, cover = { CoverPicture(data.first, data.second, name) }) {
						OverrideFields(data.first, data.second, name, isLoading, errorMessage, onNameChange, listener)
						if (isWide) {
							saveButton(Modifier.fillMaxWidth())
						}
					}
				}
			}
		}
		if (!isWide) {
			GlassSurface(
				shape = RoundedCornerShape(40.dp),
				modifier = Modifier
					.align(Alignment.BottomCenter)
					.windowInsetsPadding(insets)
					.padding(12.dp)
					.widthIn(max = 480.dp),
			) {
				saveButton(
					Modifier
						.padding(8.dp)
						.fillMaxWidth(),
				)
			}
		}
	}
}

@Composable
private fun EditFrame(isWide: Boolean, cover: @Composable () -> Unit, fields: @Composable ColumnScope.() -> Unit) {
	if (isWide) {
		Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(48.dp)) {
			Box(Modifier.width(300.dp)) { cover() }
			Column(
				modifier = Modifier
					.weight(1f, fill = false)
					.widthIn(max = 480.dp),
				verticalArrangement = Arrangement.spacedBy(22.dp),
				content = fields,
			)
		}
	} else {
		Column(
			modifier = Modifier
				.widthIn(max = 560.dp)
				.padding(horizontal = 16.dp),
			verticalArrangement = Arrangement.spacedBy(22.dp),
		) {
			Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { cover() }
			fields()
		}
	}
}

@Composable
private fun CoverPicture(manga: Manga, override: MangaOverride, name: String) {
	Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
		Cover(
			manga = manga,
			coverUrl = override.coverUrl.ifNullOrEmpty { manga.coverUrl },
			modifier = Modifier
				.size(206.dp, 295.dp)
				.clip(RoundedCornerShape(38.dp)),
		)
		Text(
			text = name.ifBlank { manga.title },
			style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp, lineHeight = 28.sp),
			textAlign = TextAlign.Center,
		)
	}
}
