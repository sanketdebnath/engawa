package io.github.sanketdebnath.engawa.details.ui

import android.text.Spanned
import android.text.style.URLSpan
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import io.github.sanketdebnath.engawa.core.util.ext.isHttpUrl

actual fun CharSequence.withSafeLinks(onClick: (String) -> Unit): AnnotatedString {
	val source = this
	return buildAnnotatedString {
		append(source.toString())
		if (source !is Spanned) {
			return@buildAnnotatedString
		}
		val styles = TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline))
		for (span in source.getSpans(0, source.length, URLSpan::class.java)) {
			val url = span.url?.takeIf { it.isHttpUrl() } ?: continue
			addLink(
				LinkAnnotation.Clickable(url, styles) { onClick(url) },
				source.getSpanStart(span),
				source.getSpanEnd(span),
			)
		}
	}
}
