package io.github.sanketdebnath.engawa.settings.about

import android.content.Context
import android.text.Spanned
import android.util.TypedValue
import android.widget.TextView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.Markwon
import io.noties.markwon.MarkwonConfiguration
import io.noties.markwon.core.MarkwonTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.sanketdebnath.engawa.core.ui.widgets.SelectableTextView

/**
 * Release notes come from the server, so they are untrusted: Markwon without its HTML plugin runs no markup,
 * and only web links open.
 */
@Composable
internal fun MarkdownText(
	markdown: String,
	onOpenLink: (String) -> Unit,
	modifier: Modifier = Modifier,
	isSelectable: Boolean = false,
) {
	val context = LocalContext.current
	val markwon = remember(context) { webLinkMarkwon(context, onOpenLink) }
	val parsed by produceState<Spanned?>(null, markwon, markdown) {
		value = withContext(Dispatchers.Default) { markwon.toMarkdown(markdown) }
	}
	val style = MaterialTheme.typography.bodyMedium
	val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
	val linkColor = MaterialTheme.colorScheme.primary.toArgb()
	AndroidView(
		factory = {
			val view: TextView = if (isSelectable) SelectableTextView(it) else TextView(it)
			view.apply { setTextIsSelectable(isSelectable) }
		},
		modifier = modifier.fillMaxWidth(),
		update = { view ->
			view.setTextSize(TypedValue.COMPLEX_UNIT_SP, style.fontSize.value)
			view.setTextColor(textColor)
			view.setLinkTextColor(linkColor)
			val text = parsed
			if (text != null && view.tag !== text) {
				view.tag = text
				markwon.setParsedMarkdown(view, text)
			}
		},
	)
}

internal fun isWebLink(link: String): Boolean =
	link.startsWith("https://", ignoreCase = true) || link.startsWith("http://", ignoreCase = true)

/** The page already has its large title, so headings in the notes stay close to the text. */
private val HeadingSizes = floatArrayOf(1.3f, 1.15f, 1f, 1f, 1f, 1f)

private fun webLinkMarkwon(context: Context, onOpenLink: (String) -> Unit) = Markwon.builder(context)
	.usePlugin(
		object : AbstractMarkwonPlugin() {
			override fun configureTheme(builder: MarkwonTheme.Builder) {
				builder
					.headingBreakHeight(0)
					.headingTextSizeMultipliers(HeadingSizes)
					.bulletWidth((4 * context.resources.displayMetrics.density).toInt())
			}

			override fun configureConfiguration(builder: MarkwonConfiguration.Builder) {
				builder.linkResolver { _, link ->
					if (isWebLink(link)) {
						onOpenLink(link)
					}
				}
			}
		},
	)
	.build()
