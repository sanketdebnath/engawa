package io.github.sanketdebnath.engawa.scrobbling.common.domain.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.sanketdebnath.engawa.R

@get:StringRes
val ScrobblerService.titleResId: Int
	get() = when (this) {
		ScrobblerService.SHIKIMORI -> R.string.shikimori
		ScrobblerService.ANILIST -> R.string.anilist
		ScrobblerService.MAL -> R.string.mal
		ScrobblerService.KITSU -> R.string.kitsu
	}

// Compose cannot load ic_shikimori, which only adds a tint to this picture
@get:DrawableRes
val ScrobblerService.iconResId: Int
	get() = when (this) {
		ScrobblerService.SHIKIMORI -> R.drawable.ic_shikimori_raw
		ScrobblerService.ANILIST -> R.drawable.ic_anilist
		ScrobblerService.MAL -> R.drawable.ic_mal
		ScrobblerService.KITSU -> R.drawable.ic_kitsu
	}
