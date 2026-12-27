package io.github.sanketdebnath.engawa.core.ui.compose

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import javax.swing.UIManager

actual val isGlassSupported = true

@Composable
actual fun cancelText(): String = UIManager.getString("OptionPane.cancelButtonText") ?: "Cancel"

actual fun robotoFlex(weight: Int, width: Float) = FontFamily(
	Font(
		resource = "font/RobotoFlex.ttf",
		weight = FontWeight(weight),
		variationSettings = FontVariation.Settings(FontVariation.weight(weight), FontVariation.width(width)),
	),
)
