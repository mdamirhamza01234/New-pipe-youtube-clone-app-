package com.youtubeclone.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/** User ki banayi hui playlist (phone mein hi save hoti hai). */
class Playlist(val name: String, vids: List<VideoItem> = emptyList()) {
    val videos = mutableStateListOf<VideoItem>().apply { addAll(vids) }
}

/** Local storage: history, watch later, likes, subscriptions, settings. Sab phone mein hi rehta hai. */
object Store {
    private lateinit var sp: SharedPreferences

    val history = mutableStateListOf<VideoItem>()
    val watchLater = mutableStateListOf<VideoItem>()
    val liked = mutableStateListOf<VideoItem>()
    val subs = mutableStateListOf<ChannelItem>()
    val playlists = mutableStateListOf<Playlist>()

    /** Adhura dekhe video: url -> (position ms, duration ms) */
    val progress = mutableStateMapOf<String, Pair<Long, Long>>()

    var backgroundPlay by mutableStateOf(true)
        private set
    var pip by mutableStateOf(true)
        private set
    var sponsorBlock by mutableStateOf(true)
        private set
    var autoplay by mutableStateOf(true)
        private set

    fun init(ctx: Context) {
        sp = ctx.getSharedPreferences("store", Context.MODE_PRIVATE)
        history.addAll(loadVideos("history"))
        watchLater.addAll(loadVideos("watch_later"))
        liked.addAll(loadVideos("liked"))
        subs.addAll(loadChannels())
        playlists.addAll(loadPlaylists())
        loadProgress()
        backgroundPlay = sp.getBoolean("bg", true)
        pip = sp.getBoolean("pip", true)
        sponsorBlock = sp.getBoolean("sponsor", true)
        autoplay = sp.getBoolean("autoplay", true)
    }

    // ---------- settings ----------
    fun updateBackgroundPlay(v: Boolean) { backgroundPlay = v; sp.edit().putBoolean("bg", v).apply() }
    fun updatePip(v: Boolean) { pip = v; sp.edit().putBoolean("pip", v).apply() }
    fun updateSponsorBlock(v: Boolean) { sponsorBlock = v; sp.edit().putBoolean("sponsor", v).apply() }
    fun updateAutoplay(v: Boolean) { autoplay = v; sp.edit().putBoolean("autoplay", v).apply() }

    // ---------- videos ----------
    fun addHistory(v: VideoItem) {
        history.removeAll { it.url == v.url }
        history.add(0, v)
        while (history.size > 200) history.removeAt(history.lastIndex)
        saveVideos("history", history)
    }

    fun clearHistory() { history.clear(); saveVideos("history", history) }

    fun removeFromHistory(v: VideoItem) { history.removeAll { it.url == v.url }; saveVideos("history", history) }

    fun toggleWatchLater(v: VideoItem) = toggle(watchLater, "watch_later", v)
    fun toggleLike(v: VideoItem) = toggle(liked, "liked", v)

    fun isWatchLater(url: String) = watchLater.any { it.url == url }

    private fun toggle(list: MutableList<VideoItem>, key: String, v: VideoItem) {
        if (!list.removeAll { it.url == v.url }) list.add(0, v)
        saveVideos(key, list)
    }

    // ---------- adhura dekha (resume) ----------
    fun saveProgress(url: String, pos: Long, dur: Long) {
        if (dur <= 60_000 || pos < 0) return
        progress[url] = pos to dur
        if (progress.size > 120) progress.keys.firstOrNull { it != url }?.let { progress.remove(it) }
        val o = JSONObject()
        progress.forEach { (k, v) -> o.put(k, JSONArray().put(v.first).put(v.second)) }
        sp.edit().putString("progress", o.toString()).apply()
    }

    private fun isUnfinished(p: Pair<Long, Long>) = p.first > 10_000 && p.first < p.second * 0.95

    /** Pehle se kitna dekha tha (ms); poora ho gaya ho to 0 se shuru. */
    fun resumeFor(url: String): Long = progress[url]?.takeIf { isUnfinished(it) }?.first?.minus(2000)?.coerceAtLeast(0) ?: 0L

    /** History mein jo video adhure chhode, sabse recent pehle. */
    fun unfinished(): List<VideoItem> = history.filter { v -> progress[v.url]?.let { isUnfinished(it) } == true }

    private fun loadProgress() {
        try {
            val o = JSONObject(sp.getString("progress", "{}"))
            o.keys().forEach { k -> val a = o.getJSONArray(k); progress[k] = a.getLong(0) to a.getLong(1) }
        } catch (e: Exception) { }
    }

    // ---------- playlists ----------
    fun createPlaylist(name: String): Playlist? {
        val n = name.trim()
        if (n.isEmpty()) return null
        playlists.firstOrNull { it.name.equals(n, ignoreCase = true) }?.let { return it }
        val p = Playlist(n)
        playlists.add(0, p)
        savePlaylists()
        return p
    }

    fun deletePlaylist(p: Playlist) { playlists.remove(p); savePlaylists() }

    fun inPlaylist(p: Playlist, url: String) = p.videos.any { it.url == url }

    fun inAnyPlaylist(url: String) = playlists.any { pl -> pl.videos.any { it.url == url } }

    /** Video playlist mein hai to nikalo, nahi hai to jodo. */
    fun togglePlaylistVideo(p: Playlist, v: VideoItem) {
        if (!p.videos.removeAll { it.url == v.url }) p.videos.add(0, v)
        savePlaylists()
    }

    /** Bahar ki playlist ke video apni playlist mein jodo (duplicate nahi). */
    fun addPlaylistVideos(p: Playlist, vids: List<VideoItem>) {
        vids.forEach { v -> if (p.videos.none { it.url == v.url }) p.videos.add(v) }
        savePlaylists()
    }

    private fun savePlaylists() {
        val arr = JSONArray()
        playlists.forEach { pl ->
            val vs = JSONArray()
            pl.videos.forEach { vs.put(it.toJson()) }
            arr.put(JSONObject().put("name", pl.name).put("videos", vs))
        }
        sp.edit().putString("playlists", arr.toString()).apply()
    }

    private fun loadPlaylists(): List<Playlist> = try {
        val arr = JSONArray(sp.getString("playlists", "[]"))
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val vs = o.getJSONArray("videos")
            Playlist(o.getString("name"), (0 until vs.length()).map { VideoItem.fromJson(vs.getJSONObject(it)) })
        }
    } catch (e: Exception) {
        emptyList()
    }

    // ---------- subscriptions ----------
    fun isSubscribed(url: String) = subs.any { it.url == url }

    fun toggleSub(c: ChannelItem) {
        if (c.url.isBlank()) return
        if (!subs.removeAll { it.url == c.url }) subs.add(0, c)
        val arr = JSONArray()
        subs.forEach { arr.put(it.toJson()) }
        sp.edit().putString("subs", arr.toString()).apply()
    }

    // ---------- persistence ----------
    private fun saveVideos(key: String, list: List<VideoItem>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        sp.edit().putString(key, arr.toString()).apply()
    }

    private fun loadVideos(key: String): List<VideoItem> = try {
        val arr = JSONArray(sp.getString(key, "[]"))
        (0 until arr.length()).map { VideoItem.fromJson(arr.getJSONObject(it)) }
    } catch (e: Exception) {
        emptyList()
    }

    private fun loadChannels(): List<ChannelItem> = try {
        val arr = JSONArray(sp.getString("subs", "[]"))
        (0 until arr.length()).map { ChannelItem.fromJson(arr.getJSONObject(it)) }
    } catch (e: Exception) {
        emptyList()
    }
}
