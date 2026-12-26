package com.zynergylabs.forager.app.waypoint

import platform.Foundation.NSUUID

/**
 * A new waypoint's id in Android's form, a lowercase UUID (`UUID.randomUUID().toString()`, Forager pre-main 88cea1aa5,
 * `app/src/main/java/com/zynergylabs/forager/app/domain/CreateWaypointUseCase.kt:15`; the planner's Q1 of step 6): the
 * backup carries waypoints by id (`data/backup/JournalTables.kt:43`), so an iPhone's row reads as Android's. The iPhone's
 * track ids are not changed here (`im/recording/IosRecording.kt:69`, uppercase; owed to the backup step).
 */
fun newWaypointId(): String = NSUUID().UUIDString.lowercase()
