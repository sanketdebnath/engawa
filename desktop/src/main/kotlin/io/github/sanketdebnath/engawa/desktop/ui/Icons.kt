package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** The icons of the Android app. Its drawables name Android colours, which Compose cannot read on desktop. */
object Icons {

	val History = icon(
		"M13 3c-4.97 0-9 4.03-9 9H1l3.89 3.89 0.07 0.14L9 12H6c0-3.87 3.13-7 7-7s7 3.13 7 7-3.13 7-7 7c-1.93 " +
			"0-3.68-0.79-4.94-2.06l-1.42 1.42C8.27 19.99 10.51 21 13 21c4.97 0 9-4.03 9-9s-4.03-9-9-9zm-1 5v5l4.28 " +
			"2.54 0.72-1.21-3.5-2.08V8H12z",
	)
	val Heart = icon(
		"M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41 0.81 4.5 2.09C13.09 3.81 " +
			"14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z",
	)
	val HeartOutline = icon(
		"M16.5 3c-1.74 0-3.41 0.81-4.5 2.09C10.91 3.81 9.24 3 7.5 3 4.42 3 2 5.42 2 8.5c0 3.78 3.4 6.86 8.55 " +
			"11.54L12 21.35l1.45-1.32C18.6 15.36 22 12.28 22 8.5 22 5.42 19.58 3 16.5 3zm-4.4 15.55l-0.1 0.1-0.1-0.1" +
			"C7.14 14.24 4 11.39 4 8.5 4 6.5 5.5 5 7.5 5c1.54 0 3.04 0.99 3.57 2.36h1.87C13.46 5.99 14.96 5 16.5 5c2 " +
			"0 3.5 1.5 3.5 3.5 0 2.89-3.14 5.74-7.9 10.05z",
	)
	val ExploreFilled = icon(
		"M12,10.9c-0.61,0 -1.1,0.49 -1.1,1.1s0.49,1.1 1.1,1.1c0.61,0 1.1,-0.49 1.1,-1.1s-0.49,-1.1 -1.1,-1.1zM12,2" +
			"C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2zM14.19,14.19L6,18l3.81,-8.19L18,6l-3.81,8.19z",
	)
	val Explore = icon(
		"M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2zM12,20c-4.41,0 -8,-3.59 -8,-8s3.59,-8 " +
			"8,-8 8,3.59 8,8 -3.59,8 -8,8zM6.5,17.5l7.51,-3.49L17.5,6.5 9.99,9.99 6.5,17.5zM12,10.9c0.61,0 1.1,0.49 " +
			"1.1,1.1s-0.49,1.1 -1.1,1.1 -1.1,-0.49 -1.1,-1.1 0.49,-1.1 1.1,-1.1z",
	)
	val Search = icon(
		"M15.5,14h-0.79l-0.28,-0.27C15.41,12.59 16,11.11 16,9.5 16,5.91 13.09,3 9.5,3S3,5.91 3,9.5 5.91,16 9.5,16c1.61,0 " +
			"3.09,-0.59 4.23,-1.57l0.27,0.28v0.79l5,4.99L20.49,19l-4.99,-5zM9.5,14C7.01,14 5,11.99 5,9.5S7.01,5 9.5,5 " +
			"14,7.01 14,9.5 11.99,14 9.5,14z",
	)
	val Grid = icon("M3 11h8V3H3m2 2h4v4H5m8 12h8v-8h-8m2 2h4v4h-4M3 21h8v-8H3m2 2h4v4H5m8-16v8h8V3m-2 6h-4V5h4z")
	val Carousel = icon("M2,7h4v10H2zM7,19h10V5H7zM9,7h6v10H9zM18,7h4v10h-4z")
	val ChevronLeft = icon("M15.41,7.41L14,6l-6,6 6,6 1.41,-1.41L10.83,12z")
	val ChevronRight = icon("M10,6L8.59,7.41 13.17,12l-4.58,4.59L10,18l6,-6z")
	val Play = icon("M8 5v14l11-7L8 5z")
	val OpenExternal = icon(
		"M19 19H5V5h7V3H5C3.89 3 3 3.9 3 5v14c0 1.1 0.89 2 2 2h14c1.1 0 2-0.9 2-2v-7h-2v7zM14 3v2h3.59l-9.83 9.83 " +
			"1.41 1.41L19 6.41V10h2V3h-7z",
	)
	val Check = icon("M9 16.17L4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41L9 16.17z")
	val SortAscending = icon("M19 17H22L18 21L14 17H17V3H19M2 17H12V19H2M6 5V7H2V5M2 11H9V13H2V11Z")
	val SortDescending = icon("M19 7H22L18 3L14 7H17V21H19M2 17H12V19H2M6 5V7H2V5M2 11H9V13H2V11Z")
	val List = icon("M3 4h4v4H3V4m6 1v2h12V5H9m-6 5h4v4H3v-4m6 1v2h12v-2H9m-6 5h4v4H3v-4m6 1v2h12v-2H9")
	val ArrowBack = icon("M20,11H7.83l5.59,-5.59L12,4l-8,8 8,8 1.41,-1.41L7.83,13H20v-2z")
	val ExpandMore = icon("M16.59,8.59L12,13.17 7.41,8.59 6,10l6,6 6,-6z")
	val Add = icon("M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z")
	val PreviousChapter = icon("M6,6H8V18H6M9.5,12L18,18V6M16,14.14L12.97,12L16,9.86V14.14Z")
	val NextChapter = icon("M6,18L14.5,12L6,6M8,9.86L11.03,12L8,14.14M16,6H18V18H16")
	val TwoPages = icon("M3 5v14h8V5H3zm6 12H5V7h4v10zM13 5v14h8V5h-8zm6 12h-4V7h4v10z")
	val Fullscreen = icon("M7 14H5v5h5v-2H7v-3zm-2-4h2V7h3V5H5v5zm12 7h-3v2h5v-5h-2v3zM14 5v2h3v3h2V5h-5z")
	val Tune = icon(
		"M3,17v2h6v-2H3zM3,5v2h10V5H3zM13,21v-2h8v-2h-8v-2h-2v6h2zM7,9v2H3v2h4v2h2V9H7zM21,13v-2H11v2h10z" +
			"M15,9h2V7h4V5h-4V3h-2v6z",
	)
	private const val GLASS = "M15.5,14L20.5,19L19,20.5L14,15.5V14.71L13.73,14.43C12.59,15.41 11.11,16 9.5,16" +
		"A6.5,6.5 0 0,1 3,9.5A6.5,6.5 0 0,1 9.5,3A6.5,6.5 0 0,1 16,9.5C16,11.11 15.41,12.59 14.43,13.73L14.71,14" +
		"H15.5M9.5,14C12,14 14,12 14,9.5C14,7 12,5 9.5,5C7,5 5,7 5,9.5C5,12 7,14 9.5,14"
	val ZoomIn = icon(GLASS + "M12,10H10V12H9V10H7V9H9V7H10V9H12V10Z")
	val ZoomOut = icon(GLASS + "M7,9H12V10H7Z")
	val Close = icon(
		"M19,6.41L17.59,5 12,10.59 6.41,5 5,6.41 10.59,12 5,17.59 6.41,19 12,13.41 17.59,19 19,17.59 13.41,12z",
	)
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
