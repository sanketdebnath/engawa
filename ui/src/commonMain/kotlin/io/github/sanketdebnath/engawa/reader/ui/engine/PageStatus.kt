package io.github.sanketdebnath.engawa.reader.ui.engine

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sanketdebnath.engawa.core.ui.compose.PrimaryButton
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.details
import io.github.sanketdebnath.engawa.ui.resources.preparing_
import io.github.sanketdebnath.engawa.ui.resources.processing_
import io.github.sanketdebnath.engawa.ui.resources.reader_page_failed
import io.github.sanketdebnath.engawa.ui.resources.reader_page_loading
import org.jetbrains.compose.resources.stringResource

/** Progress or the reason why there is no page, in the place of the page. */
@Composable
internal fun PageStatus(handle: PageHandle, environment: PageEnvironment, modifier: Modifier = Modifier) {
	val progress by handle.progress()
	when (val current = progress) {
		is PageProgress.Shown -> Unit
		is PageProgress.Failed -> PageError(handle, environment, current.error, modifier)
		// The bar shows how far it is, so the text can say which page it is
		is PageProgress.Loading -> PageProgressPanel(
			percent = current.percent,
			text = stringResource(Res.string.reader_page_loading, handle.page.index + 1),
			modifier = modifier,
		)

		is PageProgress.Converting -> PageProgressPanel(-1, stringResource(Res.string.processing_), modifier)
		is PageProgress.Preparing -> PageProgressPanel(-1, stringResource(Res.string.preparing_), modifier)
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PageProgressPanel(percent: Int, text: String, modifier: Modifier) {
	StatusPanel(modifier) {
		Column(
			modifier = Modifier.padding(24.dp),
			verticalArrangement = Arrangement.spacedBy(18.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
		) {
			val color = MaterialTheme.colorScheme.onSurface
			val track = MaterialTheme.colorScheme.secondaryContainer
			if (percent in 0..100) {
				LinearWavyProgressIndicator(
					progress = { percent / 100f },
					modifier = Modifier.width(180.dp),
					color = color,
					trackColor = track,
				)
			} else {
				LinearWavyProgressIndicator(Modifier.width(180.dp), color = color, trackColor = track)
			}
			Text(text, style = MaterialTheme.typography.titleSmall)
		}
	}
}

@Composable
private fun PageError(handle: PageHandle, environment: PageEnvironment, error: Throwable, modifier: Modifier) {
	val problem = environment.problemOf(error)
	StatusPanel(
		modifier
			.padding(horizontal = 24.dp)
			.widthIn(max = 480.dp),
	) {
		Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
			Text(
				text = stringResource(Res.string.reader_page_failed, handle.page.index + 1),
				modifier = Modifier.semantics { heading() },
				style = MaterialTheme.typography.headlineSmall.copy(fontSize = 29.sp, lineHeight = 34.sp),
			)
			Text(
				text = problem.text,
				style = MaterialTheme.typography.bodyLarge,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
			Row(
				modifier = with(environment.controls) { Modifier.floatingBar() }.fillMaxWidth(),
				horizontalArrangement = Arrangement.spacedBy(8.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				PrimaryButton(
					title = problem.retryLabel,
					onClick = handle::retry,
					modifier = Modifier.weight(1f),
				)
				if (problem.hasDetails) {
					TonalButton(
						title = stringResource(Res.string.details),
						onClick = handle::showErrorDetails,
					)
				}
			}
		}
	}
}

@Composable
private fun StatusPanel(modifier: Modifier, content: @Composable () -> Unit) = Surface(
	modifier = modifier,
	shape = RoundedCornerShape(32.dp),
	// Only seen as a panel where the page background differs from the theme
	color = MaterialTheme.colorScheme.surface,
	contentColor = MaterialTheme.colorScheme.onSurface,
	content = content,
)
