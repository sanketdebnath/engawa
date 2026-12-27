package io.github.sanketdebnath.engawa.list.ui.model

import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

data class ErrorState(
	val exception: Throwable,
	val icon: DrawableResource,
	val canRetry: Boolean,
	val buttonText: StringResource,
	val secondaryButtonText: StringResource?,
) : ListModel
