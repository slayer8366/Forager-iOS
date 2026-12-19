package com.zynergylabs.forager.app.journal

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/**
 * The seam between the Journal's Offline maps list (P4) and the area picker and download (P5), fixed by the planner (RECORD
 * -390 follow-up): the part draws [Picker] at its top, as Android's panel draws its picker above "Downloaded Maps"
 * (`AvailabilityOfflineMapsUi.kt:296-315`), and reads its list again on each [downloadsEnded], as Android's ViewModel reads
 * it again when a download ends. P5 implements it; the list never calls into P5 otherwise.
 */
interface OfflineMapsSlots {
    @Composable
    fun Picker(modifier: Modifier)

    val downloadsEnded: Flow<Unit>
}

/** No picker yet (until P5 is wired): nothing drawn, no download ever ends. */
object NoOfflineMapsSlots : OfflineMapsSlots {
    @Composable
    override fun Picker(modifier: Modifier) = Unit

    override val downloadsEnded: Flow<Unit> = emptyFlow()
}
