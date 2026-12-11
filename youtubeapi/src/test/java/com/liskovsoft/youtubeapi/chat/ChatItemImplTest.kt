package com.liskovsoft.youtubeapi.chat

import com.google.gson.Gson
import com.liskovsoft.mediaserviceinterfaces.data.ChatItem
import com.liskovsoft.youtubeapi.chat.gen.LiveChatAction
import com.liskovsoft.youtubeapi.chat.impl.ChatItemImpl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The kinds of message the web client sends, cut down from real answers (2026-12-11). */
class ChatItemImplTest {
    private fun item(json: String) = ChatItemImpl(Gson().fromJson(json, LiveChatAction::class.java))

    @Test fun superChat() {
        val i = item("""{"addChatItemAction":{"item":{"liveChatPaidMessageRenderer":{"id":"a","authorName":{"simpleText":"@x"},
            "purchaseAmountText":{"simpleText":"${'$'}5.00"},"message":{"runs":[{"text":"hi "},{"emoji":{"emojiId":"U/1","isCustomEmoji":true,
            "shortcuts":[":wave:"],"image":{"thumbnails":[{"url":"https://e/1"}]}}}]},"headerBackgroundColor":4278239141,"bodyBackgroundColor":4280150454,"bodyTextColor":4278190080}}}}""")
        assertEquals(ChatItem.TYPE_PAID, i.type)
        assertEquals("${'$'}5.00", i.amount)
        assertEquals("hi :wave:", i.message)
        assertEquals("https://e/1", i.emojis[":wave:"])
        assertEquals(0xFF1DE9B6.toInt(), i.bodyColor)
    }

    @Test fun gift() {
        val i = item("""{"addChatItemAction":{"item":{"giftMessageViewModel":{"id":"g","text":{"content":"sent Vice City heart"},"authorName":{"content":"@x "},
            "authorAvatar":{"avatarViewModel":{"image":{"sources":[{"url":"https://a/1"}]}}},"giftImage":{"sources":[{"url":"//www.gstatic.com/h.png"}]}}}}}""")
        assertEquals(ChatItem.TYPE_GIFT, i.type)
        assertEquals("@x", i.authorName)
        assertEquals("sent Vice City heart", i.message)
        assertEquals("https://www.gstatic.com/h.png", i.image)
        assertEquals("https://a/1", i.authorPhoto)
    }

    @Test fun pinnedByTheOwner() {
        val i = item("""{"addBannerToLiveChatCommand":{"bannerRenderer":{"liveChatBannerRenderer":{"actionId":"pin","contents":{"liveChatTextMessageRenderer":{"id":"m",
            "message":{"runs":[{"text":"hello"}]},"authorBadges":[{"liveChatAuthorBadgeRenderer":{"icon":{"iconType":"VERIFIED"}}},{"liveChatAuthorBadgeRenderer":{"icon":{"iconType":"OWNER"}}}]}}}}}}""")
        assertEquals(ChatItem.TYPE_PINNED, i.type)
        assertEquals("pin", i.id)
        assertEquals(ChatItem.ROLE_OWNER, i.authorRole)
        assertTrue(i.isAuthorVerified)
        assertEquals("pin", item("""{"removeBannerForLiveChatCommand":{"targetActionId":"pin"}}""").id)
        // A chat summary banner is no pin.
        assertNull(item("""{"addBannerToLiveChatCommand":{"bannerRenderer":{"liveChatBannerRenderer":{"actionId":"s","contents":{"liveChatBannerChatSummaryRenderer":{}}}}}}""").id)
    }

    @Test fun ticker() {
        val i = item("""{"addLiveChatTickerItemAction":{"item":{"liveChatTickerPaidMessageItemRenderer":{"id":"t","startBackgroundColor":4280150454,"endBackgroundColor":4278239141,"durationSec":120,
            "showItemEndpoint":{"showLiveChatItemEndpoint":{"renderer":{"liveChatPaidMessageRenderer":{"id":"t","authorName":{"simpleText":"@x"}}}}}}}}}""")
        assertEquals(ChatItem.TYPE_TICKER, i.type)
        assertEquals("t", i.id)
        assertEquals("@x", i.authorName)
        assertEquals(120, i.durationSec)
    }

    @Test fun memberAndGiftedMemberships() {
        val i = item("""{"addChatItemAction":{"item":{"liveChatMembershipItemRenderer":{"id":"m","headerSubtext":{"runs":[{"text":"Welcome to "},{"text":"X"}]},
            "authorBadges":[{"liveChatAuthorBadgeRenderer":{"customThumbnail":{"thumbnails":[{"url":"https://b/1"}]}}}]}}}}""")
        assertEquals(ChatItem.TYPE_MEMBER, i.type)
        assertEquals("Welcome to X", i.header)
        assertEquals(ChatItem.ROLE_MEMBER, i.authorRole)
        val g = item("""{"addChatItemAction":{"item":{"liveChatSponsorshipsGiftPurchaseAnnouncementRenderer":{"id":"p","header":{"liveChatSponsorshipsHeaderRenderer":{
            "authorName":{"simpleText":"@x"},"primaryText":{"runs":[{"text":"Gifted 5"}]}}}}}}}""")
        assertEquals("Gifted 5", g.header)
        assertEquals("@x", g.authorName)
    }

    @Test fun placeholdersAndRemovalsAreNothing() {
        assertNull(item("""{"addChatItemAction":{"item":{"liveChatPlaceholderItemRenderer":{"id":"z"}}}}""").id)
        assertNull(item("""{"removeChatItemAction":{"targetItemId":"z"}}""").id)
    }
}
