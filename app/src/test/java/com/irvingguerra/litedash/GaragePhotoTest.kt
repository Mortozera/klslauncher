package com.irvingguerra.litedash
import org.junit.Assert.assertEquals
import org.junit.Test
class GaragePhotoTest {
    @Test fun samplesLargePhotos() {
        assertEquals(1, garagePhotoSample(800, 600))
        assertEquals(4, garagePhotoSample(6000, 4000))
    }
    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidDimensions() { garagePhotoSample(-1, 0) }
}
