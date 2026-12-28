package io.github.sanketdebnath.engawa.core.util.ext

import android.os.StrictMode

/** Only reports it, because Android may restore a screen that needs the slow object before anything else does. */
fun assertNotInMainThread() = StrictMode.noteSlowCall("Calling this from the main thread is slow")
