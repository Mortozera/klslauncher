package com.irvingguerra.litedash

import org.junit.Assert.assertEquals
import org.junit.Test

class GarageShowroomTest {
    @Test fun cameraPresetsStayWithinOneTurn() {
        assertEquals(.25f, GarageView.FRONT.turn, 0f)
        assertEquals(.50f, GarageView.SIDE.turn, 0f)
        assertEquals(.75f, GarageView.REAR.turn, 0f)
        assertEquals(.375f, GarageView.THREE_QUARTER.turn, 0f)
        for (view in GarageView.entries) {
            check(view.turn >= 0f && view.turn < 1f)
        }
    }
}
