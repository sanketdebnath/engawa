package io.github.sanketdebnath.engawa.scrobbling.common.domain

import okio.IOException
import io.github.sanketdebnath.engawa.scrobbling.common.domain.model.ScrobblerService

class ScrobblerAuthRequiredException(
	val scrobbler: ScrobblerService,
) : IOException()
