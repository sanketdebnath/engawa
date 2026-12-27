package io.github.sanketdebnath.engawa.library.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel

@Composable
fun Cover(
	item: MangaListModel,
	modifier: Modifier = Modifier,
	showTitleOnError: Boolean = true,
) = Cover(item.manga, item.coverUrl, modifier, item.title.takeIf { showTitleOnError })

@Composable
fun CoverBackdrop(item: MangaListModel?, modifier: Modifier = Modifier) =
	CoverBackdrop(item?.manga, item?.coverUrl, modifier)
