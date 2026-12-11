package com.zynergylabs.forager.app.record

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * A Stop whose track end could not be written (review S2; the owner's ruling of 2026-12-10, "Tell me, on both phones", with
 * the Android coder's pre-build details so the phones match):
 *
 * - The screen shows no recording whatever the write did (the controller's part).
 * - The end is tried again at once. If that fails too, the message bar says [RecordWords.END_NOT_SAVED], once for that
 *   track, until dismissed; a later success says nothing and takes that bar down.
 * - It is tried again each time Forager next becomes active ([appBecameActive]). The next launch's sweep ends only tracks
 *   started before its process began, so without this a process that lives on would leave the track open and the message
 *   untrue.
 * - The track is remembered in [flags] until it is ended, so the next launch does not tell W5 ("Recording stopped when
 *   Forager was closed") about a track Forager did not lose that way.
 */
internal class EndRetries(
    private val endAgain: suspend (trackId: String, endedAtEpochMillis: Long) -> Result<Unit>,
    private val flags: OnceFlags,
    private val scope: CoroutineScope,
    private val tell: (MessageItem) -> PostedMessage,
    private val log: (String) -> Unit = { println("RecordScreen: $it") },
) {
    private val lock = Mutex()
    /** Each track whose end is still to be written, with the time of its Stop: the end the retry writes (F4). */
    private val pending = mutableMapOf<String, Long>()

    /** The tracks the bar has been told of: never twice for one track, whatever calls this again. */
    private val told = mutableSetOf<String>()

    /** The bar told for each track, taken down when its end is saved later (the second review's F1). */
    private val bars = mutableMapOf<String, PostedMessage>()

    fun endFailed(trackId: String, stoppedAtEpochMillis: Long, error: Throwable?) {
        log("the end of track '$trackId' was not written ($error); trying again at once")
        flags.set(flagOf(trackId))
        scope.launch {
            val tellNow = lock.withLock {
                // Already being tried again: no second try at once and no second message.
                if (pending.containsKey(trackId)) return@withLock false
                pending[trackId] = stoppedAtEpochMillis
                !tryEnd(trackId) && told.add(trackId)
            }
            // Until dismissed (the planner, 2026-12-10): a failure the walker must not miss, as Android's dismissible notice.
            // Told and kept under the lock, so a save on becoming active cannot run between them and miss the bar.
            if (tellNow) lock.withLock {
                if (trackId in pending) bars[trackId] = tell(MessageItem(RecordWords.END_NOT_SAVED, staysUntilDismissed = true))
            }
        }
    }

    /**
     * A permission halt whose end was not written: kept for the retry when Forager next becomes active, with no try at once
     * and nothing said (the halt's bar has said why), and kept from W5; as Android's halt (`TrackRecordingService.kt:310-315`
     * at Forager `stop-end-route` c5d4fb5c3, `reportFailed(..., tellPerson = false)`).
     */
    fun haltEndFailed(trackId: String, haltedAtEpochMillis: Long) {
        log("the end of halted track '$trackId' was not written; it is tried again when Forager is next active")
        flags.set(flagOf(trackId))
        scope.launch {
            lock.withLock { if (!pending.containsKey(trackId)) pending[trackId] = haltedAtEpochMillis }
        }
    }

    /** Forager became active again: every end still not written is tried again, silently. */
    fun appBecameActive() {
        scope.launch {
            lock.withLock { pending.keys.toList().forEach { tryEnd(it) } }
        }
    }

    /** One try; on success the track is forgotten. Called with [lock] held. */
    private suspend fun tryEnd(trackId: String): Boolean {
        val again = endAgain(trackId, pending.getValue(trackId))
        if (again.isSuccess) {
            pending -= trackId
            flags.clear(flagOf(trackId))
            // Words already up no longer hold: taken down, as Android's `trackEndFailedNoticeWithdrawn`
            // (`TrackRecordingEndFailures.kt:59-61`); a bar already dismissed is left as it is.
            bars.remove(trackId)?.withdraw()
            log("the end of track '$trackId' was written on a later try")
            return true
        }
        log("the end of track '$trackId' was still not written: ${again.exceptionOrNull()}")
        return false
    }

    /** Whether [trackId]'s end failed after a Stop in an earlier process: W5 is not about it. Forgets it once asked. */
    fun endFailedEarlier(trackId: String): Boolean {
        val was = flags.isSet(flagOf(trackId))
        if (was) flags.clear(flagOf(trackId))
        return was
    }

    private fun flagOf(trackId: String) = "record.end-failed.$trackId"
}
