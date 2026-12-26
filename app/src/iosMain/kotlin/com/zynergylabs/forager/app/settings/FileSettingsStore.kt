package com.zynergylabs.forager.app.settings

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.receiveAsFlow
import platform.Foundation.NSLock
import platform.Foundation.NSUserDefaults

/** Where a value in the store came from at this launch: the debug probe's reading (task item 6). */
enum class SettingOrigin { FILE, CARRIED }

/** The store's state as a whole. */
internal enum class StoreMode {
    /** Read from the file (or the file was made); every put is written. */
    FILE,

    /** The file could not be read, or the phone's protected data was not available: values in memory only, file untouched. */
    HELD,
}

/**
 * The settings in one file kept out of backups (seams S1 to S4; RECORD -409 Q7, -411), over [io], with the one-time move out
 * of [old] (the app's `NSUserDefaults` before step 5). Made by [open]; the app has one, `IosSettings`.
 *
 * **What open does, and the rule for each case** (each by test, `FileSettingsStoreTest`, `SettingsCarryOverTest`):
 * 1. *The phone's protected data is not available* (before the first unlock after a restart): nothing is read, written,
 *    carried or removed; the store holds values in memory ([StoreMode.HELD]) and [retry] reads again later. Rule: a read
 *    that might be refused is never taken for an empty store, so the move cannot run on an old store it cannot see.
 * 2. *No file*: the move. Every row of [CARRY_OVER_TABLE] and every end-failed flag is read as its old class read it, the
 *    file is written, read back and compared; only when it reads back equal are the old keys removed, one by one. Rules:
 *    - *killed before the file is complete* (the write is atomic): there is no file, so the next launch moves again from the
 *      old keys, which are all still there;
 *    - *the write fails*: logged; the old keys are kept; the values are held in memory and the next put writes the file;
 *    - *the read-back differs*: logged; the new file is removed and the old keys kept, so the next launch moves again
 *      (unless a put this launch writes the file again, holding the moved values; then case 3 holds from there);
 *    - *killed after the file was written, before or during the removal* (a second launch then finds the file and old
 *      keys): case 3 removes what is left.
 * 3. *The file reads*: its values are the store's. Any old key still in [old] is removed and logged, never read for a value.
 *    Rule: once a file exists, the file wins. This covers a move killed half way (case 2), and values an older build wrote
 *    to the old store after the move (a downgrade and back; the owner, -411: "a phone downgraded to an older test build
 *    starts from defaults").
 * 4. *The file is there and cannot be read* (a read error): logged; held in memory, the file never overwritten; [retry].
 * 5. *The file is read and is not a settings list* (corrupt): Android's rule, the owner's there ("Reset it and say so once
 *    (Recommended)", Android `data/repository/SettingsDataStore.kt:22-28`, `:41-45`): the store starts afresh with no
 *    values, the reset is logged with the file's name and why, a fresh file is written, and [settingsReset] says so once.
 *    The move is not run again (the file existed); old keys left are removed as in case 3.
 * 6. *One value of a type no setting has*, or a getter asked for another type: that value reads as null (its default) and is
 *    logged; nothing is reset (Android's `decodeStoredName`, `SettingsDataStore.kt:54-73`).
 */
