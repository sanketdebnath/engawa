package io.github.sanketdebnath.engawa.desktop.ui

import java.awt.FileDialog
import java.awt.Frame
import java.awt.Image
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.io.File
import javax.imageio.ImageIO

/** Asks with the dialog of the system, and waits for the answer. */
fun choosePicture(title: String): File? = askForFile(title, FileDialog.LOAD, "*.png;*.jpg;*.jpeg;*.webp;*.gif;*.bmp;*.svg")

/** @param name what the file is called unless the reader wants something else */
fun choosePlace(title: String, name: String): File? = askForFile(title, FileDialog.SAVE, name)

private fun askForFile(title: String, mode: Int, name: String): File? {
	val dialog = FileDialog(null as Frame?, title, mode)
	// Windows takes a pattern here, and has no other way to show pictures only
	dialog.file = name
	try {
		dialog.isVisible = true
		return dialog.files.firstOrNull()
	} finally {
		dialog.dispose()
	}
}

fun copyPicture(png: ByteArray) {
	val picture = CopiedPicture(ImageIO.read(png.inputStream()))
	Toolkit.getDefaultToolkit().systemClipboard.setContents(picture, null)
}

private class CopiedPicture(private val image: Image) : Transferable {

	override fun getTransferDataFlavors(): Array<DataFlavor> = arrayOf(DataFlavor.imageFlavor)

	override fun isDataFlavorSupported(flavor: DataFlavor): Boolean = flavor == DataFlavor.imageFlavor

	override fun getTransferData(flavor: DataFlavor): Any =
		if (isDataFlavorSupported(flavor)) image else throw UnsupportedFlavorException(flavor)
}
