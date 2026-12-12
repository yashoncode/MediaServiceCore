package com.liskovsoft.youtubeapi.common.models.gen

import com.google.gson.Gson
import com.liskovsoft.youtubeapi.common.models.impl.mediaitem.WrapperMediaItem
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * MEETUBE(paid movies): the TV answer taps a paid movie through a plain watchEndpoint, so only its badge line
 * tells it from a video: the YPC badge ("Try now", "Buy or rent") next to the age rating and nothing else. A
 * fundraiser video wears the same badge but its line goes on with views and age. Shapes trimmed from the
 * signed-in Home / watch-next answers of 2026-12-11 (movie) and next_tv_pivot_2026.09.30.json (fundraiser).
 */
class TileMovieTest {
    private fun tile(command: String, badgeLine: String) = Gson().fromJson("""
        {"tileRenderer": {
            "contentId": "pfUadtYw5nc",
            "contentType": "TILE_CONTENT_TYPE_VIDEO",
            "onSelectCommand": $command,
            "metadata": {"tileMetadataRenderer": {"lines": [
                {"lineRenderer": {"items": [{"lineItemRenderer": {"text": {"simpleText": "Action & adventure"}}}]}},
                {"lineRenderer": {"items": [$badgeLine]}}
            ]}}
        }}
    """.trimIndent(), ItemWrapper::class.java)

    private fun badge(style: String, label: String) =
        """{"lineItemRenderer": {"badge": {"metadataBadgeRenderer": {"style": "$style", "label": "$label"}}}}"""

    private val watch = """{"watchEndpoint": {"videoId": "pfUadtYw5nc"}}"""
    private val browse = """{"browseEndpoint": {"browseId": "FEmovie_detail"}}"""
    private val movieLine = badge("BADGE_STYLE_TYPE_YPC", "Try now") + "," + badge("BADGE_STYLE_TYPE_SIMPLE", "U/A")
    private fun text(text: String) = """{"lineItemRenderer": {"text": {"simpleText": "$text"}}}"""
    private val fundraiserLine = listOf(badge("BADGE_STYLE_TYPE_YPC", "Fundraiser"), badge("BADGE_STYLE_TYPE_SIMPLE", "4K"),
        text("8.1M views"), text("10 months ago")).joinToString(",")

    @Test
    fun movieTilePlayedThroughAWatchEndpointIsAMovie() {
        val item = tile(watch, movieLine)

        assertTrue(item.isMovie())
        assertTrue(WrapperMediaItem(item).isMovie())
    }

    @Test
    fun movieTileOpeningItsPageIsStillAMovie() {
        assertTrue(tile(browse, movieLine).isMovie())
    }

    @Test
    fun fundraiserVideoIsNot() {
        assertFalse(tile(watch, fundraiserLine).isMovie())
    }

    @Test
    fun videoWithoutTheBadgeIsNot() {
        assertFalse(tile(watch, badge("BADGE_STYLE_TYPE_SIMPLE", "4K")).isMovie())
    }
}
