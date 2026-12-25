package io.github.sanketdebnath.engawa.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.library.ui.Cover
import org.koitharu.kotatsu.parsers.model.Manga

internal val DiscordBrandColor = Color(0xFF4A55B8)

/** A tracker that is signed in, in its own colour, with the covers of what it tracks. */
@Composable
internal fun ConnectedTrackerCard(
	title: String,
	support: String,
	@DrawableRes icon: Int,
	color: Color,
	covers: List<Manga>,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
) {
	PressableSurface(
		onClick = onClick,
		corners = Corners(38.dp),
		color = color,
		contentColor = Color.White,
		modifier = modifier.fillMaxWidth(),
	) {
		Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
			Row(
				horizontalArrangement = Arrangement.spacedBy(14.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				ServiceMark(icon, background = Color.White, tint = color, size = 56)
				Column(Modifier.weight(1f)) {
					Text(title, style = MaterialTheme.typography.titleMedium)
					Text(support, style = MaterialTheme.typography.bodyMedium)
				}
				Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null)
			}
			if (covers.isNotEmpty()) {
				Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
					covers.forEach { manga ->
						Cover(
							manga = manga,
							coverUrl = manga.coverUrl,
							modifier = Modifier
								.size(54.dp, 86.dp)
								.clip(RoundedCornerShape(18.dp)),
						)
					}
				}
			}
		}
	}
}

/** A service that can be connected, with its mark in its own colour. */
@Composable
internal fun ServiceTile(
	title: String,
	support: String,
	@DrawableRes icon: Int,
	color: Color,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
) {
	PressableSurface(
		onClick = onClick,
		corners = Corners(30.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
		modifier = modifier,
	) {
		Column(
			modifier = Modifier
				.heightIn(min = 104.dp)
				.padding(16.dp),
			verticalArrangement = Arrangement.spacedBy(12.dp),
		) {
			ServiceMark(icon, background = color, tint = Color.White, size = 52)
			Column {
				Text(title, style = MaterialTheme.typography.titleSmall)
				Text(
					text = support,
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
		}
	}
}

@Composable
private fun ServiceMark(@DrawableRes icon: Int, background: Color, tint: Color, size: Int) {
	Box(
		modifier = Modifier
			.size(size.dp)
			.clip(RoundedCornerShape(20.dp))
			.background(background),
		contentAlignment = Alignment.Center,
	) {
		Icon(painterResource(icon), contentDescription = null, Modifier.size(28.dp), tint = tint)
	}
}
