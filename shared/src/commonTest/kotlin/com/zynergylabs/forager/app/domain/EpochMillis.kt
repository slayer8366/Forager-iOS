package com.zynergylabs.forager.app.domain

/*
 * The test copies' replacement for java.time (dispatch 2026-12-02-shared-third-piece-build-ios; the owner's choice, RECORD
 * -246: "Plain epoch arithmetic (Recommended)", no new dependency). Proleptic Gregorian, UTC, no leap seconds, which is
 * what java.time's LocalDateTime.toInstant(ZoneOffset.UTC).toEpochMilli() gives. Its own test is EpochMillisTest.
 */

/** Days from 1970-01-01 to a proleptic Gregorian date (H. Hinnant's days_from_civil); negative before 1970. */
internal fun daysFromCivil(year: Int, month: Int, day: Int): Long {
    val y = (if (month <= 2) year - 1 else year).toLong()
    val era = (if (y >= 0) y else y - 399) / 400
    val yoe = y - era * 400
    val mp = (month + 9) % 12
    val doy = (153 * mp + 2) / 5 + day - 1
    val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    return era * 146097 + doe - 719468
}

/** The instant of a UTC date and time, in epoch milliseconds. */
internal fun utcEpochMillis(year: Int, month: Int, day: Int, hour: Int = 0, minute: Int = 0): Long =
    daysFromCivil(year, month, day) * 86_400_000L + hour * 3_600_000L + minute * 60_000L
