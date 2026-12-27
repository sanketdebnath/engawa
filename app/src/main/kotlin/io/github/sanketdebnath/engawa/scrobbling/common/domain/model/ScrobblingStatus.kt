package io.github.sanketdebnath.engawa.scrobbling.common.domain.model

import io.github.sanketdebnath.engawa.list.ui.model.ListModel

enum class ScrobblingStatus : ListModel {

	PLANNED, READING, RE_READING, COMPLETED, ON_HOLD, DROPPED
}
