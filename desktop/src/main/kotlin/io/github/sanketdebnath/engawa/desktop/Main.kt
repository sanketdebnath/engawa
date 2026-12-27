package io.github.sanketdebnath.engawa.desktop

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import io.github.sanketdebnath.engawa.core.db.MangaDatabase
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.FileStore
import io.github.sanketdebnath.engawa.desktop.network.WebSources
import io.github.sanketdebnath.engawa.desktop.ui.EngawaTheme
import io.github.sanketdebnath.engawa.desktop.ui.TitleBar
import io.github.sanketdebnath.engawa.desktop.ui.WindowContent
import io.github.sanketdebnath.engawa.desktop.ui.windowTitle
import java.awt.Dimension
import java.awt.Frame
import java.awt.GraphicsEnvironment
import java.awt.Rectangle
import java.io.File
import kotlin.system.exitProcess

private const val DATABASE_NAME = "engawa.db"

/** The Android app calls its first category the same. */
private const val FIRST_CATEGORY = "Read later"

private val MinimumSize = Dimension(900, 600)

fun main(arguments: Array<String>) {
	val folder = dataFolder(arguments)
	val database = openLibrary(folder)
	val settings = openSettings(folder)
	try {
		val sources = WebSources(folder, settings)
		showWindow(Library(database, settings, sources, folder), sources, settings)
	} finally {
		database.close()
	}
	// The network threads would keep the program running for another minute
	exitProcess(0)
}

internal fun openLibrary(folder: File): MangaDatabase {
	check(folder.isDirectory || folder.mkdirs()) { "Cannot create $folder" }
	return MangaDatabase(File(folder, DATABASE_NAME), FIRST_CATEGORY)
}

internal fun openSettings(folder: File) = AppSettings(FileStore(File(folder, "settings.json")))

private fun showWindow(
	library: Library,
	sources: WebSources,
	settings: AppSettings,
) = application(exitProcessOnExit = false) {
	val screen = remember { GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds }
	val frame = rememberWindowState(
		position = WindowPosition(Alignment.Center),
		size = DpSize(minOf(1440, screen.width).dp, minOf(900, screen.height).dp),
	)
	val state = remember { WindowState(settings) }
	fun toggle(placement: WindowPlacement) {
		frame.placement = if (frame.placement == placement) WindowPlacement.Floating else placement
	}
	Window(
		onCloseRequest = ::exitApplication,
		state = frame,
		title = "Engawa",
		undecorated = true,
		onPreviewKeyEvent = { event ->
			val isLeavingFullscreen = event.isPressOf(Key.Escape) && frame.placement == WindowPlacement.Fullscreen
			if (event.isPressOf(Key.F11) || isLeavingFullscreen) {
				toggle(WindowPlacement.Fullscreen)
				true
			} else {
				event.type == KeyEventType.KeyDown && state.onKey(event.key, event.isCtrlPressed)
			}
		},
	) {
		LaunchedEffect(window) { window.minimumSize = MinimumSize }
		fun toggleMaximised() {
			window.maximizedBounds = window.boundsBesideTaskbar()
			toggle(WindowPlacement.Maximized)
		}
		// Pages are read on ink, whatever the theme
		EngawaTheme(sources.images, isDark = isSystemInDarkTheme() || state.reader != null) {
			Box(Modifier.fillMaxSize()) {
				val isFullscreen = frame.placement == WindowPlacement.Fullscreen
				WindowContent(library, sources, state, isFullscreen) { toggle(WindowPlacement.Fullscreen) }
				if (!isFullscreen) {
					TitleBar(
						title = windowTitle(state),
						isMaximised = frame.placement == WindowPlacement.Maximized,
						onMinimise = { frame.isMinimized = true },
						onMaximise = ::toggleMaximised,
						onClose = ::exitApplication,
						dragArea = { modifier, content ->
							val maximise = Modifier.pointerInput(Unit) {
								detectTapGestures(onDoubleTap = { toggleMaximised() })
							}
							WindowDraggableArea(modifier.then(maximise), content)
						},
					)
				}
			}
		}
	}
}

/** A window without the system's frame covers the taskbar when it is maximised, unless told where to stop. */
private fun Frame.boundsBesideTaskbar(): Rectangle {
	val screen = graphicsConfiguration.bounds
	val taken = toolkit.getScreenInsets(graphicsConfiguration)
	return Rectangle(
		taken.left,
		taken.top,
		screen.width - taken.left - taken.right,
		screen.height - taken.top - taken.bottom,
	)
}

private fun KeyEvent.isPressOf(expected: Key) = type == KeyEventType.KeyDown && key == expected
