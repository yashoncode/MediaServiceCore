package com.liskovsoft.youtubeapi.chat

import com.google.gson.Gson
import com.liskovsoft.mediaserviceinterfaces.data.ChatItem
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.youtubeapi.chat.gen.LiveChatAction
import com.liskovsoft.youtubeapi.chat.impl.ChatItemImpl
import com.liskovsoft.youtubeapi.community.PostCommentsParser
import com.liskovsoft.youtubeapi.web.WebSession
import org.json.JSONObject

/**
 * A live chat message's menu, as youtube.com shows it to the web sign-in: a moderator gets Remove,
 * timeout and Hide user, a viewer Block. The items, their words and what they send are all
 * YouTube's, so nobody is offered what their account can't do. Worker thread only.
 */
object ChatModeration {
    private const val TAG = "ChatModeration"
    /** What a menu item can send, and where to. Report has a form of its own and isn't here. */
    private val ENDPOINTS = mapOf(
        "moderateLiveChatEndpoint" to "live_chat/moderate",
        "manageLiveChatUserEndpoint" to "live_chat/manage_user",
        "liveChatActionEndpoint" to "live_chat/live_chat_action",
    )
    private val LABELS = listOf("text", "title", "label")

    class Choice internal constructor(@JvmField val text: String, internal val endpoint: String, internal val params: String)

    class Item internal constructor(
        @JvmField val text: String,
        /** YouTube's name for it: DELETE, HOURGLASS (timeout), REMOVE_CIRCLE (hide), BLOCK_USER... */
        @JvmField val icon: String,
        /** What YouTube asks first, or empty. */
        @JvmField val question: String,
        /** One, or more to pick from (how long a timeout lasts). */
        @JvmField val choices: List<Choice>,
    )

    class Result internal constructor(
        @JvmField val isDone: Boolean,
        /** YouTube's own words, or empty. */
        @JvmField val message: String,
        /** What it took down, as {@link ChatItem#TYPE_REMOVED}. */
        @JvmField val removed: List<ChatItem>,
    )

    @JvmStatic
    fun open(menuParams: String): List<Item> =
        parseMenu(WebSession.post("live_chat/get_item_context_menu", JSONObject().put("params", menuParams)))

    @JvmStatic
    fun send(choice: Choice): Result =
        parseResult(WebSession.post(choice.endpoint, JSONObject().put("params", choice.params)))

    internal fun parseMenu(answer: JSONObject): List<Item> {
        val items = answer.optJSONObject("liveChatItemContextMenuSupportedRenderers")
            ?.optJSONObject("menuRenderer")?.optJSONArray("items") ?: return emptyList()
        return (0 until items.length()).mapNotNull { i ->
            val item = items.optJSONObject(i) ?: return@mapNotNull null
            val renderer = item.optJSONObject("menuServiceItemRenderer")
                ?: item.optJSONObject("menuNavigationItemRenderer") ?: return@mapNotNull null
            val text = WebSession.text(renderer.opt("text")) ?: return@mapNotNull null
            val icon = renderer.optJSONObject("icon")?.optString("iconType").orEmpty()
            val choices = ArrayList<Choice>()
            collect(renderer, text, choices)
            // The names only, for a report: the rest identifies people.
            Log.d(TAG, "%s sends %s, %s known", icon, (renderer.optJSONObject("serviceEndpoint")
                ?: renderer.optJSONObject("navigationEndpoint"))?.keys()?.asSequence()?.toList(), choices.size)
            if (choices.isEmpty()) return@mapNotNull null
            var question = ""
            PostCommentsParser.walk(renderer) { node ->
                node.optJSONArray("dialogMessages")?.let { lines ->
                    question = (0 until lines.length()).mapNotNull { WebSession.text(lines.opt(it)) }.joinToString("\n\n")
                }
            }
            Item(text, icon, question, choices.distinctBy { it.params })
        }
    }

    /** Every command under [node], each named by the closest text over it. */
    private fun collect(node: Any?, over: String, found: MutableList<Choice>) {
        if (node is org.json.JSONArray) {
            for (i in 0 until node.length()) collect(node.opt(i), over, found)
        }
        if (node !is JSONObject) return
        val name = LABELS.firstNotNullOfOrNull { WebSession.text(node.opt(it)) } ?: over
        for (key in node.keys()) {
            val value = node.opt(key)
            val params = (value as? JSONObject)?.optString("params").orEmpty()
            val endpoint = ENDPOINTS[key]
            if (endpoint != null && params.isNotEmpty()) found.add(Choice(name, endpoint, params))
            else collect(value, name, found)
        }
    }

    internal fun parseResult(answer: JSONObject): Result {
        var error: String? = null
        var notice = ""
        val removed = ArrayList<ChatItem>()
        PostCommentsParser.walk(answer) { node ->
            WebSession.text(node.opt("errorText"))?.let { error = it }
            node.optJSONObject("notificationActionRenderer")?.let { notice = WebSession.text(it.opt("responseText")) ?: notice }
            if (node.keys().asSequence().any { it.endsWith("Action") }) {
                val item = ChatItemImpl(Gson().fromJson(node.toString(), LiveChatAction::class.java))
                if (item.type == ChatItem.TYPE_REMOVED) removed.add(item)
            }
        }
        val done = error == null && !answer.has("error") && answer.optBoolean("success", true)
        return Result(done, error ?: notice, removed)
    }
}
