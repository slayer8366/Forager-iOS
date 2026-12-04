package java.io

import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSNumber

/**
 * A stand-in for the three members of `java.io.File` that Forager's `AndroidMadeDatabase.write` uses (from Forager pre-main
 * 163efcecd, its `-wal` check after the checkpoint; the review's S2 there, Forager RECORD -2270), so that file compiles
 * byte for byte on iOS as well as the JVM (RECORD -291). On the JVM the real class is used. iosTest only, never the app.
 */
class File(val path: String) {
    fun exists(): Boolean = NSFileManager.defaultManager.fileExistsAtPath(path)

    @OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
    fun length(): Long =
        (NSFileManager.defaultManager.attributesOfItemAtPath(path, null)?.get(NSFileSize) as NSNumber?)?.longLongValue ?: 0L
}
