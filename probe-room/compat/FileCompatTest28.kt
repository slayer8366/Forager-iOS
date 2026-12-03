package com.zynergylabs.forager.app.data.local

import androidx.room.Room
import androidx.room.useReaderConnection
import androidx.room.useWriterConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest

/**
 * Probe B2, item 4 (dispatch 2026-12-02-room3-probe): a database file written by one Room line and opened by the other,
 * on the JVM with the bundled driver. The same file, with androidx.room imports and ROOM_LINE = "2.8.4", is
 * probe-room/src/jvmTest/.../FileCompatTest.kt on probe/b-schema-room3 with androidx.room3 imports and "3.0.3"; this copy is put into probe B's build at 6590572 by CI. Driven by two environment
 * variables, so CI can chain the two builds: PROBE_COMPAT_WRITE (write a new file there) and PROBE_COMPAT_READ (open the
 * file there with no migrations registered, read it, and add a row). With neither set, it prints that and does nothing.
 */
class FileCompatTest {
    private val roomLine = "2.8.4"

    private fun open(path: String) = Room.databaseBuilder<ForagerDatabase>(name = path, factory = { ForagerDatabaseConstructor.initialize() })
        .setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.Default).build()

    @Test
    fun aFileWrittenByOneRoomLineOpensInTheOther() = runTest {
        val write = System.getenv("PROBE_COMPAT_WRITE")
        val read = System.getenv("PROBE_COMPAT_READ")
        if (write == null && read == null) {
            println("COMPAT Room $roomLine: neither PROBE_COMPAT_WRITE nor PROBE_COMPAT_READ set; nothing done")
            return@runTest
        }
        if (write != null) {
            listOf("", "-wal", "-shm", "-journal").forEach { java.io.File(write + it).delete() }
            val db = open(write)
            db.useWriterConnection { c ->
                c.usePrepared("INSERT INTO `planned_trips` (`id`, `name`, `lat`, `lng`, `date`) VALUES ('w-$roomLine', 'written by Room $roomLine', 1.5, 2.5, NULL)") { it.step() }
            }
            db.close()
            val left = listOf("-wal", "-shm", "-journal").filter { java.io.File(write + it).exists() }
            println("COMPAT Room $roomLine wrote $write; files beside it after close: $left")
        }
        if (read != null) {
            val db = open(read)
            val (version, hash) = db.useReaderConnection { c ->
                c.usePrepared("PRAGMA user_version") { it.step(); it.getLong(0) } to
                    c.usePrepared("SELECT identity_hash FROM room_master_table WHERE id = 42") { it.step(); it.getText(0) }
            }
            db.useWriterConnection { c ->
                c.usePrepared("INSERT INTO `planned_trips` (`id`, `name`, `lat`, `lng`, `date`) VALUES ('r-$roomLine', 'added by Room $roomLine', 3.5, 4.5, NULL)") { it.step() }
            }
            val names = db.useReaderConnection { c ->
                c.usePrepared("SELECT `name` FROM `planned_trips` ORDER BY `id`") { st ->
                    buildList { while (st.step()) add(st.getText(0)) }
                }
            }
            db.close()
            println("COMPAT Room $roomLine opened $read: user_version=$version identity_hash=$hash rows=$names")
            assertEquals(24L, version)
            assertEquals(ANDROID_IDENTITY_HASH_24, hash)
        }
    }
}
