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
import javax.swing.JFileChooser
import javax.swing.UIManager

/** Asks with the dialog of the system, and waits for the answer. */
fun choosePicture(title: String): File? =
	askForFiles(title, FileDialog.LOAD, "*.png;*.jpg;*.jpeg;*.webp;*.gif;*.bmp;*.svg").firstOrNull()

/** @param name what the file is called unless the reader wants something else */
fun choosePlace(title: String, name: String): File? = askForFiles(title, FileDialog.SAVE, name).firstOrNull()

fun chooseComics(title: String): List<File> = askForFiles(title, FileDialog.LOAD, "*.cbz;*.zip", areMany = true)

/** ponytail: Swing's own dialog, as AWT cannot ask for a folder. The one of Windows needs native code. */
fun chooseFolder(title: String): File? {
	val usual = UIManager.getLookAndFeel()
	UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName())
	try {
		val chooser = JFileChooser().apply {
			dialogTitle = title
			fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
		}
		val answer = chooser.showOpenDialog(null)
		return chooser.selectedFile.takeIf { answer == JFileChooser.APPROVE_OPTION }
	} finally {
		UIManager.setLookAndFeel(usual)
	}
}

private fun askForFiles(title: String, mode: Int, name: String, areMany: Boolean = false): List<File> {
	val dialog = FileDialog(null as Frame?, title, mode)
	dialog.isMultipleMode = areMany
	// Windows takes a pattern here, and has no other way to show only some kinds of files
	dialog.file = name
	try {
		dialog.isVisible = true
		return dialog.files.toList()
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
