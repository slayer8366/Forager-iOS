package com.zynergylabs.forager.app.waypoint

import com.zynergylabs.forager.app.domain.CurrentTimeProvider
import com.zynergylabs.forager.app.domain.WaypointRepository
import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.domain.model.WaypointDesignation

// Copied word for word from Forager pre-main 88cea1aa5, `app/src/main/java/com/zynergylabs/forager/app/domain/
// CreateWaypointUseCase.kt:7-44` (step 6 piece (a1); an owed move into `:shared`). One change, said here: Android's defaults
// for [currentTime] and [idGenerator] (`SystemCurrentTimeProvider`, `UUID.randomUUID().toString()`) are JVM types and are not
// in `:shared`, so both are passed; the iPhone passes the wall clock and a lowercase UUID, Android's form
// (`im/waypoint/IosWaypointIds.kt`).

/**
 * Creates and persists a new waypoint. [currentTime] and [idGenerator] are injected for the same
 * reason as [StartTrackUseCase]: a test can fix both instead of racing the clock or asserting
 * against a random id.
 */
class CreateWaypointUseCase(
    private val repository: WaypointRepository,
    private val currentTime: CurrentTimeProvider,
    private val idGenerator: () -> String,
) {
    /**
     * [trackId] and [designation] are the navigation HUD's auto-created origin/end waypoints (see
     * [WaypointDesignation]); both default to `null`, which is an ordinary user-dropped waypoint,
     * so every existing caller is unchanged.
     */
    suspend operator fun invoke(
        lat: Double,
        lng: Double,
        altitude: Double?,
        name: String,
        note: String = "",
        trackId: String? = null,
        designation: WaypointDesignation? = null,
    ): Result<Waypoint> {
        val waypoint = Waypoint(
            id = idGenerator(),
            lat = lat,
            lng = lng,
            altitude = altitude,
            name = name,
            note = note,
            createdAtEpochMillis = currentTime.nowEpochMillis(),
            trackId = trackId,
            designation = designation,
        )
        return repository.save(waypoint).map { waypoint }
    }
}
