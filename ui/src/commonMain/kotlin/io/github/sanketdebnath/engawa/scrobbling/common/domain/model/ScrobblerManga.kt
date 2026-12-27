package io.github.sanketdebnath.engawa.scrobbling.common.domain.model

import io.github.sanketdebnath.engawa.list.ui.model.ListModel

data class ScrobblerManga(
	val id: Long,
	val name: String,
	val altName: String?,
	val cover: String?,
	val url: String,
	val isBestMatch: Boolean,
) : ListModel {

	override fun toString(): String {
		return "ScrobblerManga #$id \"$name\" $url"
	}
}
