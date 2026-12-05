package com.youtubeclone.app.data

import org.json.JSONObject
import org.schabi.newpipe.extractor.Page

data class VideoItem(
    val url: String,
    val title: String,
    val uploader: String = "",
    val uploaderUrl: String = "",
    val uploaderAvatar: String = "",
    val thumb: String = "",
    val duration: Long = 0,
    val views: Long = -1,
    val uploaded: String = "",
    // YouTube Shorts ka duration badge nahi hota, isliye extractor aksar duration = -1 deta hai.
    // Ye flag batata hai ki NewPipeExtractor ne ise Shorts/short-form content pehchana hai.
    val shortFormContent: Boolean = false,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("url", url)
        .put("title", title)
        .put("uploader", uploader)
        .put("uploaderUrl", uploaderUrl)
        .put("uploaderAvatar", uploaderAvatar)
        .put("thumb", thumb)
        .put("duration", duration)
        .put("views", views)
        .put("uploaded", uploaded)
        .put("shortFormContent", shortFormContent)

    companion object {
        fun fromJson(o: JSONObject) = VideoItem(
            url = o.getString("url"),
            title = o.optString("title"),
            uploader = o.optString("uploader"),
            uploaderUrl = o.optString("uploaderUrl"),
            uploaderAvatar = o.optString("uploaderAvatar"),
            thumb = o.optString("thumb"),
            duration = o.optLong("duration"),
            views = o.optLong("views", -1),
            uploaded = o.optString("uploaded"),
            shortFormContent = o.optBoolean("shortFormContent", false),
        )
    }
}

data class ChannelItem(
    val url: String,
    val name: String,
    val avatar: String = "",
    val subs: Long = -1,
    val desc: String = "",
) {
    fun toJson(): JSONObject = JSONObject()
        .put("url", url)
        .put("name", name)
        .put("avatar", avatar)
        .put("subs", subs)
        .put("desc", desc)

    companion object {
        fun fromJson(o: JSONObject) = ChannelItem(
            url = o.getString("url"),
            name = o.optString("name"),
            avatar = o.optString("avatar"),
            subs = o.optLong("subs", -1),
            desc = o.optString("desc"),
        )
    }
}

data class CommentItem(
    val author: String,
    val text: String,
    val likes: String,
    val date: String,
)

sealed interface Entry {
    data class Video(val v: VideoItem) : Entry
    data class Channel(val c: ChannelItem) : Entry
}

class Paged(val items: List<Entry>, val next: Page?)

class ChannelData(val channel: ChannelItem, val banner: String, val videos: List<VideoItem>)

class TabRef(val label: String, val filter: String, val handler: org.schabi.newpipe.extractor.linkhandler.ListLinkHandler)
class ChannelPage(val channel: ChannelItem, val banner: String, val verified: Boolean, val tabs: List<TabRef>)
class PlaylistEntry(val name: String, val url: String, val thumb: String, val count: Long, val uploader: String)

/** Tab ke items: VideoItem ya PlaylistEntry. */
class TabItems(val items: List<Any>, val next: Page?)
