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
    /** Throws when Foundation reports no size (the review's N5): a failed read must not pass the caller's "-wal is empty" check. */
    fun length(): Long {
        val attributes = checkNotNull(NSFileManager.defaultManager.attributesOfItemAtPath(path, null)) { "no attributes for $path" }
        return checkNotNull(attributes[NSFileSize] as NSNumber?) { "no size for $path" }.longLongValue
    }
}
