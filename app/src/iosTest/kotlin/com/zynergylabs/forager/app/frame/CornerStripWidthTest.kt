package com.zynergylabs.forager.app.frame

import kotlin.test.Test
import kotlin.test.assertEquals

/** The landscape corner strip's width (StripReadouts.kt): its readouts' whole need, capped by the room less the L's column. */
class CornerStripWidthTest {
    @Test
    fun asWideAsItsReadoutsNeedWhenThereIsRoom() = assertEquals(300, cornerStripWidthPx(300, 150, 750, 64, 8))

    @Test
    fun neverWiderThanTheRoomLessTheLsColumnAndGap() = assertEquals(678, cornerStripWidthPx(900, 150, 750, 64, 8))

    @Test
    fun neverNarrowerThanTheCoordinatesWhenTheRoomAllows() = assertEquals(200, cornerStripWidthPx(900, 200, 250, 64, 8))

    @Test
    fun theRoomIsTheLastWord() = assertEquals(120, cornerStripWidthPx(900, 200, 120, 64, 8))
}
