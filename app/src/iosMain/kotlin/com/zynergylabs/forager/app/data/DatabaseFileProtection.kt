package com.zynergylabs.forager.app.data

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileProtectionCompleteUntilFirstUserAuthentication
import platform.Foundation.NSFileProtectionKey
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey

/**
 * Every file in the database's own folder now: the database, SQLite's `-wal`, `-shm` and `-journal` when they exist, Room's
 * `.lck`, and anything else put there (the owner, RECORD -295: the database in its own folder). Not a fixed list of names
 * (the review's B1). Throws when the folder cannot be listed (the re-review's SF1), so [ForagerRepositories.open] fails.
 */
internal fun filesInDatabaseFolder(databasePath: String, listFolder: (folder: String) -> List<String>? = ::namesInFolder): List<String> {
    val folder = databasePath.substringBeforeLast('/')
    // The re-review's SF1: a listing Foundation cannot give is a failure, never an empty folder.
    val names = checkNotNull(listFolder(folder)) { "could not list the database folder $folder" }
    return names.sorted().map { "$folder/$it" }
}

/** The names in [folder], or null when Foundation cannot list it. */
@OptIn(ExperimentalForeignApi::class)
internal fun namesInFolder(folder: String): List<String>? =
    NSFileManager.defaultManager.contentsOfDirectoryAtPath(folder, null)?.map { it.toString() }

/**
 * File protection class C, `NSFileProtectionCompleteUntilFirstUserAuthentication`, set explicitly (dispatch
 * 2026-12-04-repositories-ios-build; RECORD -288): readable and writable while the phone is locked after its first unlock,
 * so a recording can keep writing with the screen off. Class A (`Complete`) would stop the writes when the phone locks.
 * On a folder, files created in it later take its class (Apple Platform Security, "Data Protection classes"; not checked
 * on a phone here). Throws with Foundation's error if the attribute cannot be set: never a silent fallback.
 *
 * On the simulator the class cannot be read back (report section 8.3: NSFileManager reports no protection key, and the URL
 * resource value reads class C whatever is set), so what can be checked there is that this call succeeded. It adds [path]
 * to [record] itself, and only after Foundation's call returned success (the review's S2: a caller cannot record a call it
 * did not make).
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal fun setProtectionClassC(path: String, record: MutableSet<String>) {
    memScoped {
        val error = alloc<ObjCObjectVar<NSError?>>()
        val ok = NSFileManager.defaultManager.setAttributes(
            mapOf<Any?, Any?>(NSFileProtectionKey to NSFileProtectionCompleteUntilFirstUserAuthentication),
            ofItemAtPath = path,
            error = error.ptr,
        )
        if (!ok) throw IllegalStateException("could not set file protection on $path: ${error.value?.localizedDescription}")
        record += path
    }
}

/**
 * Excludes [path] from iCloud and device backups (`NSURLIsExcludedFromBackupKey`). The owner, RECORD -288: "Exclude from
 * iCloud backup"; RECORD -289: "That's a privacy feature to not include it in backups"; RECORD -295: "Excluded subfolder
 * (Recommended)". Set on the database's folder before the database is first opened, so every file created in it is covered
 * by the folder's key from the moment it exists (Apple documents the key on a directory as covering its contents; not
 * checkable on the simulator), and on each file at every open as well. Throws with Foundation's error if it cannot be set.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal fun excludeFromBackup(path: String) {
    memScoped {
        val error = alloc<ObjCObjectVar<NSError?>>()
        val ok = NSURL.fileURLWithPath(path).setResourceValue(NSNumber(bool = true), forKey = NSURLIsExcludedFromBackupKey, error = error.ptr)
        if (!ok) throw IllegalStateException("could not exclude $path from backup: ${error.value?.localizedDescription}")
    }
}

/**
 * The calls the holder makes on the database's folder and files. The defaults are the real ones; the simulator tests run
 * the holder with one of them replaced by a call that does nothing (the review's S2), and the gate must refuse the result.
 */
internal class DatabaseFileCalls(
    val protect: (path: String, record: MutableSet<String>) -> Unit = ::setProtectionClassC,
    val excludeFolder: (path: String) -> Unit = ::excludeFromBackup,
    val excludeFile: (path: String) -> Unit = ::excludeFromBackup,
    val listFolder: (folder: String) -> List<String>? = ::namesInFolder,
    /** Asked only after a file's call failed: is the file still there? */
    val exists: (path: String) -> Boolean = ::fileExists,
    val log: (line: String) -> Unit = { println("DATABASE: $it") },
)

/** Whether Foundation's file manager finds anything at [path] now. */
internal fun fileExists(path: String): Boolean = NSFileManager.defaultManager.fileExistsAtPath(path)

/**
 * Sets both on every file in the database's folder now (the companions exist only while the database is open). The
 * protection record is written only by [DatabaseFileCalls.protect].
 *
 * SQLite's `-journal`, `-wal` and `-shm` files come and go, so one listed a moment ago can be gone when its call is made
 * (app run 51904904747: "could not exclude ... from backup: The file "....db-journal" doesn't exist."). A file other than
 * the database whose call fails and which [DatabaseFileCalls.exists] then says is gone is skipped, with one logged line: it
 * cannot be backed up or read, and the folder's own exclusion key and class, set before the database is first opened, cover
 * any file created later (the owner, RECORD -295). Everything else throws as before: a failed call on a file that is still
 * there, any failed call on the database file itself, and a folder that cannot be listed. Never a silent fallback.
 */
internal fun protectDatabaseFiles(databasePath: String, calls: DatabaseFileCalls, protectionSetOn: MutableSet<String>) {
    filesInDatabaseFolder(databasePath, calls.listFolder).forEach { path ->
        val stillThere = madeUnlessGone(databasePath, path, calls, "protection") { calls.protect(path, protectionSetOn) }
        if (stillThere) madeUnlessGone(databasePath, path, calls, "backup exclusion") { calls.excludeFile(path) }
    }
}

/**
 * Makes [call] on [path]. True when it returned; false when it threw and the file, not the database itself, is gone now
 * (asked of the file manager after the failure, never read from the error's text). Any other failure is rethrown unchanged.
 */
private inline fun madeUnlessGone(databasePath: String, path: String, calls: DatabaseFileCalls, what: String, call: () -> Unit): Boolean =
    try {
        call()
        true
    } catch (e: Exception) {
        if (path == databasePath) throw e // PLANT: the skip made unconditional, a file still there is skipped too
        calls.log("skipped the $what call on a file gone since the folder was listed: ${suffixOf(databasePath, path)}")
        false
    }

/** What [path]'s name adds to the database's (`-journal`, `-wal`, `.lck`), or its extension alone: never the name or the folder. */
private fun suffixOf(databasePath: String, path: String): String {
    val name = path.substringAfterLast('/')
    val database = databasePath.substringAfterLast('/')
    return if (name.startsWith(database) && name != database) name.removePrefix(database) else "." + name.substringAfterLast('.', "")
}
