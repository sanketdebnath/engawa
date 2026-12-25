package io.github.sanketdebnath.engawa.image.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.SavedStateHandle
import coil3.ImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import io.github.sanketdebnath.engawa.BuildConfig
import io.github.sanketdebnath.engawa.core.model.MangaSource
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.core.util.ext.MutableEventFlow
import io.github.sanketdebnath.engawa.core.util.ext.call
import io.github.sanketdebnath.engawa.core.util.ext.getDrawableOrThrow
import io.github.sanketdebnath.engawa.core.util.ext.mangaSourceExtra
import io.github.sanketdebnath.engawa.core.util.ext.require
import java.io.File
import java.io.OutputStream
import javax.inject.Inject

/** One file that each share overwrites, so that shared images do not pile up. */
private const val SHARED_IMAGE = "shared_image.png"

@HiltViewModel
class ImageViewModel @Inject constructor(
	@ApplicationContext private val context: Context,
	private val savedStateHandle: SavedStateHandle,
	private val coil: ImageLoader,
) : BaseViewModel() {

	val onImageSaved = MutableEventFlow<Uri>()
	val onImageReadyToShare = MutableEventFlow<Uri>()

	fun saveImage(destination: Uri) {
		launchLoadingJob(Dispatchers.Default) {
			val bitmap = loadBitmap()
			runInterruptible(Dispatchers.IO) {
				context.contentResolver.openOutputStream(destination)?.use { output ->
					bitmap.writeAsPng(output)
				} ?: error("Cannot open output stream")
			}
			onImageSaved.call(destination)
		}
	}

	fun shareImage() {
		launchLoadingJob(Dispatchers.Default) {
			val bitmap = loadBitmap()
			val file = File(context.cacheDir, SHARED_IMAGE)
			runInterruptible(Dispatchers.IO) {
				file.outputStream().use { output -> bitmap.writeAsPng(output) }
			}
			onImageReadyToShare.call(
				FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.files", file),
			)
		}
	}

	private suspend fun loadBitmap(): Bitmap {
		val request = ImageRequest.Builder(context)
			.data(savedStateHandle.require<Uri>(AppRouter.KEY_DATA))
			.memoryCachePolicy(CachePolicy.DISABLED)
			.mangaSourceExtra(MangaSource(savedStateHandle[AppRouter.KEY_SOURCE]))
			.build()
		return coil.execute(request).getDrawableOrThrow().toBitmap()
	}

	private fun Bitmap.writeAsPng(output: OutputStream) {
		check(compress(Bitmap.CompressFormat.PNG, 100, output))
	}
}
