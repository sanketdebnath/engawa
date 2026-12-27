package io.github.sanketdebnath.engawa.desktop.ui

import java.awt.Desktop
import java.io.IOException
import java.net.URI

/** The address comes from a website or a backup, and the system would start a program for some other kinds. */
internal fun webAddress(url: String): URI? = runCatching { URI(url) }.getOrNull()
	?.takeIf { (it.scheme == "https" || it.scheme == "http") && it.host != null }

fun openWebsite(address: URI) {
	if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
		return
	}
	try {
		Desktop.getDesktop().browse(address)
	} catch (e: IOException) {
		// The system has no browser, and says so itself where it can
		e.printStackTrace()
	}
}
