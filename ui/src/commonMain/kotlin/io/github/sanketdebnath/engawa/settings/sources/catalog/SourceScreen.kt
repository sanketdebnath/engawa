package io.github.sanketdebnath.engawa.settings.sources.catalog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.ui.resources.back
import io.github.sanketdebnath.engawa.ui.resources.ic_arrow_back
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import io.github.sanketdebnath.engawa.ui.resources.Res as R

/** A screen about sources, with a way back. The content has to leave room for the bottom system bar itself. */
@Composable
fun SourceScreen(
	title: String,
	onBack: () -> Unit,
	actions: @Composable RowScope.() -> Unit = {},
	content: @Composable ColumnScope.() -> Unit,
) {
	Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
		Column(
			Modifier.windowInsetsPadding(
				WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
			),
		) {
			Row(
				modifier = Modifier
					.fillMaxWidth()
					.padding(horizontal = 8.dp, vertical = 4.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				HeaderButton(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.back), onClick = onBack)
				Text(
					text = title,
					modifier = Modifier
						.weight(1f)
						.padding(start = 4.dp)
						.semantics { heading() },
					style = MaterialTheme.typography.titleLarge,
					maxLines = 2,
					overflow = TextOverflow.Ellipsis,
				)
				actions()
			}
			content()
		}
	}
}
