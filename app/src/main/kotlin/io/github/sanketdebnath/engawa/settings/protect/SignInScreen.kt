package io.github.sanketdebnath.engawa.settings.protect

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.BottomActions
import io.github.sanketdebnath.engawa.library.ui.HeaderButton

private const val TINT_ALPHA = 0.55f
private const val TINT_END = 0.6f

/**
 * The frame of a sign in screen. The card names the service, so the header has no title, and the colour of the
 * service tints the ground. The [footer] stays above the keyboard and the navigation bar.
 */
@Composable
fun SignInScreen(
	@DrawableRes icon: Int,
	headline: String,
	intro: String,
	brand: Color,
	onBack: () -> Unit,
	footer: @Composable RowScope.() -> Unit,
	content: @Composable ColumnScope.() -> Unit,
) = Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
	Column(
		modifier = Modifier
			.background(Brush.verticalGradient(0f to brand.copy(alpha = TINT_ALPHA), TINT_END to Color.Transparent))
			.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
		horizontalAlignment = Alignment.CenterHorizontally,
	) {
		HeaderButton(
			icon = R.drawable.ic_arrow_back,
			label = stringResource(R.string.back),
			modifier = Modifier
				.align(Alignment.Start)
				.padding(horizontal = 8.dp, vertical = 4.dp),
			onClick = onBack,
		)
		Column(
			modifier = Modifier
				.weight(1f)
				.widthIn(max = 480.dp)
				.verticalScroll(rememberScrollState())
				.padding(horizontal = 16.dp, vertical = 12.dp),
			verticalArrangement = Arrangement.spacedBy(14.dp),
		) {
			ServiceCard(icon, headline, brand)
			Text(intro, style = MaterialTheme.typography.bodyLarge)
			content()
		}
		BottomActions(
			modifier = Modifier
				.imePadding()
				.navigationBarsPadding(),
			content = footer,
		)
	}
}

@Composable
private fun ServiceCard(@DrawableRes icon: Int, headline: String, brand: Color) = Surface(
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
			modifier = Modifier
				.padding(top = 12.dp)
				.semantics { heading() },
			style = MaterialTheme.typography.headlineSmall,
		)
	}
}
