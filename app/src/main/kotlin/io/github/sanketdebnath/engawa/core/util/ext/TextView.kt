package io.github.sanketdebnath.engawa.core.util.ext

import android.graphics.Typeface
import android.widget.TextView
import androidx.core.view.isGone
import androidx.core.view.isVisible

var TextView.textAndVisible: CharSequence?
	get() = text?.takeIf { isVisible }
	set(value) {
		text = value
		isGone = value.isNullOrEmpty()
	}

var TextView.isBold: Boolean
	get() = typeface.isBold
	set(value) {
		var style = typeface.style
		style = if (value) {
			style or Typeface.BOLD
		} else {
			style and Typeface.BOLD.inv()
		}
		setTypeface(typeface, style)
	}
