package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.ic_add
import io.github.sanketdebnath.engawa.ui.resources.ic_arrow_back
import io.github.sanketdebnath.engawa.ui.resources.ic_check
import io.github.sanketdebnath.engawa.ui.resources.ic_check_circle
import io.github.sanketdebnath.engawa.ui.resources.ic_chevron_right
import io.github.sanketdebnath.engawa.ui.resources.ic_close
import io.github.sanketdebnath.engawa.ui.resources.ic_delete
import io.github.sanketdebnath.engawa.ui.resources.ic_expand_less
import io.github.sanketdebnath.engawa.ui.resources.ic_expand_more
import io.github.sanketdebnath.engawa.ui.resources.ic_explore_checked
import io.github.sanketdebnath.engawa.ui.resources.ic_explore_normal
import io.github.sanketdebnath.engawa.ui.resources.ic_eye_check
import io.github.sanketdebnath.engawa.ui.resources.ic_folder_star
import io.github.sanketdebnath.engawa.ui.resources.ic_grid
import io.github.sanketdebnath.engawa.ui.resources.ic_heart
import io.github.sanketdebnath.engawa.ui.resources.ic_heart_outline
import io.github.sanketdebnath.engawa.ui.resources.ic_history
import io.github.sanketdebnath.engawa.ui.resources.ic_list
import io.github.sanketdebnath.engawa.ui.resources.ic_next
import io.github.sanketdebnath.engawa.ui.resources.ic_open_external
import io.github.sanketdebnath.engawa.ui.resources.ic_play
import io.github.sanketdebnath.engawa.ui.resources.ic_prev
import io.github.sanketdebnath.engawa.ui.resources.ic_search
import io.github.sanketdebnath.engawa.ui.resources.ic_select_group
import io.github.sanketdebnath.engawa.ui.resources.ic_share
import io.github.sanketdebnath.engawa.ui.resources.ic_sort_asc
import io.github.sanketdebnath.engawa.ui.resources.ic_sort_desc
import io.github.sanketdebnath.engawa.ui.resources.ic_tune
import io.github.sanketdebnath.engawa.ui.resources.ic_view_carousel
import io.github.sanketdebnath.engawa.ui.resources.ic_zoom_in
import io.github.sanketdebnath.engawa.ui.resources.ic_zoom_out
import org.jetbrains.compose.resources.vectorResource

object Icons {

	val History: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_history)
	val Heart: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_heart)
	val HeartOutline: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_heart_outline)
	val ExploreFilled: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_explore_checked)
	val Explore: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_explore_normal)
	val Search: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_search)
	val Grid: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_grid)
	val Carousel: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_view_carousel)
	val ChevronRight: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_chevron_right)
	val Play: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_play)
	val OpenExternal: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_open_external)
	val Check: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_check)
	val SortAscending: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_sort_asc)
	val SortDescending: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_sort_desc)
	val List: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_list)
	val ArrowBack: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_arrow_back)
	val ExpandMore: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_expand_more)
	val ExpandLess: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_expand_less)
	val Add: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_add)
	val PreviousChapter: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_prev)
	val NextChapter: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_next)
	val Tune: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_tune)
	val ZoomIn: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_zoom_in)
	val ZoomOut: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_zoom_out)
	val Close: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_close)
	val Share: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_share)
	val Delete: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_delete)
	val MarkRead: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_eye_check)
	val Categories: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_folder_star)
	val Select: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_check_circle)
	val SelectAll: ImageVector
		@Composable get() = vectorResource(Res.drawable.ic_select_group)

	// Android has no use for these
	val ChevronLeft = icon("M15.41,7.41L14,6l-6,6 6,6 1.41,-1.41L10.83,12z")
	val TwoPages = icon("M3 5v14h8V5H3zm6 12H5V7h4v10zM13 5v14h8V5h-8zm6 12h-4V7h4v10z")
	val Fullscreen = icon("M7 14H5v5h5v-2H7v-3zm-2-4h2V7h3V5H5v5zm12 7h-3v2h5v-5h-2v3zM14 5v2h3v3h2V5h-5z")
}

private const val VIEWPORT = 24f

private fun icon(path: String): ImageVector = ImageVector
	.Builder(
		defaultWidth = VIEWPORT.dp,
		defaultHeight = VIEWPORT.dp,
		viewportWidth = VIEWPORT,
		viewportHeight = VIEWPORT,
	)
	.addPath(pathData = addPathNodes(path), fill = SolidColor(Color.White))
	.build()
