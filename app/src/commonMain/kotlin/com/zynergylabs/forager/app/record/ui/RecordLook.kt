package com.zynergylabs.forager.app.record.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// The record screen's colours and sizes, Android's (Forager pre-main): `MapIconBarAccent.RECORD_*` over `Color.kt`'s
// SignalRed, and `RouteHomeLayers.kt`'s way-back colours and widths. Day and night follow the system, as the frame's do.

/** Record's badge fill: `SignalRedLight` by day, `SignalRed` by night (`MapIconBarAccent.RECORD_LIGHT` / `_DARK`). */
fun recordFill(dark: Boolean) = if (dark) Color(0xFFB33B3B) else Color(0xFFE89A9A)

/** The mark on the filled badge: white by night; by day Android's `SignalRedOnContainerDark`, taken as a dark red here. */
fun recordOnFill(dark: Boolean) = if (dark) Color.White else Color(0xFF5C1111)

/** The red dot on the unfilled badge, and the off-track X (`colorScheme.error`): SignalRed / SignalRedLight. */
fun signalRed(dark: Boolean) = if (dark) Color(0xFFE89A9A) else Color(0xFFB33B3B)

/** The line ahead (`ROUTE_AHEAD_COLOUR_DAY` / `_NIGHT`) and the line passed (`ROUTE_PASSED_COLOUR_*`). */
fun wayBackAhead(dark: Boolean) = if (dark) Color(0xFF4FC3F7) else Color(0xFF0288D1)
fun wayBackPassed(dark: Boolean) = if (dark) Color(0xFF9E9E9E) else Color(0xFF8A8A8A)

val WAY_BACK_AHEAD_WIDTH = 6.dp
val WAY_BACK_PASSED_WIDTH = 5.dp

/** Android's disabled content alpha (Material's 0.38), for Return before a recording. */
const val DISABLED_ALPHA = 0.38f
