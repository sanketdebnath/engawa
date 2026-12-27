package io.github.sanketdebnath.engawa.core.ui.compose

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight

actual val isGlassSupported: Boolean
	get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable
actual fun cancelText() = stringResource(android.R.string.cancel)

// Recent Android versions ship Roboto Flex. Where it is missing, Compose falls back to the system font.
actual fun robotoFlex(weight: Int, width: Float) = FontFamily(
	Font(
		familyName = DeviceFontFamilyName("roboto-flex"),
		weight = FontWeight(weight),
		variationSettings = FontVariation.Settings(FontVariation.weight(weight), FontVariation.width(width)),
	),
)
