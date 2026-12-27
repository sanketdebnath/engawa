package io.github.sanketdebnath.engawa.core.ui.compose

import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.sanketdebnath.engawa.core.parser.external.ExternalMangaSource
import io.github.sanketdebnath.engawa.core.parser.external.resolveName
import java.time.LocalDate
import java.time.ZoneId

@Composable
actual fun dateText(date: LocalDate): String = DateUtils.formatDateTime(
	LocalContext.current,
	date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
	DateUtils.FORMAT_SHOW_DATE,
)

@Composable
actual fun relativeDateText(time: Long): String = remember(time) {
	DateUtils.getRelativeTimeSpanString(time, System.currentTimeMillis(), DateUtils.DAY_IN_MILLIS).toString()
}

@Composable
actual fun selectAllText(): String = stringResource(android.R.string.selectAll)

@Composable
actual fun pluginName(source: ExternalMangaSource): String = source.resolveName(LocalContext.current)
