package com.zynergylabs.forager.app.domain

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sqrt
import kotlin.time.TimeSource

// Common stand-ins for the JVM-only APIs the copied TrackSelfJoinTest uses (dispatch 2026-12-03-shared-leaves-ios;
// docs/audits/2026-12-03-shared-leaves-ios.md, section 1). Test code only. JvmTestStandInsJvmTest (jvmTest) checks
// JdkRandom and jdkToRadians against java.util.Random and Math.toRadians on the JVM.

/**
 * java.util.Random's generator, ported line for line from JDK 21 (the 48-bit linear congruential generator with the
 * multiplier 0x5DEECE66D, nextDouble's 53 bits and nextGaussian's polar method), so a seeded walk is the JVM's walk.
 * nextGaussian's StrictMath.log is [strictLog]: StrictMath.log itself on the JVM (so the JVM's walk is java.util.Random's
 * to the bit; Math.log was measured to differ in the last place), kotlin.math.ln (Apple's libm) on iOS, which may differ
 * from StrictMath.log in the last place; sqrt is correctly rounded on both.
 */
class JdkRandom(seed: Long) {
    private var seed: Long = (seed xor MULTIPLIER) and MASK
    private var nextNextGaussian = 0.0
    private var haveNextNextGaussian = false

    private fun next(bits: Int): Int {
        seed = (seed * MULTIPLIER + ADDEND) and MASK
        return (seed ushr (48 - bits)).toInt()
    }

    fun nextDouble(): Double = ((next(26).toLong() shl 27) + next(27)) * DOUBLE_UNIT

    fun nextGaussian(): Double {
        if (haveNextNextGaussian) {
            haveNextNextGaussian = false
            return nextNextGaussian
        }
        var v1: Double
        var v2: Double
        var s: Double
        do {
            v1 = 2 * nextDouble() - 1
            v2 = 2 * nextDouble() - 1
            s = v1 * v1 + v2 * v2
        } while (s >= 1 || s == 0.0)
        val multiplier = sqrt(-2 * strictLog(s) / s)
        nextNextGaussian = v2 * multiplier
        haveNextNextGaussian = true
        return v1 * multiplier
    }

    private companion object {
        const val MULTIPLIER = 0x5DEECE66DL
        const val ADDEND = 0xBL
        const val MASK = (1L shl 48) - 1
        const val DOUBLE_UNIT = 1.0 / (1L shl 53)
    }
}

/** StrictMath.log where there is one (the JVM); the platform's natural logarithm elsewhere. */
expect fun strictLog(x: Double): Double

/** java.lang.Math.toRadians as JDK 21 computes it: the degrees times the constant DEGREES_TO_RADIANS. */
fun jdkToRadians(degrees: Double): Double = degrees * 0.017453292519943295

/** A monotonic clock in nanoseconds, for System.nanoTime's place: only differences are used, and only printed. */
fun monotonicNanos(): Long = clockOrigin.elapsedNow().inWholeNanoseconds

private val clockOrigin = TimeSource.Monotonic.markNow()

/**
 * String.format's "%.Nf" and "%W.Nf" for the copied test's printed lines only (never asserted): [value] rounded half away
 * from zero to [decimals] places, left-padded with spaces to [width].
 */
fun formatFixed(value: Double, decimals: Int, width: Int = 0): String {
    val scale = 10.0.pow(decimals)
    val scaled = (abs(value) * scale).roundToLong()
    val whole = scaled / scale.toLong()
    val fraction = (scaled % scale.toLong()).toString().padStart(decimals, '0')
    val sign = if (value < 0 && scaled != 0L) "-" else ""
    val text = if (decimals == 0) "$sign$whole" else "$sign$whole.$fraction"
    return text.padStart(width)
}

/**
 * The naive reference Dijkstra's queue in place of java.util.PriorityQueue<Pair<Double, Int>> ordered by the first: a
 * binary min-heap on the distance. The reference returns only the shortest distance and the join count, which do not
 * depend on the order ties are polled in.
 */
class ReferenceMinHeap {
    private val items = ArrayList<Pair<Double, Int>>()

    fun isNotEmpty(): Boolean = items.isNotEmpty()

    operator fun plusAssign(item: Pair<Double, Int>) {
        items += item
        var i = items.size - 1
        while (i > 0) {
            val parent = (i - 1) / 2
            if (items[parent].first <= items[i].first) break
            val t = items[parent]; items[parent] = items[i]; items[i] = t
            i = parent
        }
    }

    fun poll(): Pair<Double, Int> {
        val top = items[0]
        val last = items.removeAt(items.size - 1)
        if (items.isNotEmpty()) {
            items[0] = last
            var i = 0
            while (true) {
                val l = 2 * i + 1
                val r = l + 1
                var m = i
                if (l < items.size && items[l].first < items[m].first) m = l
                if (r < items.size && items[r].first < items[m].first) m = r
                if (m == i) break
                val t = items[m]; items[m] = items[i]; items[i] = t
                i = m
            }
        }
        return top
    }
}
