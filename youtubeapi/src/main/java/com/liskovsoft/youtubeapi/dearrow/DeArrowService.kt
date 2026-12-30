package com.liskovsoft.youtubeapi.dearrow

import com.liskovsoft.mediaserviceinterfaces.data.DeArrowData
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import com.liskovsoft.googlecommon.common.helpers.RetrofitHelper
import com.liskovsoft.youtubeapi.dearrow.data.BrandingList

internal object DeArrowService {
    private val mDeArrowApi = RetrofitHelper.create(DeArrowApi::class.java)

    @JvmStatic
    fun getData(videoId: String?): DeArrowData? {
        if (videoId == null) {
            return null
        }

        // A video nobody sent anything for is a 404, whose body still names a frame to show (meetube#828)
        val response = RetrofitHelper.getResponse(mDeArrowApi.getBranding(videoId))
        val branding = response?.body() ?: response?.errorBody()?.string()?.let { parse(it) }

        return branding?.let {
            object : DeArrowData {
                override fun getVideoId(): String {
                    return videoId
                }

                override fun getTitle(): String? {
                    // '>' character is used in some titles to tell the DeArrow formatter which words to leave alone
                    // Example: https://sponsor.ajay.app/api/branding?videoID=dtp6b76pMak
                    // https://github.com/yuliskov/MediaServiceCore/pull/9
                    return it.titles?.firstOrNull { !(it?.original ?: false) }?.title?.replace(">", "")
                }

                override fun getThumbnailUrl(): String? {
                    return thumbnailTime(it)?.let { time -> "${DeArrowApiHelper.THUMBNAIL_URL}?videoID=$videoId&time=$time" }
                }
            }
        }
    }

    private fun parse(body: String): BrandingList? =
        try { Gson().fromJson(body, BrandingList::class.java) } catch (e: JsonSyntaxException) { null }
}

/**
 * The frame DeArrow shows, as its extension picks it: the best rated one (null keeps YouTube's, when that is
 * what people voted for), or with none sent, the random frame it names.
 */
internal fun thumbnailTime(branding: BrandingList): Float? {
    val best = branding.thumbnails?.firstOrNull { it != null && (it.locked == true || (it.votes ?: 0) >= 0) }
    if (best != null) {
        return if (best.original == true) null else best.timestamp
    }
    return branding.randomTime?.let { random -> branding.videoDuration?.let { random * it } }
}
