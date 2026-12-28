package io.github.sanketdebnath.engawa.desktop.ui

import java.awt.Desktop
import java.io.File
import java.io.IOException
import java.net.URI

/** The address comes from a website or a backup, and the system would start a program for some other kinds. */
internal fun webAddress(url: String): URI? = runCatching { URI(url) }.getOrNull()
	?.takeIf { (it.scheme == "https" || it.scheme == "http") && it.host != null }

fun openWebsite(address: URI) = askSystem(Desktop.Action.BROWSE) { browse(address) }

/** @param file of a manga, which is a folder or one archive */
fun openFolder(file: File) = askSystem(Desktop.Action.OPEN) { open(if (file.isDirectory) file else file.parentFile) }

private fun askSystem(action: Desktop.Action, block: Desktop.() -> Unit) {
	if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(action)) {
		return
	}
	try {
		Desktop.getDesktop().block()
	} catch (e: IOException) {
		// The system has no program for it, and says so itself where it can
		e.printStackTrace()
	} catch (e: IllegalArgumentException) {
		// The folder was deleted in the meantime
		e.printStackTrace()
	}
}
