package io.github.sanketdebnath.engawa.core.ui.widgets

import org.jetbrains.compose.resources.StringResource

/** Only the model is left of the old view. The name stays because every screen refers to it. */
object ChipsView {

	/** @param title goes before [titleRes] */
	data class ChipModel(
		val title: String? = null,
		val titleRes: StringResource? = null,
		val isWarning: Boolean = false,
		val counter: Int = 0,
		val isChecked: Boolean = false,
		val isCloseable: Boolean = false,
		val data: Any? = null,
	)
}
