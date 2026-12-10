package com.zynergylabs.forager.app.frame

/**
 * What [readoutsFitBeside] keeps: whether the readouts' labels are drawn, and which readouts are. Android's `ReadoutsFit`
 * (`CompassStripMeasurement.kt`, Forager pre-main c38f2f5e2).
 */
data class ReadoutsFit(val labels: Boolean, val shown: List<Boolean>)

/**
 * Android's rule for the strip's one readout line, copied (`CompassStripMeasurement.kt:91`; RECORD -713 there, the owner:
 * "Drop labels, then values (Recommended)"; the iPhone owner, 2026-12-08: "All three, as Android", "One line in portrait too,
 * as Android"). The coordinates are measured first and stay whole. Then the first arrangement that fits whole is kept: every
 * readout with its label; every readout without labels ("315° NW · 9843 ft · grid ref"); then readouts dropped from the front
 * (facing first, then altitude), still without labels; then none. A readout is never cut and never ends in "…".
 *
 * [labelsPx] is each readout's label with its gap (0 for one that names itself, "Compass unavailable"); [valuesPx] its value.
 * Each readout kept costs one [separatorPx] (the dot and its gaps): one before the coordinates when there are any
 * ([withCoordinates]), else one between readouts. [coordinatesPx] is 0 with no coordinates.
 */
fun readoutsFitBeside(
    availablePx: Int,
    coordinatesPx: Int,
    labelsPx: List<Int>,
    valuesPx: List<Int>,
    separatorPx: Int,
    withCoordinates: Boolean = true,
): ReadoutsFit {
    val n = valuesPx.size
    fun fits(labels: Boolean, dropped: Int): Boolean {
        val kept = (dropped until n)
        val separators = if (withCoordinates) kept.count() else (kept.count() - 1).coerceAtLeast(0)
        val needed = 0L /* PLANT P2: measured without the coordinates */ + separators.toLong() * separatorPx +
            kept.sumOf { valuesPx[it].toLong() + if (labels) labelsPx[it].toLong() else 0L }
        return needed <= availablePx
    }
    if (fits(labels = true, dropped = 0)) return ReadoutsFit(labels = true, shown = List(n) { true })
    for (dropped in 0..n) {
        if (fits(labels = false, dropped = dropped)) return ReadoutsFit(labels = false, shown = List(n) { it >= dropped })
    }
    return ReadoutsFit(labels = false, shown = List(n) { false })
}

/**
 * The landscape corner strip's width (Android's `landscapeStripWidthPx`, `LandscapeChromeWidth.kt`, with no search bar beside
 * it; the planner's call on the cap, 2026-12-08): as wide as its readout line needs whole ([fullNeedPx]), never narrower than
 * the coordinates alone need ([coordinatesOnlyPx], they never drop), and never wider than the room between the safe-area edges
 * ([roomPx]) less the L's column and its gap ([lColumnPx], [gapPx]); the room is the last word.
 */
fun cornerStripWidthPx(fullNeedPx: Int, coordinatesOnlyPx: Int, roomPx: Int, lColumnPx: Int, gapPx: Int): Int {
    val cap = (roomPx - lColumnPx - gapPx).coerceAtLeast(0)
    return minOf(roomPx.coerceAtLeast(0), maxOf(coordinatesOnlyPx, minOf(fullNeedPx, cap)))
}
