package io.github.sanketdebnath.engawa.list.ui.model

import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

data class EmptyState(
	val textPrimary: StringResource,
	val textSecondary: StringResource? = null,
	val action: StringResource? = null,
	// Without one a magnifier is drawn, which fits a filter or search that matched nothing
	val icon: DrawableResource? = null,
) : ListModel
