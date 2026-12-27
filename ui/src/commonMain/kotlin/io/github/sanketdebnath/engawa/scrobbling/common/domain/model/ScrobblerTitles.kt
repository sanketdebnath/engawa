package io.github.sanketdebnath.engawa.scrobbling.common.domain.model

import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.anilist
import io.github.sanketdebnath.engawa.ui.resources.kitsu
import io.github.sanketdebnath.engawa.ui.resources.mal
import io.github.sanketdebnath.engawa.ui.resources.shikimori
import org.jetbrains.compose.resources.StringResource

val ScrobblerService.title: StringResource
	get() = when (this) {
		ScrobblerService.SHIKIMORI -> Res.string.shikimori
		ScrobblerService.ANILIST -> Res.string.anilist
		ScrobblerService.MAL -> Res.string.mal
		ScrobblerService.KITSU -> Res.string.kitsu
	}
