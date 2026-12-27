package io.github.sanketdebnath.engawa.list.ui.model

import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

data class InfoModel(
	val key: String,
	val title: StringResource,
	val text: StringResource,
	val icon: DrawableResource,
) : ListModel
