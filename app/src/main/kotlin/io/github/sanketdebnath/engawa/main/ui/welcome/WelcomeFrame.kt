package io.github.sanketdebnath.engawa.main.ui.welcome

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.ui.compose.DeckCardShape
import io.github.sanketdebnath.engawa.core.ui.compose.SheetScaffold
import io.github.sanketdebnath.engawa.library.ui.JacketLetter

private const val CARD_TILT = 13f
private val FrontColor = Color(0xFF1B5163)
private val BackColor = Color(0xFF6E1D34)
private val Letter = Color(0xFFF3ECDD)

/** A sheet, or on a tablet the whole window with two cards of the Deck beside the choices. */
@Composable
internal fun WelcomeFrame(
	isFullWindow: Boolean,
	footer: @Composable () -> Unit,
	content: @Composable ColumnScope.() -> Unit,
) {
	if (!isFullWindow) {
		SheetScaffold(title = null, footer = footer, content = content)
		return
	}
	Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
		Row(
			modifier = Modifier
				.systemBarsPadding()
				.padding(horizontal = 40.dp),
			horizontalArrangement = Arrangement.spacedBy(40.dp),
		) {
			Box(
				modifier = Modifier
					.weight(1f)
					.fillMaxHeight(),
				contentAlignment = Alignment.Center,
			) {
				// The two signs of the word engawa
				Card("側", BackColor, Modifier.offset(x = 92.dp, y = 22.dp).rotate(CARD_TILT))
				Card("縁", FrontColor, Modifier.offset(x = (-44).dp).shadow(12.dp, DeckCardShape))
			}
			Box(
				modifier = Modifier
					.weight(1f)
					.fillMaxHeight(),
				contentAlignment = Alignment.CenterStart,
			) {
				Column(
					modifier = Modifier
						.widthIn(max = 560.dp)
						.verticalScroll(rememberScrollState())
						.padding(vertical = 24.dp),
					verticalArrangement = Arrangement.spacedBy(20.dp),
				) {
					content()
					footer()
				}
			}
		}
	}
}

@Composable
private fun Card(letter: String, color: Color, modifier: Modifier) {
	Box(
		modifier = modifier
			.size(224.dp, 320.dp)
			.background(color, DeckCardShape),
		contentAlignment = Alignment.Center,
	) {
		JacketLetter(letter, 128.dp, Letter, Modifier)
	}
}
