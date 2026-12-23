package org.koitharu.kotatsu.settings.protect

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import org.koitharu.kotatsu.settings.sources.catalog.SourceScreen

/** The frame of a sign in screen. The [footer] stays above the keyboard and the navigation bar. */
@Composable
fun SignInScreen(
	title: String,
	@DrawableRes icon: Int,
	headline: String,
	intro: String,
	onBack: () -> Unit,
	footer: @Composable RowScope.() -> Unit,
	content: @Composable ColumnScope.() -> Unit,
) {
	SourceScreen(title = title, onBack = onBack) {
		Column(
			Modifier
				.align(Alignment.CenterHorizontally)
				.widthIn(max = 480.dp)
				.navigationBarsPadding()
				.imePadding(),
		) {
			Column(
				modifier = Modifier
					.weight(1f, fill = false)
					.verticalScroll(rememberScrollState())
					.padding(horizontal = 16.dp, vertical = 12.dp),
				verticalArrangement = Arrangement.spacedBy(14.dp),
			) {
				Surface(
					modifier = Modifier.fillMaxWidth(),
					shape = RoundedCornerShape(38.dp),
					color = MaterialTheme.colorScheme.surfaceContainerHigh,
					contentColor = MaterialTheme.colorScheme.onSurface,
				) {
					Row(
						modifier = Modifier.padding(20.dp),
						horizontalArrangement = Arrangement.spacedBy(14.dp),
						verticalAlignment = Alignment.CenterVertically,
					) {
						Icon(painterResource(icon), contentDescription = null, Modifier.size(40.dp))
						Text(headline, style = MaterialTheme.typography.titleLarge)
					}
				}
				Text(intro, style = MaterialTheme.typography.bodyLarge)
				content()
			}
			Row(
				modifier = Modifier
					.fillMaxWidth()
					.padding(horizontal = 16.dp, vertical = 12.dp),
				horizontalArrangement = Arrangement.spacedBy(4.dp),
				verticalAlignment = Alignment.CenterVertically,
				content = footer,
			)
		}
	}
}
