package com.zynergylabs.forager.app.record.ui

import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.domain.model.WaypointDesignation
import com.zynergylabs.forager.app.record.AutoWaypointsSeen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** The UI tests' tag of the waypoint probe: a 1 pt element beside the cluster's pill, under the UI tests' argument only. */
const val WAYPOINTS_PROBE_TAG = "record.waypoints"

/**
 * The UI tests' readout of the recording's automatic waypoints (step 6 piece (a1); under the UI tests' argument only), kept
 * for the process so it can be read after the Stop, when the card and its probe are gone: the last Start and End saved
 * (id and name), the origin the recording's track row points at as last read back from the database, and the origin the
 * last way back was worked out to. One text, changed atomically, so a test reads every field from one snapshot.
 */
class RecordWaypointsProbe : AutoWaypointsSeen {
    private data class Seen(
        val start: Waypoint? = null,
        val end: Waypoint? = null,
        val pointer: String? = null,
        val wayBackOrigin: String? = null,
    )

    private val seen = MutableStateFlow(Seen())
    private val out = MutableStateFlow(textOf(Seen()))
    val text: StateFlow<String> get() = out

    override fun saved(waypoint: Waypoint) = change {
        when (waypoint.designation) {
            WaypointDesignation.ORIGIN -> it.copy(start = waypoint)
            WaypointDesignation.END -> it.copy(end = waypoint)
            null -> it
        }
    }

    override fun pointer(trackId: String, originWaypointId: String?) = change { it.copy(pointer = originWaypointId) }

    override fun wayBackOrigin(trackId: String, originId: String?) = change { it.copy(wayBackOrigin = originId) }

    private fun change(f: (Seen) -> Seen) {
        seen.update(f)
        out.value = textOf(seen.value)
    }

    private fun textOf(s: Seen): String = waypointsProbeText(
        start = s.start?.let { "${it.id}|${it.name}|${it.trackId}" },
        end = s.end?.let { "${it.id}|${it.name}|${it.trackId}" },
        pointer = s.pointer,
        wayBackOrigin = s.wayBackOrigin,
    )
}

/** The probe's text: "start=<id>|<name>|<track>;end=…;pointer=<id>;wayBackOrigin=<id>", "none" for each one unknown. */
fun waypointsProbeText(start: String?, end: String?, pointer: String?, wayBackOrigin: String?): String =
    "start=${start ?: "none"};end=${end ?: "none"};pointer=${pointer ?: "none"};wayBackOrigin=${wayBackOrigin ?: "none"}"
