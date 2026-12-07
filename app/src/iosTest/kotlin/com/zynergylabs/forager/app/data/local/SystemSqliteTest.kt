package com.zynergylabs.forager.app.data.local

import androidx.room3.useReaderConnection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.CFunction
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.invoke
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.toKString
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.posix.RTLD_NOW
import platform.posix.dlerror
import platform.posix.dlopen
import platform.posix.dlsym

/**
 * The app's database runs on iOS's own SQLite (RECORD -322, the owner: "Switch to iOS's SQLite"), in the app's own test
 * binary, which links what the app links. The database is opened with the app's builder, [foragerDatabaseBuilder], and the
 * SQLite version and source id Room's connection reports must equal those of `/usr/lib/libsqlite3.dylib` itself (opened by
 * path; `dlsym` on that handle finds the library's own functions, whatever SQLite the binary carries), and must not be
 * androidx's bundled 3.50.1 or MapLibre Native's 3.45.3. Prints a `SQLITE` line.
 */
@OptIn(ExperimentalForeignApi::class)
class SystemSqliteTest {

    @Test
    fun theAppsDatabaseRunsIosOwnSqlite() = runTest {
        val path = NSTemporaryDirectory().trimEnd('/') + "/system-sqlite-test.db"
        listOf("", "-wal", "-shm", "-journal").forEach { NSFileManager.defaultManager.removeItemAtPath(path + it, null) }
        val db = foragerDatabaseBuilder(path).build()
        val (version, sourceId) = try {
            db.useReaderConnection { c ->
                val v = c.usePrepared("SELECT sqlite_version()") { it.step(); it.getText(0) }
                val s = c.usePrepared("SELECT sqlite_source_id()") { it.step(); it.getText(0) }
                v to s
            }
        } finally {
            db.close()
        }
        val (systemVersion, systemSourceId) = systemSqlite()
        println("SQLITE app-builder version=$version source_id=$sourceId; iOS libsqlite3 version=$systemVersion source_id=$systemSourceId")
        assertTrue(!sourceId.startsWith(BUNDLED_PREFIX), "Room runs androidx's bundled SQLite (source id $sourceId), not iOS's")
        assertTrue(!sourceId.startsWith(MAPLIBRE_PREFIX), "Room runs MapLibre Native's SQLite (source id $sourceId), not iOS's")
        assertEquals(systemSourceId, sourceId, "Room's SQLite source id is not iOS's libsqlite3's")
        assertEquals(systemVersion, version, "Room's SQLite version is not iOS's libsqlite3's")
    }

    private fun systemSqlite(): Pair<String, String> {
        val handle = checkNotNull(dlopen("/usr/lib/libsqlite3.dylib", RTLD_NOW)) { "dlopen of iOS's libsqlite3: ${dlerror()?.toKString()}" }
        fun text(name: String): String {
            val f = checkNotNull(dlsym(handle, name)) { "no $name in iOS's libsqlite3" }.reinterpret<CFunction<() -> CPointer<ByteVar>?>>()
            return checkNotNull(f()) { "$name returned null" }.toKString()
        }
        return text("sqlite3_libversion") to text("sqlite3_sourceid")
    }

    private companion object {
        /** The date and time that open androidx's bundled SQLite's source id (3.50.1) and MapLibre Native's (3.45.3). */
        const val BUNDLED_PREFIX = "2025-06-06 14:52:32 "
        const val MAPLIBRE_PREFIX = "2024-04-15 13:34:05 "
    }
}
