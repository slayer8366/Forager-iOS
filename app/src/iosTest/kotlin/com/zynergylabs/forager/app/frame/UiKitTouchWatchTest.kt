package com.zynergylabs.forager.app.frame

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Option A for the lost taps (docs/audits/2026-12-11-lost-tap-ios.md): a passive watcher on the window, test mode only, logs
 * each touch's phases as UIKit gives them and, where a touch ends or is cancelled, the recognisers attached to it (class and
 * state), with the app's active state and whether the down lay in a safe-area inset. The log's text, and that nothing asks for
 * the watcher without the probe.
 */
class UiKitTouchWatchTest {
    // Before and after (the review's M1): another class may have made a probing FrameProcess first.
    @BeforeTest
    fun forgetBefore() = UiKitTouchWatch.resetForTests()

    @AfterTest
    fun forget() = UiKitTouchWatch.resetForTests()

    @Test
    fun aTouchsPhasesAndTheRecognisersAtItsEndAreWritten() {
        val log = UiKitTouchLog(keep = 2)
        log.began(id = 1, x = 58.5, y = 100.0, atMillis = 1_000, active = true, inInset = true)
        log.ended(id = 1, cancelled = true, atMillis = 1_067, recognizers = listOf("CMPGestureRecognizer=cancelled", "_UISystemGestureGateGestureRecognizer=began"))
        assertEquals(
            "#1 58,100/active/inset@1000:cancelled@67ms[CMPGestureRecognizer=cancelled,_UISystemGestureGateGestureRecognizer=began]",
            log.text(),
        )
    }

    @Test
    fun onlyTheLastTouchesAreKept() {
        val log = UiKitTouchLog(keep = 2)
        for (i in 1..3) {
            log.began(id = i.toLong(), x = i * 10.0, y = 5.0, atMillis = 0, active = true, inInset = false)
            log.ended(id = i.toLong(), cancelled = false, atMillis = 50, recognizers = emptyList())
        }
        assertEquals("#2 20,5/active/safe@0:ended@50ms[]|#3 30,5/active/safe@0:ended@50ms[]", log.text(), "the sequence numbers count every touch, kept or not")
    }

    @Test
    fun aTouchThatHasNotEndedSaysSo() {
        val log = UiKitTouchLog(keep = 2)
        log.began(id = 7, x = 1.0, y = 2.0, atMillis = 0, active = false, inInset = false)
        assertEquals("#1 1,2/inactive/safe@0:open", log.text())
    }

    /**
     * The watcher is asked for by test mode only, and test mode runs only when the probe is on (`FrameProcess`). Checked
     * without making a `FrameProcess` (its platform and step 2's screen are process-wide; app 48784050861's Kotlin run saw a
     * record-screen test time out after this class made two).
     */
    @Test
    fun withoutTheProbeTestModeDoesNotRunSoNothingAsksForTheWatcher() {
        assertFalse(frameProbeRequested(listOf(MAP_FRAME_ARGUMENT)), "test mode would run without the probe")
        assertFalse(UiKitTouchWatch.requested)
    }

    @Test
    fun testModeAsksForTheWatcher() {
        assertTrue(frameProbeRequested(listOf(MAP_FRAME_ARGUMENT, "frame-ui-test")), "the probe argument does not turn test mode on in a debug build")
        frameTestMode(listOf("frame-ui-test"), MapScreenState(MemoryClusterPlacementStore(), { 0L }, 0L), MapFrameSlots())
        assertTrue(UiKitTouchWatch.requested, "test mode did not ask for the watcher")
    }

    /** The review: a test's recent taps, not three: twelve kept by default. */
    @Test
    fun twelveTouchesAreKeptByDefault() {
        val log = UiKitTouchLog()
        for (i in 1..14) {
            log.began(id = i.toLong(), x = 1.0, y = 1.0, atMillis = 0, active = true, inInset = false)
            log.ended(id = i.toLong(), cancelled = false, atMillis = 1, recognizers = emptyList())
        }
        val entries = log.text().split("|")
        assertEquals(12, entries.size)
        assertTrue(entries.first().startsWith("#3 ") && entries.last().startsWith("#14 "), log.text())
    }

    /**
     * The next step from the third lost tap (docs/audits/2026-12-11-lost-tap-ios.md, section 7): at a cancel, the Swift side's
     * detail between braces; and the app's and the scene's activation changes, on system uptime, the clock of each touch's
     * down time in its head, so a cancel can be lined up against them (the review: an event and a duration alone could not).
     */
    @Test
    fun aCancelCarriesItsDetailAndTheActivationEventsAreTimed() {
        val log = UiKitTouchLog(keep = 2)
        log.began(id = 1, x = 370.0, y = 547.0, atMillis = 1_000, active = true, inInset = false)
        log.event("scene.willDeactivate", atMillis = 1_150)
        log.ended(id = 1, cancelled = true, atMillis = 1_186, recognizers = listOf("A=failed"), detail = "app=inactive")
        log.event("app.didBecomeActive", atMillis = 1_400)
        assertEquals(
            "#1 370,547/active/safe@1000:cancelled@186ms{app=inactive}[A=failed]" +
                "~scene.willDeactivate@1150,app.didBecomeActive@1400",
            log.text(),
        )
    }

