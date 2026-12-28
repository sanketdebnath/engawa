package io.github.sanketdebnath.engawa.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerButtons
import androidx.compose.ui.input.pointer.PointerEventType
import coil3.ImageLoader
import coil3.PlatformContext
import io.github.sanketdebnath.engawa.core.db.MangaDatabase
import io.github.sanketdebnath.engawa.desktop.network.Sources
import io.github.sanketdebnath.engawa.desktop.ui.EngawaTheme
import io.github.sanketdebnath.engawa.desktop.ui.TitleBar
import io.github.sanketdebnath.engawa.desktop.ui.WindowContent
import io.github.sanketdebnath.engawa.desktop.ui.windowTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.Locale

/** Half as many frames as a screen shows, because drawing them takes nearly all the time of these tests. */
const val FRAME_NANOS = 33_333_333L
const val FRAME_COUNT = 75
const val FERRY = 3L

/** Draws the whole window without opening one. The pictures land in `build/screens`, to lay beside the boards. */
abstract class WindowTest {

	@get:Rule
	val folder = TemporaryFolder()

	private val locale = Locale.getDefault()
	protected val database by lazy { MangaDatabase(File(folder.root, "test.db"), "Read later") }
	protected val settings by lazy { openSettings(folder.root).apply { isStatsEnabled = true } }
	protected val web = SampleSources()
	protected val library by lazy { Library(database, settings, web, folder.root) }

	@Before
	fun setUp() = Locale.setDefault(Locale.UK)

	@After
	fun tearDown() {
		database.close()
		Locale.setDefault(locale)
	}

	protected fun ImageComposeScene.click(x: Float, y: Float, button: PointerButton = PointerButton.Primary) {
		val pressed = PointerButtons(
			isPrimaryPressed = button == PointerButton.Primary,
			isSecondaryPressed = button == PointerButton.Secondary,
		)
		sendPointerEvent(PointerEventType.Move, Offset(x, y))
		sendPointerEvent(PointerEventType.Press, Offset(x, y), buttons = pressed, button = button)
		sendPointerEvent(PointerEventType.Release, Offset(x, y), buttons = PointerButtons(), button = button)
	}

	protected fun draw(
		name: String,
		state: WindowState,
		sources: Sources = web,
		isDark: Boolean = true,
		width: Int = 1440,
		height: Int = 900,
		halfway: ImageComposeScene.() -> Unit = {},
	): ByteArray = runBlocking(Dispatchers.Main) {
		// Compose hears of changed state on the main thread, so drawing on another one breaks its layout at times
		val covers = ImageLoader(PlatformContext.INSTANCE)
		val scene = ImageComposeScene(width, height, coroutineContext = Dispatchers.Main) {
			EngawaTheme(covers, isDark) {
				Box {
					WindowContent(library, sources, state)
					TitleBar(windowTitle(state), false, {}, {}, {}, dragArea = { modifier, content -> Box(modifier) { content() } })
				}
			}
		}
		try {
			var image: Image? = null
			repeat(FRAME_COUNT) { frame ->
				if (frame == FRAME_COUNT / 2) {
					scene.halfway()
				}
				image?.close()
				image = scene.render(frame * FRAME_NANOS)
				// The database and the covers answer from other threads
				delay(16)
			}
			val png = checkNotNull(image?.encodeToData(EncodedImageFormat.PNG)).bytes
			File("build/screens").apply { mkdirs() }.resolve("$name.png").writeBytes(png)
			assertTrue(png.isNotEmpty())
			png
		} finally {
			scene.close()
		}
	}
}
