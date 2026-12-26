package com.zynergylabs.forager.app.settings

import com.zynergylabs.forager.app.data.excludeFromBackup
import com.zynergylabs.forager.app.data.setProtectionClassC
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.NSDataWritingAtomic
import platform.Foundation.NSDataWritingFileProtectionCompleteUntilFirstUserAuthentication
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSThread
import platform.Foundation.NSUserDomainMask
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.writeToFile
import platform.UIKit.UIApplication

/** The settings' own folder in `Library/Application Support`, beside the database's `Database` (seam S3). */
const val SETTINGS_FOLDER = "Settings"

/** The settings file's name (seam S3). */
const val SETTINGS_FILE_NAME = "settings.plist"

/** What a read of the file found. */
internal sealed interface FileRead {
    data object Missing : FileRead
    data class Bytes(val data: NSData) : FileRead

    /** The file is there and could not be read: never taken for a corrupt file, so never overwritten. */
    data class Unreadable(val error: String) : FileRead
}

/** The file's bytes on disk; a test may wrap the real one to fail or to change what it reads. */
internal interface SettingsFileIo {
    val path: String

    /** Creates the folder if missing, with its protection class and its backup exclusion. Throws if it cannot. */
    fun prepareFolder()

    fun read(): FileRead

    /** Replaces the file with [data], atomically. Throws with Foundation's error if it cannot. */
    fun write(data: NSData)

    fun remove()
}

/**
 * The calls [PlistSettingsFileIo] makes on the folder and the file. The defaults are the database's own
 * (`data/DatabaseFileProtection.kt`: `setProtectionClassC` :47-59, `excludeFromBackup` :68-75; used by
 * `ForagerRepositories.open`, `data/ForagerRepositories.kt:66-70`), so the settings are kept out of backups exactly as the
 * database is (RECORD -288, -289; -409 Q7). A test replaces one at a time with a call that does nothing, and the read-back
 * must catch it (the database's S2 rule).
 */
internal class SettingsFileCalls(
    val protect: (path: String) -> Unit = { setProtectionClassC(it, mutableSetOf()) },
    val excludeFolder: (path: String) -> Unit = ::excludeFromBackup,
    val excludeFile: (path: String) -> Unit = ::excludeFromBackup,
)

/**
 * The real file, at [path] (the app's: [defaultSettingsPath]).
 *
 * **The folder** is made, given protection class C (readable and writable while the phone is locked after its first unlock,
 * as the off-track reminder is read during a walk) and excluded from backup before the file first exists, as the database's
 * folder is (`ForagerRepositories.kt:68-70`).
 *
 * **Each write** is atomic (a new file put in the old one's place, with class C in the write itself, as the GPX file is
 * written, `journal/IosTrackActions.kt:162`), and the file's own exclusion is set again after every replace: whether a
 * replaced file keeps the key is printed by `SettingsFileTest`, not relied on (seam S3); the folder's key is the second
 * cover, as for the database (`DatabaseFileProtection.kt:62-67`).
 */
internal class PlistSettingsFileIo(
    override val path: String,
    private val calls: SettingsFileCalls = SettingsFileCalls(),
) : SettingsFileIo {
    private val folder = path.substringBeforeLast('/')

    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    override fun prepareFolder() = memScoped {
        val error = alloc<ObjCObjectVar<NSError?>>()
        val ok = NSFileManager.defaultManager.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = error.ptr)
        check(ok) { "could not create $folder: ${error.value?.localizedDescription}" }
        calls.protect(folder)
        calls.excludeFolder(folder)
    }

    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    override fun read(): FileRead = memScoped {
        if (!NSFileManager.defaultManager.fileExistsAtPath(path)) return FileRead.Missing
        val error = alloc<ObjCObjectVar<NSError?>>()
        val data = NSData.dataWithContentsOfFile(path, 0u, error.ptr)
            ?: return FileRead.Unreadable("${error.value?.domain} ${error.value?.code}: ${error.value?.localizedDescription}")
        FileRead.Bytes(data)
    }

    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    override fun write(data: NSData) = memScoped {
        val error = alloc<ObjCObjectVar<NSError?>>()
        val ok = data.writeToFile(path, NSDataWritingAtomic or NSDataWritingFileProtectionCompleteUntilFirstUserAuthentication, error.ptr)
        check(ok) { "could not write $path: ${error.value?.localizedDescription}" }
        calls.excludeFile(path)
    }

    @OptIn(ExperimentalForeignApi::class)
    override fun remove() {
        if (NSFileManager.defaultManager.fileExistsAtPath(path) && !NSFileManager.defaultManager.removeItemAtPath(path, null)) {
            throw IllegalStateException("could not remove $path")
        }
    }
}

/** `Library/Application Support/Settings/settings.plist` in the app's container (seam S3). */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal fun defaultSettingsPath(): String = memScoped {
    val error = alloc<ObjCObjectVar<NSError?>>()
    val url = NSFileManager.defaultManager.URLForDirectory(
        directory = NSApplicationSupportDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = error.ptr,
    )
    val support = checkNotNull(url?.path) { "no Application Support folder: ${error.value?.localizedDescription}" }
    "$support/$SETTINGS_FOLDER/$SETTINGS_FILE_NAME"
}

/**
 * Whether the phone's protected data can be read now (false before the first unlock after a restart). UIKit's answer is a
 * main-thread one and needs the app's `UIApplication`: off the main thread, or in a process that is no app (the Kotlin
 * test executable, not an `.app` bundle), it is not asked and the log says so (the app first opens the store at launch, on
 * the main thread: Night Mode reads it before the first frame).
 */
internal fun protectedDataAvailableNow(log: (String) -> Unit): Boolean {
    if (!NSBundle.mainBundle.bundlePath.endsWith(".app")) {
        log("not an app bundle (${NSBundle.mainBundle.bundlePath.substringAfterLast('/')}): protected data taken as available")
        return true
    }
    if (!NSThread.isMainThread) {
        log("opened off the main thread: protected data taken as available (UIKit is asked on the main thread only)")
        return true
    }
    return UIApplication.sharedApplication.protectedDataAvailable
}
