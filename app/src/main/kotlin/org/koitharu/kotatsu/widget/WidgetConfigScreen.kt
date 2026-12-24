package org.koitharu.kotatsu.widget

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.ui.compose.Corners
import org.koitharu.kotatsu.core.ui.compose.PrimaryButton
import org.koitharu.kotatsu.core.ui.compose.SwitchRow
import org.koitharu.kotatsu.settings.sources.catalog.SourceScreen

/** The setup of a home screen widget: what it shows, then its background and the button that places it. */
@Composable
fun WidgetConfigScreen(
	title: String,
	hasBackground: Boolean,
	onBackgroundChange: (Boolean) -> Unit,
	onBack: () -> Unit,
	onDone: () -> Unit,
	content: @Composable ColumnScope.() -> Unit = {},
) {
	SourceScreen(title = title, onBack = onBack) {
		Column(
			Modifier
				.align(Alignment.CenterHorizontally)
				.widthIn(max = 480.dp)
				.navigationBarsPadding(),
		) {
			Column(
				modifier = Modifier
					.weight(1f, fill = false)
					.verticalScroll(rememberScrollState())
					.padding(horizontal = 16.dp, vertical = 12.dp),
				verticalArrangement = Arrangement.spacedBy(22.dp),
			) {
				content()
				SwitchRow(
					title = stringResource(R.string.widget_dark_background),
					isChecked = hasBackground,
					corners = Corners(26.dp),
					onChange = onBackgroundChange,
					support = stringResource(R.string.widget_dark_background_summary),
				)
			}
			PrimaryButton(
				title = stringResource(R.string.done),
				onClick = onDone,
				modifier = Modifier
					.fillMaxWidth()
					.padding(horizontal = 16.dp, vertical = 12.dp),
			)
		}
	}
}