internal class FileSettingsStore private constructor(
    private val io: SettingsFileIo,
    private val old: NSUserDefaults,
    private val protectedDataAvailable: () -> Boolean,
    private val checkpoint: (String) -> Unit,
    private val log: (String) -> Unit,
) : SettingsStore {
    private val lock = NSLock()
    private val values = mutableMapOf<String, SettingValue>()
    private val heldKeys = mutableSetOf<String>()
    private val originOf = mutableMapOf<String, SettingOrigin>()

    internal var mode = StoreMode.HELD
        private set

    /** How many values the move carried at this open (0 when there was nothing to move, or no move). */
    var carriedCount = 0
        private set

    private val changed = MutableSharedFlow<String>(extraBufferCapacity = 64, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    override val changes: Flow<String> = changed.asSharedFlow()

    private val resets = Channel<Unit>(Channel.CONFLATED)

    /**
     * Seam S4: the file could not be read as a whole and was started afresh (case 5). Said once: the one collector gets it,
     * however late it starts collecting; a reset not yet collected is not said twice.
     */
    val settingsReset: Flow<Unit> = resets.receiveAsFlow()

    /** Where each key's value came from at this open, for the debug probe. */
    fun origins(): Map<String, SettingOrigin> = locked { originOf.toMap() }

    private inline fun <T> locked(block: () -> T): T {
        lock.lock()
        try {
            return block()
        } finally {
            lock.unlock()
        }
    }

    private fun load() {
        if (!protectedDataAvailable()) {
            log("protected data is not available yet: nothing read, carried or removed; held in memory until it is")
            mode = StoreMode.HELD
            return
        }
        try {
            io.prepareFolder()
        } catch (e: Throwable) {
            log("WARN could not prepare the settings folder ($e): held in memory, nothing carried or removed")
            mode = StoreMode.HELD
            return
        }
        when (val read = io.read()) {
            FileRead.Missing -> carryOver()
            is FileRead.Unreadable -> {
                log("WARN the settings file '$SETTINGS_FILE_NAME' is there and could not be read (${read.error}); held in memory, the file left as it is")
                mode = StoreMode.HELD
            }
            is FileRead.Bytes -> when (val decoded = decodeSettings(read.data)) {
                is DecodedSettings.Read -> {
                    decoded.skipped.forEach { log("WARN the stored '$it' is of no setting's type; read as its default") }
                    decoded.values.forEach { (k, v) -> values[k] = v; originOf[k] = SettingOrigin.FILE }
                    mode = StoreMode.FILE
                    removeLeftovers()
                }
                is DecodedSettings.Corrupt -> {
                    log("WARN The settings file '$SETTINGS_FILE_NAME' could not be read; reset to its defaults. (${decoded.reason})")
                    mode = StoreMode.FILE
                    writeAll("the reset")
                    resets.trySend(Unit)
                    removeLeftovers()
                }
            }
        }
    }

    private fun carryOver() {
        val found = collectOld(old)
        found.notCarried.forEach { log("the old '$it' was read as its default before the move; not carried") }
        found.values.forEach { (k, v) -> values[k] = v; originOf[k] = SettingOrigin.CARRIED }
        val data = try {
            encodeSettings(values)
        } catch (e: Throwable) {
            log("WARN the move could not make the settings file ($e); the old values kept, held in memory")
            mode = StoreMode.FILE
            return
        }
        try {
            io.write(data)
        } catch (e: Throwable) {
            log("WARN the move could not write the settings file ($e); the old values kept; the next change writes it")
            mode = StoreMode.FILE
            return
        }
        checkpoint("written")
        val readBack = io.read()
        val back = (readBack as? FileRead.Bytes)?.let { decodeSettings(it.data) }
        if (back !is DecodedSettings.Read || back.values != values) {
            val why = when {
                back == null -> "read: $readBack"
                back is DecodedSettings.Corrupt -> back.reason
                else -> "differs at ${((back as DecodedSettings.Read).values.keys + values.keys).filter { back.values[it] != values[it] }.sorted()}"
            }
            log("WARN the settings file did not read back as written ($why); removed, the old values kept for the next launch")
            runCatching { io.remove() }.onFailure { log("WARN could not remove the settings file that did not read back ($it)") }
            mode = StoreMode.FILE
            return
        }
        checkpoint("verified")
        mode = StoreMode.FILE
        carriedCount = found.values.size
        found.oldKeys.forEachIndexed { i, key ->
            old.removeObjectForKey(key)
            checkpoint("removed:${i + 1}")
        }
        log("moved ${found.values.size} value(s) out of the old store into $SETTINGS_FILE_NAME; ${found.oldKeys.size} old key(s) removed")
    }

    /** Case 3: the file wins; whatever an old key still holds is removed, never read for a value. */
    private fun removeLeftovers() {
        val left = oldKeysPresent(old)
        if (left.isEmpty()) return
        left.forEach { old.removeObjectForKey(it) }
        log("removed ${left.size} old key(s) left in the old store; the settings file wins")
    }

    /** Writes every value; on failure logs and keeps them in memory (the next put tries again). */
    private fun writeAll(why: String) {
        try {
            io.write(encodeSettings(values))
        } catch (e: Throwable) {
            log("WARN could not write the settings file for $why ($e); held in memory, the next put tries again")
        }
    }

    /**
     * Reads the file again after [StoreMode.HELD] (the phone unlocked, or a read that failed): the file's values, with every
     * change made while held laid over them (they are newer), then written. Does nothing in [StoreMode.FILE].
     */
    fun retry() {
        val heldChanges = locked {
            if (mode != StoreMode.HELD) return
            heldKeys.associateWith { values[it] }
        }
        locked {
            values.clear()
            originOf.clear()
            load()
            if (mode == StoreMode.FILE && heldChanges.isNotEmpty()) {
                heldChanges.forEach { (k, v) -> if (v == null) values.remove(k) else values[k] = v }
                heldKeys.clear()
                writeAll("the changes made while held")
            }
        }
    }

    private fun put(key: String, value: SettingValue?) {
        require(key != SETTINGS_FORMAT_KEY) { "'$SETTINGS_FORMAT_KEY' is the file's own key, not a setting" }
        locked {
            if (value == null) values.remove(key) else values[key] = value
            if (mode == StoreMode.FILE) writeAll("'$key'") else heldKeys += key
        }
        changed.tryEmit(key)
    }

    private inline fun <reified T : SettingValue> get(key: String, type: String): T? {
        val v = locked { values[key] } ?: return null
        if (v is T) return v
        log("WARN the stored '$key' is not $type; read as its default")
        return null
    }

    override fun string(key: String): String? = get<SettingValue.Text>(key, "text")?.value
    override fun putString(key: String, value: String?) = put(key, value?.let { SettingValue.Text(it) })
    override fun boolean(key: String): Boolean? = get<SettingValue.Flag>(key, "a boolean")?.value
    override fun putBoolean(key: String, value: Boolean?) = put(key, value?.let { SettingValue.Flag(it) })
    override fun long(key: String): Long? = get<SettingValue.Whole>(key, "a whole number")?.value
    override fun putLong(key: String, value: Long?) = put(key, value?.let { SettingValue.Whole(it) })
    override fun double(key: String): Double? = get<SettingValue.Real>(key, "a number")?.value
    override fun putDouble(key: String, value: Double?) = put(key, value?.let { SettingValue.Real(it) })

    override fun clear() {
        val keys = locked {
            val keys = values.keys.toList()
            values.clear()
            originOf.clear()
            if (mode == StoreMode.FILE) writeAll("the clear") else heldKeys += keys
            keys
        }
        keys.forEach { changed.tryEmit(it) }
    }

    companion object {
        /**
         * Opens the store over [io] and moves [old]'s values once (the cases above). [checkpoint] is called at the move's
         * steps ("written", "verified", "removed:<n>"); a test throws there to stand for the app being killed.
         */
        internal fun open(
            io: SettingsFileIo,
            old: NSUserDefaults,
            protectedDataAvailable: () -> Boolean,
            log: (String) -> Unit = { println("SETTINGS: $it") },
            checkpoint: (String) -> Unit = {},
        ): FileSettingsStore = FileSettingsStore(io, old, protectedDataAvailable, checkpoint, log).also { it.locked { it.load() } }
    }
}
