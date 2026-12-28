package com.liskovsoft.youtubeapi.chat

import com.google.gson.Gson
import com.liskovsoft.mediaserviceinterfaces.data.ChatItem
import com.liskovsoft.youtubeapi.chat.gen.LiveChatAction
import com.liskovsoft.youtubeapi.chat.impl.ChatItemImpl
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The menu's shape is youtube.com's, as masterchat documents it; the timeout list is a guess at it. */
@RunWith(RobolectricTestRunner::class)
class ChatModerationTest {
    private fun menu(vararg items: String) = ChatModeration.parseMenu(JSONObject(
        """{"liveChatItemContextMenuSupportedRenderers":{"menuRenderer":{"items":[${items.joinToString(",")}]}}}"""))

    private fun service(text: String, icon: String, endpoint: String) =
        """{"menuServiceItemRenderer":{"text":{"runs":[{"text":"$text"}]},"icon":{"iconType":"$icon"},
            "serviceEndpoint":{"commandMetadata":{"webCommandMetadata":{"sendPost":true}},$endpoint}}}"""

    @Test fun aModeratorsMenu() {
        val items = menu(
            service("Report", "FLAG", """"getReportFormEndpoint":{"params":"r"}"""),
            service("Remove", "DELETE", """"moderateLiveChatEndpoint":{"params":"d"}"""),
            service("Hide user on this channel", "REMOVE_CIRCLE", """"moderateLiveChatEndpoint":{"params":"h"}"""),
            service("Add moderator", "ADD_MODERATOR", """"manageLiveChatUserEndpoint":{"params":"m"}"""))
        assertEquals(listOf("Remove", "Hide user on this channel", "Add moderator"), items.map { it.text })
        assertEquals("live_chat/moderate", items[0].choices.single().endpoint)
        assertEquals("d", items[0].choices.single().params)
        assertEquals("live_chat/manage_user", items[2].choices.single().endpoint)
    }

    @Test fun blockAsksWhatYouTubeAsks() {
        val block = menu("""{"menuNavigationItemRenderer":{"text":{"runs":[{"text":"Block"}]},"icon":{"iconType":"BLOCK_USER"},
            "navigationEndpoint":{"confirmDialogEndpoint":{"content":{"confirmDialogRenderer":{"title":{"runs":[{"text":"Block?"}]},
            "dialogMessages":[{"runs":[{"text":"You won't see their messages."}]}],"confirmButton":{"buttonRenderer":{
            "text":{"runs":[{"text":"BLOCK"}]},"serviceEndpoint":{"moderateLiveChatEndpoint":{"params":"b"}}}}}}}}}}""").single()
        assertEquals("Block", block.text)
        assertEquals("You won't see their messages.", block.question)
        assertEquals("b", block.choices.single().params)
    }

    @Test fun aTimeoutWithLengthsToPick() {
        val timeout = menu("""{"menuServiceItemRenderer":{"text":{"runs":[{"text":"Put user in timeout"}]},"icon":{"iconType":"HOURGLASS"},
            "serviceEndpoint":{"openPopupAction":{"popup":{"options":[
            {"optionRenderer":{"text":{"simpleText":"10 seconds"},"serviceEndpoint":{"moderateLiveChatEndpoint":{"params":"t10"}}}},
            {"optionRenderer":{"text":{"simpleText":"5 minutes"},"serviceEndpoint":{"moderateLiveChatEndpoint":{"params":"t300"}}}}]}}}}}""").single()
        assertEquals(listOf("10 seconds", "5 minutes"), timeout.choices.map { it.text })
        assertEquals(listOf("t10", "t300"), timeout.choices.map { it.params })
    }

    @Test fun anEmptyMenu() = assertTrue(menu().isEmpty())

    @Test fun whatWasTakenDown() {
        val result = ChatModeration.parseResult(JSONObject("""{"success":true,"actions":[
            {"clickTrackingParams":"x","removeChatItemByAuthorAction":{"externalChannelId":"UC1"}},
            {"removeChatItemAction":{"targetItemId":"m1"}},
            {"liveChatAddToToastAction":{"item":{"notificationActionRenderer":{"responseText":{"runs":[{"text":"User hidden"}]}}}}}]}"""))
        assertTrue(result.isDone)
        assertEquals("User hidden", result.message)
        assertEquals(listOf("UC1", null), result.removed.map { it.authorChannelId })
        assertEquals(listOf(null, "m1"), result.removed.map { it.id })
    }

    @Test fun aRefusalIsYouTubesOwnWords() {
        val result = ChatModeration.parseResult(JSONObject("""{"success":false,"errorMessage":{
            "liveChatTextActionsErrorMessageRenderer":{"errorText":{"runs":[{"text":"Not allowed"}]}}}}"""))
        assertFalse(result.isDone)
        assertEquals("Not allowed", result.message)
    }

    @Test fun messagesCarryTheirMenuAndRemovalsTheirTarget() {
        fun item(json: String) = ChatItemImpl(Gson().fromJson(json, LiveChatAction::class.java))
        val text = item("""{"addChatItemAction":{"item":{"liveChatTextMessageRenderer":{"id":"m1","authorExternalChannelId":"UC1",
            "contextMenuEndpoint":{"liveChatItemContextMenuEndpoint":{"params":"p"}}}}}}""")
        assertEquals("p", text.menuParams)
        assertEquals("UC1", text.authorChannelId)
        assertEquals(ChatItem.TYPE_TEXT, text.type)
        val old = item("""{"markChatItemAsDeletedAction":{"targetItemId":"m1"}}""")
        assertEquals(ChatItem.TYPE_REMOVED, old.type)
        assertEquals("m1", old.id)
        assertNull(old.authorChannelId)
    }
}
