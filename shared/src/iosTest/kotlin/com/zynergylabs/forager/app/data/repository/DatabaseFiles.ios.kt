package com.zynergylabs.forager.app.data.repository

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.dataWithContentsOfFile
import platform.posix.memcpy

// AndroidMadeDatabaseReadTest's platform half on iOS (iosTest, so both iOS targets have it).
@OptIn(ExperimentalForeignApi::class)
actual fun copyDatabaseFile(from: String, to: String) {
    val fm = NSFileManager.defaultManager
    fm.removeItemAtPath(to, null)
    check(fm.copyItemAtPath(from, to, null)) { "could not copy $from to $to" }
}

@OptIn(ExperimentalForeignApi::class)
actual fun readHeaderVersion(path: String): Long {
    val data = checkNotNull(NSData.dataWithContentsOfFile(path)) { "could not read $path" }
    check(data.length.toLong() >= 100) { "$path is shorter than a SQLite header" }
    val bytes = ByteArray(100)
    bytes.usePinned { memcpy(it.addressOf(0), data.bytes, 100u) }
    return (96..99).fold(0L) { acc, i -> (acc shl 8) or (bytes[i].toLong() and 0xff) }
}
