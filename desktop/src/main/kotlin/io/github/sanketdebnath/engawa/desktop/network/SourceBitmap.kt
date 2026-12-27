package io.github.sanketdebnath.engawa.desktop.network

import okio.IOException
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.koitharu.kotatsu.parsers.bitmap.Bitmap
import org.koitharu.kotatsu.parsers.bitmap.Rect
import org.jetbrains.skia.Bitmap as SkiaBitmap
import org.jetbrains.skia.Rect as SkiaRect

/** Lets a parser put the pieces of a scrambled page back together. */
class SourceBitmap private constructor(private val bitmap: SkiaBitmap) : Bitmap, AutoCloseable {

	override val width: Int
		get() = bitmap.width

	override val height: Int
		get() = bitmap.height

	override fun drawBitmap(sourceBitmap: Bitmap, src: Rect, dst: Rect) {
		Image.makeFromBitmap((sourceBitmap as SourceBitmap).bitmap).use { image ->
			Canvas(bitmap).use { it.drawImageRect(image, src.toSkia(), dst.toSkia()) }
		}
	}

	fun toPng(): ByteArray = Image.makeFromBitmap(bitmap).use { image ->
		image.encodeToData(EncodedImageFormat.PNG)?.bytes ?: throw IOException("Cannot store the page")
	}

	override fun close() = bitmap.close()

	companion object {

		fun create(width: Int, height: Int): SourceBitmap =
			SourceBitmap(SkiaBitmap().apply { check(allocN32Pixels(width, height)) { "No memory for $width x $height" } })

		fun decode(bytes: ByteArray): SourceBitmap {
			val image = try {
				Image.makeFromEncoded(bytes)
			} catch (e: IllegalArgumentException) {
				throw IOException("The page is not a picture", e)
			}
			return image.use { SourceBitmap(SkiaBitmap.makeFromImage(it)) }
		}

		private fun Rect.toSkia() = SkiaRect.makeLTRB(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat())
	}
}
