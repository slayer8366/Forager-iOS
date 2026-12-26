package com.zynergylabs.forager.app.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

/**
 * [protectDatabaseFiles] over a folder that changes under it, with every call a fake (no file is touched). SQLite's
 * `-journal`, `-wal` and `-shm` files come and go: one listed a moment ago can be gone when its call is made (app run
 * 51904904747: "could not exclude ... from backup: The file "store-....db-journal" doesn't exist.", which failed the open).
 *
 * The planner's ruling: a companion file that no longer exists when its call fails is skipped; the folder's own exclusion
 * and protection class (RECORD -295, set before the database is first opened) cover whatever is created later. A failure on
 * a file that is still there, any failure on the database file itself, and a folder that cannot be listed throw as before.
 */
class DatabaseFileProtectionTest {

    /** A folder of names and the calls made on it. A call on a path in [failing] or on a file that is gone throws. */
    private class Folder(vararg names: String) {
        val present = names.map { "$FOLDER/$it" }.toMutableSet()
        val listed = names.toList()
        val made = mutableListOf<String>()
        val asked = mutableListOf<String>()
        val lines = mutableListOf<String>()
        val record = mutableSetOf<String>()
        val failing = mutableSetOf<String>()
        val thrown = mutableListOf<IllegalStateException>()

        /** Run after a successful protect call on the path: a test removes a file here, between its two calls. */
        var afterProtect: (path: String) -> Unit = {}

        private fun call(what: String, path: String) {
            made += "$what ${path.substringAfterLast('/')}"
            if (path in failing || path !in present) {
                throw IllegalStateException("could not $what $path: fake failure").also { thrown += it }
            }
        }

        val calls = DatabaseFileCalls(
            protect = { path, record ->
                call("protect", path)
                record += path
                afterProtect(path)
            },
            excludeFolder = { error("the folder's own call is not made by protectDatabaseFiles") },
            excludeFile = { call("exclude", it) },
            listFolder = { listed },
            exists = { asked += it.substringAfterLast('/'); it in present },
            log = { lines += it },
        )

        fun run() = protectDatabaseFiles(DB, calls, record)
    }

    /** (e) Nothing vanishes, nothing fails: both calls on every file, in the listing's sorted order; all recorded. */
    @Test
    fun everyFileGetsBothCallsInOrderAndIsRecordedWhenNothingFails() {
        val folder = Folder("forager.db-wal", "forager.db", "forager.db.lck", "forager.db-shm")
        folder.run()
        assertEquals(
            listOf(
                "protect forager.db", "exclude forager.db",
                "protect forager.db-shm", "exclude forager.db-shm",
                "protect forager.db-wal", "exclude forager.db-wal",
                "protect forager.db.lck", "exclude forager.db.lck",
            ),
            folder.made,
        )
        assertEquals(setOf(DB, "$DB-shm", "$DB-wal", "$DB.lck"), folder.record)
        assertEquals(emptyList(), folder.asked, "no file is asked after when no call failed")
        assertEquals(emptyList(), folder.lines, "nothing is logged when nothing is skipped")
    }

    /** (b) A companion listed and then gone: its protection call throws, it is skipped, and the files after it are done. */
    @Test
    fun aCompanionGoneBeforeItsProtectionCallIsSkippedAndNotRecorded() {
        val folder = Folder("forager.db", "forager.db-journal", "forager.db-wal")
        folder.present -= "$DB-journal"
        folder.run()
        assertEquals(setOf(DB, "$DB-wal"), folder.record, "the vanished file is not in the record; the others are")
        assertEquals(listOf("forager.db-journal"), folder.asked)
        assertEquals(
            listOf("protect forager.db", "exclude forager.db", "protect forager.db-journal", "protect forager.db-wal", "exclude forager.db-wal"),
            folder.made,
            "no exclusion call on the skipped file; both calls on the file after it",
        )
        assertEquals(1, folder.lines.size, "one line for the skipped file: ${folder.lines}")
        assertEquals(true, folder.lines.single().contains("-journal"), folder.lines.single())
        assertEquals(false, folder.lines.single().contains(FOLDER), "the line names the suffix, not the path: ${folder.lines.single()}")
        assertEquals(false, folder.lines.single().contains("forager.db"), "the line names the suffix, not the file: ${folder.lines.single()}")
    }

    /**
     * (a) A companion gone between its two calls: the protection call succeeded (so the record holds it, written by that
     * call alone), the exclusion call throws, and the file is skipped.
     */
    @Test
    fun aCompanionGoneBeforeItsExclusionCallIsSkipped() {
        val folder = Folder("forager.db", "forager.db-journal", "forager.db-wal")
        folder.afterProtect = { if (it == "$DB-journal") folder.present -= it }
        folder.run()
        assertEquals(listOf("forager.db-journal"), folder.asked)
        assertEquals(
            listOf(
                "protect forager.db", "exclude forager.db",
                "protect forager.db-journal", "exclude forager.db-journal",
                "protect forager.db-wal", "exclude forager.db-wal",
            ),
            folder.made,
        )
        assertEquals(setOf(DB, "$DB-journal", "$DB-wal"), folder.record, "the record is what the protection call wrote, nothing taken out or put in")
        assertEquals(1, folder.lines.size, "one line for the skipped file: ${folder.lines}")
        assertEquals(true, folder.lines.single().contains("-journal"), folder.lines.single())
        assertEquals(false, folder.lines.single().contains(FOLDER), "the line names the suffix, not the path: ${folder.lines.single()}")
    }

