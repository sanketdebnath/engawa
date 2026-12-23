package org.koitharu.kotatsu.settings.appearance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.ui.compose.ChoiceChip
import org.koitharu.kotatsu.core.util.LocaleComparator
import org.koitharu.kotatsu.core.util.ext.getLocalesConfig
import org.koitharu.kotatsu.core.util.ext.sortedWithSafe
import org.koitharu.kotatsu.core.util.ext.toList
import org.koitharu.kotatsu.parsers.util.toTitleCase
import java.util.Locale

/** All languages of the app, with "" for the one of the phone. */
@Composable
fun LanguageDialog(selected: String, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
	val context = LocalContext.current
	val followSystem = stringResource(R.string.follow_system)
	val languages = remember(context, followSystem) {
		val locales = context.getLocalesConfig().toList().sortedWithSafe(LocaleComparator())
		listOf("" to followSystem) + locales.map { it.toLanguageTag() to it.ownName() }
	}
	AlertDialog(
		onDismissRequest = onDismiss,
		title = { Text(stringResource(R.string.language)) },
		text = {
			Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(3.dp)) {
				languages.forEach { (tag, name) ->
					ChoiceChip(
						title = name,
						isSelected = tag == selected,
						onClick = { onSelect(tag) },
						modifier = Modifier.fillMaxWidth(),
					)
				}
			}
		},
		confirmButton = { TextButton(onDismiss) { Text(stringResource(R.string.close)) } },
	)
}

fun Locale.ownName(): String = getDisplayName(this).toTitleCase(this)
