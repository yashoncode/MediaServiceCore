package com.liskovsoft.youtubeapi.browse.v2

import com.google.gson.Gson
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** MEETUBE(#701): the chips' own load of Home's first page moved a resumed Home back to its start. */
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class WebHomeResumeTest {
    private class FakeHome : BrowseService2() {
        override fun useWebHome() = true
        override fun <T> webBrowse(body: JSONObject, type: Class<T>): T? {
            val page = when (body.optString("continuation")) {
                "" -> """{"contents":{"twoColumnBrowseResultsRenderer":{"tabs":[{"tabRenderer":{"content":{
                    "richGridRenderer":{"contents":[${items("first", "page2")}]}}}}]}}}"""
                "page9" -> more("ninth", "page10")
                "page10" -> more("tenth", null) // the feed's end
                else -> return null
            }
            return Gson().fromJson(page, type)
        }

        private fun more(id: String, next: String?) =
            """{"onResponseReceivedActions":[{"appendContinuationItemsAction":{"continuationItems":[${items(id, next)}]}}]}"""

        private fun items(id: String, next: String?) = """{"richItemRenderer":{"content":{"videoRenderer":{"videoId":"$id"}}}}""" +
            if (next == null) "" else
                """,{"continuationItemRenderer":{"continuationEndpoint":{"continuationCommand":{"token":"$next"}}}}"""
    }

    @Before
    @After
    fun reset() {
        System.setProperty("javax.net.ssl.trustStoreType", "JKS") // as BrowseService2Test
        BrowseServiceGates.webHomeRefresh = false
        BrowseServiceGates.webHomeNext = null
        BrowseServiceGates.webHomeResume = null
    }

    private fun BrowseService2.homeVideo() = getHome()?.first?.first()?.mediaItems?.first()?.videoId

    private fun BrowseService2.refreshed(): String? {
        BrowseServiceGates.webHomeRefresh = true
        return homeVideo()
    }

    @Test
    fun theChipsLeaveAResumedHomeWhereItIs() {
        BrowseServiceGates.webHomeResume = "page9"
        val home = FakeHome()
        assertEquals("ninth", home.homeVideo())
        home.getHomeChips()
        assertEquals("page10", BrowseServiceGates.webHomeNext)
        assertEquals("tenth", home.refreshed())
        assertEquals("first", home.refreshed()) // never shown before, so new
    }

    @Test
    fun theChipsFirstPageCountsOnceHomeShowsIt() {
        val home = FakeHome()
        home.getHomeChips()
        assertEquals(null, BrowseServiceGates.webHomeNext)
        assertEquals("first", home.homeVideo())
        assertEquals("page2", BrowseServiceGates.webHomeNext)
    }
}
