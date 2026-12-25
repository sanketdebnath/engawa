package io.github.sanketdebnath.engawa.core.ui.compose

import android.content.Context
import android.view.ViewGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.sanketdebnath.engawa.core.util.ext.findActivity

/** A button of [showDialog]. It closes the dialog and then runs [onClick]. */
class DialogAction(
	val title: String,
	val isPrimary: Boolean = false,
	val onClick: () -> Unit = {},
)

/**
 * Shows an [EngawaDialog] over the screen, for code that has no composition of its own.
 *
 * @param onCancel runs for the back gesture and a tap outside, not for a button
 * @return closes the dialog without running any callback
 */
fun Context.showDialog(
	title: String?,
	message: String? = null,
	actions: List<DialogAction>,
	onCancel: () -> Unit = {},
	content: (@Composable () -> Unit)? = null,
): () -> Unit {
	// The dialog takes its window, and so the screenshot protection, from the activity it hangs on
	val host = checkNotNull(findActivity()).findViewById<ViewGroup>(android.R.id.content)
	val imageLoader = EntryPointAccessors
		.fromApplication<DialogEntryPoint>(applicationContext)
		.imageLoader
	val view = ComposeView(this)
	var isClosed = false
	// Posted, as this is also called from inside the composition that it removes
	val close: () -> Unit = {
		isClosed = true
		view.post { host.removeView(view) }
	}
	// A second tap can arrive before the view is gone
	fun finish(callback: () -> Unit) {
		if (!isClosed) {
			close()
			callback()
		}
	}
	view.setContent {
		EngawaTheme(imageLoader) {
			EngawaDialog(
				title = title,
				onDismiss = { finish(onCancel) },
				buttons = {
					actions.forEach { action ->
						DialogButton(action.title, onClick = { finish(action.onClick) }, isPrimary = action.isPrimary)
					}
				},
			) {
				Column(
					modifier = Modifier.verticalScroll(rememberScrollState()),
					verticalArrangement = Arrangement.spacedBy(16.dp),
				) {
					if (message != null) {
						Text(message, style = MaterialTheme.typography.bodyLarge)
					}
					content?.invoke()
				}
			}
		}
	}
	host.addView(view, ViewGroup.LayoutParams(0, 0))
	return close
}

/** A single choice among [options], for the content of a dialog. */
@Composable
fun DialogChoices(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
	Column(Modifier.selectableGroup()) {
		options.forEachIndexed { index, option ->
			Row(
				modifier = Modifier
					.fillMaxWidth()
					.selectable(selected = index == selected, role = Role.RadioButton) { onSelect(index) }
					.heightIn(min = 48.dp),
				horizontalArrangement = Arrangement.spacedBy(14.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				RadioButton(selected = index == selected, onClick = null)
				Text(option, style = MaterialTheme.typography.bodyLarge)
			}
		}
	}
}

/** A setting that goes with the question of a dialog. */
@Composable
fun DialogSwitch(title: String, isChecked: Boolean, onChange: (Boolean) -> Unit) {
	SwitchRow(
		title = title,
		isChecked = isChecked,
		corners = Corners(26.dp),
		onChange = onChange,
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	)
}

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface DialogEntryPoint {

	val imageLoader: ImageLoader
}
