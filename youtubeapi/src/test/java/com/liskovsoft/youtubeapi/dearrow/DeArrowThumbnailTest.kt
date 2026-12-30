package com.liskovsoft.youtubeapi.dearrow

import com.google.gson.Gson
import com.liskovsoft.youtubeapi.dearrow.data.BrandingList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Which frame DeArrow's answer means (meetube#828). */
class DeArrowThumbnailTest {
    private fun time(json: String) = thumbnailTime(Gson().fromJson(json, BrandingList::class.java))

    @Test
    fun theBestRatedFrame() {
        assertEquals(17.5f, time("""{"thumbnails":[{"timestamp":17.5,"original":false,"votes":0,"locked":false}],"randomTime":0.5,"videoDuration":100}"""))
    }

    @Test
    fun theOriginalVotedForStays() {
        assertNull(time("""{"thumbnails":[{"timestamp":null,"original":true,"votes":3},{"timestamp":0,"original":false,"votes":0}],"randomTime":0.5,"videoDuration":100}"""))
    }

    @Test
    fun noneSentOrVotedDownIsTheRandomFrame() {
        assertEquals(50f, time("""{"thumbnails":[],"randomTime":0.5,"videoDuration":100}"""))
        assertEquals(50f, time("""{"thumbnails":[{"timestamp":3,"original":false,"votes":-1,"locked":false}],"randomTime":0.5,"videoDuration":100}"""))
    }

    @Test
    fun anUnknownLengthKeepsTheOriginal() {
        assertNull(time("""{"thumbnails":[],"randomTime":0.5,"videoDuration":null}"""))
    }
}