    /** (a), with a protection call that never succeeds on the file: gone at the exclusion call, skipped, not in the record. */
    @Test
    fun aCompanionGoneAtBothCallsWithOnlyTheExclusionFailingIsSkippedAndNotRecorded() {
        val folder = Folder("forager.db", "forager.db-journal")
        folder.present -= "$DB-journal"
        val record = mutableSetOf<String>()
        val calls = DatabaseFileCalls(
            protect = { path, set -> if (path != "$DB-journal") set += path },
            excludeFolder = { error("not made here") },
            excludeFile = folder.calls.excludeFile,
            listFolder = folder.calls.listFolder,
            exists = folder.calls.exists,
            log = folder.calls.log,
        )
        protectDatabaseFiles(DB, calls, record)
        assertEquals(setOf(DB), record)
        assertEquals(listOf("forager.db-journal"), folder.asked)
        assertEquals(1, folder.lines.size, "one line for the skipped file: ${folder.lines}")
    }

    /** (c) A companion whose protection call fails while the file is still there: thrown as it was, nothing after it done. */
    @Test
    fun aCompanionStillThereWhoseProtectionCallFailsThrows() {
        val folder = Folder("forager.db", "forager.db-journal", "forager.db-wal")
        folder.failing += "$DB-journal"
        val e = assertFailsWith<IllegalStateException> { folder.run() }
        assertSame(folder.thrown.single(), e, "the call's own exception, unchanged")
        assertEquals("could not protect $DB-journal: fake failure", e.message)
        assertEquals(listOf("protect forager.db", "exclude forager.db", "protect forager.db-journal"), folder.made)
        assertEquals(setOf(DB), folder.record)
        assertEquals(emptyList(), folder.lines, "nothing was skipped")
    }

    /** (c) The same for the exclusion call. */
    @Test
    fun aCompanionStillThereWhoseExclusionCallFailsThrows() {
        val folder = Folder("forager.db", "forager.db-journal", "forager.db-wal")
        val journal = "$DB-journal"
        var protectedOnce = false
        folder.afterProtect = { if (it == journal && !protectedOnce) { protectedOnce = true; folder.failing += journal } }
        val e = assertFailsWith<IllegalStateException> { folder.run() }
        assertSame(folder.thrown.single(), e, "the call's own exception, unchanged")
        assertEquals("could not exclude $journal: fake failure", e.message)
        assertEquals(
            listOf("protect forager.db", "exclude forager.db", "protect forager.db-journal", "exclude forager.db-journal"),
            folder.made,
        )
        assertEquals(emptyList(), folder.lines, "nothing was skipped")
    }

    /** (d) The database file itself is never skipped: its protection call failing throws even when it reads as gone. */
    @Test
    fun theDatabaseFileGoneAtItsProtectionCallThrows() {
        val folder = Folder("forager.db", "forager.db-wal")
        folder.present -= DB
        val e = assertFailsWith<IllegalStateException> { folder.run() }
        assertEquals("could not protect $DB: fake failure", e.message)
        assertEquals(listOf("protect forager.db"), folder.made)
        assertEquals(emptySet(), folder.record)
        assertEquals(emptyList(), folder.lines, "nothing was skipped")
    }

    /** (d) The same for its exclusion call. */
    @Test
    fun theDatabaseFileGoneAtItsExclusionCallThrows() {
        val folder = Folder("forager.db", "forager.db-wal")
        folder.afterProtect = { if (it == DB) folder.present -= it }
        val e = assertFailsWith<IllegalStateException> { folder.run() }
        assertEquals("could not exclude $DB: fake failure", e.message)
        assertEquals(listOf("protect forager.db", "exclude forager.db"), folder.made)
        assertEquals(emptyList(), folder.lines, "nothing was skipped")
    }

    /** A folder that cannot be listed throws as before (the re-review's SF1), whatever the existence check would say. */
    @Test
    fun aFolderThatCannotBeListedThrows() {
        val calls = DatabaseFileCalls(
            protect = { _, _ -> error("no call without a listing") },
            excludeFolder = { error("no call without a listing") },
            excludeFile = { error("no call without a listing") },
            listFolder = { null },
            exists = { false },
            log = { error("nothing to log: $it") },
        )
        val e = assertFailsWith<IllegalStateException> { protectDatabaseFiles(DB, calls, mutableSetOf()) }
        assertEquals("could not list the database folder $FOLDER", e.message)
    }

    private companion object {
        const val FOLDER = "/fake/Database"
        const val DB = "$FOLDER/forager.db"
    }
}
