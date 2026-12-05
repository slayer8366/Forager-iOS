package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.domain.model.ReturnToStartInfo
import kotlin.test.Test
import kotlin.test.assertEquals

/** Test 13: Record's and Return's VoiceOver labels in each state of proposal 2.3's table, in Android's words and form. */
class RecordLabelsTest {

    @Test
    fun recordsLabelFollowsTheRecording() {
        assertEquals("Start recording track", RecordScreenState().recordLabel)
        assertEquals("Stop recording track", RecordScreenState(recordingTrackId = "t").recordLabel)
    }

    @Test
    fun returnsLabelInEachState() {
        assertEquals("Return to vehicle — start recording first", RecordScreenState().returnLabel)
        assertEquals("Recording — waiting for a fix to compute the way back", RecordScreenState(recordingTrackId = "t").returnLabel)
        val info = ReturnToStartInfo(bearingDegrees = 123.0, distanceMeters = 643.7376, elevationDifferenceMeters = 36.576)
        assertEquals("Return: 123° SE · 0.4 mi · +120 ft", RecordScreenState(recordingTrackId = "t", returnToStart = info).returnLabel)
        assertEquals("Stop navigating", RecordScreenState(recordingTrackId = "t", returning = true, returnToStart = info).returnLabel)
        val noHeight = info.copy(distanceMeters = 100.0, elevationDifferenceMeters = null, bearingDegrees = 359.0)
        assertEquals("Return: 359° N · 328 ft · elevation diff. unavailable", RecordScreenState(recordingTrackId = "t", returnToStart = noHeight).returnLabel)
        assertEquals("-33 ft", formatElevationChangeFeet(-10.0))
    }

    @Test
    fun theReturnTakesATapOnlyWhileRecording() {
        assertEquals(false, RecordScreenState().returnEnabled)
        assertEquals(true, RecordScreenState(recordingTrackId = "t").returnEnabled)
    }
}
