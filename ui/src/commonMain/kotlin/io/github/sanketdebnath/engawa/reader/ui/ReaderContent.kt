package io.github.sanketdebnath.engawa.reader.ui

import io.github.sanketdebnath.engawa.reader.ui.pager.ReaderPage

data class ReaderContent(
	val pages: List<ReaderPage>,
	val state: ReaderState?
)