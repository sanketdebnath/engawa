package io.github.sanketdebnath.engawa.local.data

import okio.Buffer
import java.io.File

private const val SCHEME_FILE = "file"
private const val SCHEME_ZIP = "file+zip"
private const val SCHEME_LEGACY_CBZ = "cbz"
private const val SCHEME_LEGACY_ZIP = "zip"
private const val UNESCAPED = "_-!.~'()*"

/**
 * The address of a file or folder, or with a [fragment], of something in it.
 * Written as Android's `Uri` does, because pages and chapters are recognised by numbers made from that text.
 */
internal data class LocalAddress(
	private val scheme: String,
	private val encodedPath: String,
	val fragment: String? = null,
) {

	constructor(file: File) : this(SCHEME_FILE, encode(file.absolutePath.withForwardSlashes().asRooted(), keep = "/"))

	val isFile: Boolean
		get() = scheme == SCHEME_FILE

	val isZip: Boolean
		get() = scheme == SCHEME_ZIP || scheme == SCHEME_LEGACY_CBZ || scheme == SCHEME_LEGACY_ZIP

	/** On Windows the path starts with a slash before the drive, which [File] understands. */
	val file: File
		get() = File(decode(encodedPath))

	fun inside(path: String, isInZip: Boolean) = copy(scheme = if (isInZip) SCHEME_ZIP else scheme, fragment = path)

	/** Only what would end the path is escaped, so that the pages of older downloads keep their addresses. */
	fun child(path: String) = copy(
		encodedPath = encodedPath + '/' + path.withForwardSlashes()
			.replace("%", "%25").replace("#", "%23").replace("?", "%3F"),
	)

	override fun toString() = "$scheme://$encodedPath" + fragment?.let { "#" + encode(it) }.orEmpty()

	companion object {

		fun parse(address: String) = LocalAddress(
			scheme = address.substringBefore(':', missingDelimiterValue = ""),
			encodedPath = address.substringAfter(':').substringBefore('#').removePrefix("//"),
			fragment = address.substringAfter('#', missingDelimiterValue = "").takeIf { '#' in address }?.let(::decode),
		)

		private fun String.asRooted() = if (startsWith('/')) this else "/$this"

		private fun encode(text: String, keep: String = ""): String = buildString(text.length) {
			for (byte in text.encodeToByteArray()) {
				val c = byte.toInt().toChar()
				if (c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c in UNESCAPED || c in keep) {
					append(c)
				} else {
					append('%').append(byte.toHexString(HexFormat.UpperCase))
				}
			}
		}

		private fun decode(text: String): String {
			val result = Buffer()
			var i = 0
			while (i < text.length) {
				val code = if (text[i] == '%') text.substring(i + 1, minOf(i + 3, text.length)) else ""
				val byte = code.takeIf { it.length == 2 }?.toIntOrNull(radix = 16)
				if (byte == null) {
					val size = if (text[i].isHighSurrogate() && i + 1 < text.length) 2 else 1
					result.writeUtf8(text, i, i + size)
					i += size
				} else {
					result.writeByte(byte)
					i += 3
				}
			}
			return result.readUtf8()
		}
	}
}

/** Windows separates folders with backslashes, archives and addresses never do. */
internal fun String.withForwardSlashes() = if (File.separatorChar == '\\') replace('\\', '/') else this

class ArchiveEntry(val archive: File, val path: String)

/** What an [address] refers to if that lies in an archive. */
fun archiveEntryOf(address: String): ArchiveEntry? = LocalAddress.parse(address).takeIf { it.isZip }?.let {
	ArchiveEntry(it.file, it.fragment ?: return null)
}

/** The file or folder an address of a local manga refers to. */
fun localFileOf(address: String): File = LocalAddress.parse(address).file
