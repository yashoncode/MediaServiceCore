package com.liskovsoft.youtubeapi.browse.v2

import com.google.gson.Gson
import com.liskovsoft.youtubeapi.browse.v2.gen.BrowseResult
import com.liskovsoft.youtubeapi.browse.v2.gen.getContinuationToken
import com.liskovsoft.youtubeapi.browse.v2.gen.getItems
import com.liskovsoft.youtubeapi.browse.v2.gen.getPlaylistsTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** MEETUBE(meetube#812): a channel's Playlists tab. Shapes as YouTube sent them on 2026-12-30. */
class ChannelPlaylistsTabTest {
    private val playlist = """{"lockupViewModel":{"contentId":"PL1","contentType":"LOCKUP_CONTENT_TYPE_PLAYLIST"}}"""
    private val next = """{"continuationItemRenderer":{"continuationEndpoint":{"continuationCommand":{"token":"two"}}}}"""

    private fun page(params: String) = Gson().fromJson("""{"contents":{"twoColumnBrowseResultsRenderer":{"tabs":[
        {"tabRenderer":{"title":"Other","endpoint":{"browseEndpoint":{"params":"EgZ2aWRlb3PyBgQKAjoA"}}}},
        {"tabRenderer":{"title":"Opened","endpoint":{"browseEndpoint":{"params":"$params"}},
        "content":{"sectionListRenderer":{"contents":[{"itemSectionRenderer":{"contents":[
        {"gridRenderer":{"items":[$playlist,$playlist,$next]}}]}}]}}}}]}}}""", BrowseResult::class.java)

    @Test
    fun thePlaylistsTabLeadsToItsNextPage() {
        val tab = page("EglwbGF5bGlzdHPyBgQKAkIA").getPlaylistsTab()
        assertEquals(2, tab?.getItems()?.count { it?.lockupViewModel != null })
        assertEquals("two", tab?.getContinuationToken())
    }

    @Test
    fun aChannelWithoutPlaylistsAnswersWithItsHome() {
        assertNull(page("EghmZWF0dXJlZPIGBAoCMgA%3D").getPlaylistsTab())
    }
}