    /** The review's alignment: from the text alone, without knowing the down, the event falls between the down and the cancel. */
    @Test
    fun aCancelCanBeLinedUpAgainstTheEventsFromTheTextAlone() {
        val log = UiKitTouchLog()
        log.began(id = 9, x = 1.0, y = 2.0, atMillis = 52_311, active = true, inInset = false)
        log.event("scene.willDeactivate", atMillis = 52_400)
        log.ended(id = 9, cancelled = true, atMillis = 52_497, recognizers = emptyList())
        log.event("app.didBecomeActive", atMillis = 53_000)
        val text = log.text()
        val touch = Regex("""@(\d+):cancelled@(\d+)ms""").find(text) ?: error("no cancelled touch with a down time: $text")
        val down = touch.groupValues[1].toLong()
        val cancel = down + touch.groupValues[2].toLong()
        val events = Regex("""([a-zA-Z.]+)@(\d+)""").findAll(text.substringAfter("~")).associate { it.groupValues[1] to it.groupValues[2].toLong() }
        assertTrue(events.getValue("scene.willDeactivate") in down..cancel, text)
        assertFalse(events.getValue("app.didBecomeActive") in down..cancel, text)
    }

    @Test
    fun onlyTheLastTwelveEventsAreKept() {
        val log = UiKitTouchLog()
        for (i in 1..14) log.event("e$i", atMillis = i.toLong())
        assertTrue(log.text().startsWith("~e3@3,") && log.text().endsWith(",e14@14"), log.text())
    }
    /**
     * T3 (docs/audits/2026-12-11-lost-tap-ios.md, section 11): each touch's type and major radius at its down, and the system
     * gesture gate's states, each written once where it changed, with its time from the down; in a group after the entry.
     */
    @Test
    fun aTouchCarriesItsTypeRadiusAndTheGatesChangesFromItsDown() {
        val log = UiKitTouchLog()
        log.began(id = 6, x = 67.0, y = 808.0, atMillis = 1_734_928, active = true, inInset = false, touchType = "direct", majorRadius = 20.875)
        log.gate(id = 6, state = "possible", atMillis = 1_734_928)
        log.gate(id = 6, state = "possible", atMillis = 1_734_960)
        log.gate(id = 6, state = "ended", atMillis = 1_735_098)
        log.ended(id = 6, cancelled = true, atMillis = 1_735_102, recognizers = listOf("_UISystemGestureGateGestureRecognizer=ended"), detail = "moves=0")
        assertEquals(
            "#1 67,808/active/safe@1734928:cancelled@174ms{moves=0}[_UISystemGestureGateGestureRecognizer=ended]" +
                "(type=direct,r=20.9,gate=possible@0>ended@170)",
            log.text(),
        )
    }

    @Test
    fun anOpenTouchShowsItsGroupSoFar() {
        val log = UiKitTouchLog()
        log.began(id = 1, x = 1.0, y = 2.0, atMillis = 100, active = true, inInset = false, touchType = "direct", majorRadius = 21.0)
        log.gate(id = 1, state = "absent", atMillis = 100)
        assertEquals("#1 1,2/active/safe@100:open(type=direct,r=21.0,gate=absent@0)", log.text())
    }

    /** A gate change for a touch that is no longer kept, or after its end, is not written. */
    @Test
    fun aGateChangeAfterTheEndOrForAnUnknownTouchIsDropped() {
        val log = UiKitTouchLog()
        log.began(id = 1, x = 1.0, y = 2.0, atMillis = 100, active = true, inInset = false, touchType = "direct", majorRadius = 21.0)
        log.gate(id = 1, state = "possible", atMillis = 100)
        log.ended(id = 1, cancelled = false, atMillis = 166, recognizers = emptyList())
        log.gate(id = 1, state = "failed", atMillis = 170)
        log.gate(id = 2, state = "ended", atMillis = 170)
        assertEquals("#1 1,2/active/safe@100:ended@66ms[](type=direct,r=21.0,gate=possible@0)", log.text())
    }

    /** The per-test summary's counts: every touch of the run, not only the twelve kept; an open touch is neither. */
    @Test
    fun theCountsTakeEveryTouchOfTheRun() {
        val log = UiKitTouchLog(keep = 2)
        for (i in 1..5) {
            log.began(id = i.toLong(), x = 1.0, y = 1.0, atMillis = 0, active = true, inInset = false)
            if (i != 5) log.ended(id = i.toLong(), cancelled = i == 2, atMillis = 66, recognizers = emptyList())
        }
        assertEquals("taps=5,ended=3,cancelled=1", log.counts())
        assertEquals(log.text() + "^taps=5,ended=3,cancelled=1", log.probeText())
    }

    /** A second end for the same touch (UIKit gives one; a fault would give two) is not counted twice. */
    @Test
    fun aTouchIsCountedOnceThoughItEndsTwice() {
        val log = UiKitTouchLog()
        log.began(id = 1, x = 1.0, y = 1.0, atMillis = 0, active = true, inInset = false)
        log.ended(id = 1, cancelled = false, atMillis = 66, recognizers = emptyList())
        log.ended(id = 1, cancelled = true, atMillis = 200, recognizers = emptyList())
        assertEquals("taps=1,ended=1,cancelled=0", log.counts())
    }

    /** Before any touch: the counts alone, so the probe says the watcher is there and saw nothing. */
    @Test
    fun withNoTouchTheProbeTextIsTheCountsAlone() {
        assertEquals("^taps=0,ended=0,cancelled=0", UiKitTouchLog().probeText())
    }
}
