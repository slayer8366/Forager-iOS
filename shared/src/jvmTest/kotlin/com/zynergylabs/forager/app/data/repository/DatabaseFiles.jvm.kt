package com.zynergylabs.forager.app.data.repository

import java.io.File
import java.io.RandomAccessFile

// AndroidMadeDatabaseReadTest's platform half on the JVM.
actual fun copyDatabaseFile(from: String, to: String) {
    File(from).copyTo(File(to), overwrite = true)
}

actual fun readHeaderVersion(path: String): Long =
    RandomAccessFile(path, "r").use { f ->
        f.seek(96)
        f.readInt().toLong()
    }
