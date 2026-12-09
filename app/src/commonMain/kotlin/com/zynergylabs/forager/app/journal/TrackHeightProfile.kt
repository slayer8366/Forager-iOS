package com.zynergylabs.forager.app.journal

import com.zynergylabs.forager.app.domain.GeoDistance
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.trackHeights

/**
 * One track's height profile by Android's rule (`heightProfileOf`, `domain/EntryReport.kt` in Forager's `:app`), for the
 * one track the sheet shows: too few heights (fewer than 10 points with one, or under half the points) says so; otherwise
 * the heights Climb reads (`trackHeights`, shared), against the distance walked.
 */
sealed interface TrackProfile {
    data class TooFewHeights(val pointsWithHeight: Int, val totalPoints: Int) : TrackProfile

    data class Drawn(
        val segments: List<List<ProfileSample>>,
        val lowestMeters: Double,
        val highestMeters: Double,
        val lengthMeters: Double,
    ) : TrackProfile
}

data class ProfileSample(val distanceMeters: Double, val altitudeMeters: Double)

/** Android's `PROVISIONAL_PROFILE_HEIGHT_LIMIT`. */
private const val MIN_POINTS_WITH_HEIGHT = 10
private const val MIN_SHARE_WITH_HEIGHT = 0.5

fun trackProfile(track: Track): TrackProfile {
    val total = track.points.size
    val withHeight = track.points.count { it.altitude != null }
    if (withHeight < MIN_POINTS_WITH_HEIGHT || withHeight < total * MIN_SHARE_WITH_HEIGHT) {
        return TrackProfile.TooFewHeights(withHeight, total)
    }
    val heights = trackHeights(track.points)
    var walked = 0.0
    val samples = mutableListOf<ProfileSample>()
    track.points.forEachIndexed { index, point ->
        if (index > 0) {
            val previous = track.points[index - 1]
            walked += GeoDistance.metersBetween(LatLng(previous.lat, previous.lng), LatLng(point.lat, point.lng))
        }
        heights[index]?.let { samples += ProfileSample(walked, it) }
    }
    if (samples.isEmpty()) return TrackProfile.TooFewHeights(withHeight, total)
    val values = samples.map { it.altitudeMeters }
    return TrackProfile.Drawn(listOf(samples), values.min(), values.max(), walked)
}

/** Android's words (`EntryReportSummary.kt`). */
const val PROFILE_TITLE = "Height"
const val PROFILE_START_LABEL = "Start"
const val PROFILE_TOO_FEW_HEIGHTS_LINE = "No height profile: the phone recorded too few heights on this walk."
