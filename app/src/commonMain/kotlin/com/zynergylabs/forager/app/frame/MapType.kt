package com.zynergylabs.forager.app.frame

import kotlinx.coroutines.flow.StateFlow

// P6b's declarations, as the planner fixed them (2026-12-20), copied here so P6c builds against them; P6b's own file
// replaces this one when it merges.

enum class MapType { TRAIL, TOPO, STREET }

interface MapTypeChoice {
    val chosen: StateFlow<MapType>
    fun choose(type: MapType)
}
