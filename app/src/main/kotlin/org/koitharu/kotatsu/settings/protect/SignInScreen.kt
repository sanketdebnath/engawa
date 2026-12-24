package org.koitharu.kotatsu.settings.protect

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.graphics.Color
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
	brand: Color,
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
					shape = RoundedCornerShape(40.dp),
					color = brand,
					contentColor = Color.White,
				) {
					Column(
						modifier = Modifier
							.heightIn(min = 176.dp)
							.padding(22.dp),
						verticalArrangement = Arrangement.SpaceBetween,
					) {
						Box(
							modifier = Modifier
								.size(60.dp)
								.background(Color.White, RoundedCornerShape(22.dp)),
							contentAlignment = Alignment.Center,
						) {
							Icon(painterResource(icon), contentDescription = null, Modifier.size(32.dp), tint = brand)
						}
						Text(
							text = headline,
							modifier = Modifier.padding(top = 12.dp),
							style = MaterialTheme.typography.headlineSmall,
						)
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
