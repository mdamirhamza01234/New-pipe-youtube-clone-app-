package com.youtubeclone.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.Surface
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youtubeclone.app.data.Repo
import com.youtubeclone.app.data.ShortsLimiter
import com.youtubeclone.app.download.DownloadCenter
import com.youtubeclone.app.data.Store
import com.youtubeclone.app.data.VideoItem
import com.youtubeclone.app.player.PlayerController
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

// ------------------------------------------------------------------ Subscriptions

@Composable
fun SubscriptionsScreen(nav: Nav) {
    val subs = Store.subs.toList()
    val urls = subs.map { it.url }
    var retry by remember { mutableIntStateOf(0) }
    val cs = MaterialTheme.colorScheme

    val state by rememberLoad(urls to retry) {
        coroutineScope {
            val lists = urls.take(15).map { u ->
                async { runCatching { Repo.channel(u).videos.take(6) }.getOrDefault(emptyList()) }
            }.awaitAll()
            // Har channel se baari-baari ek video (round-robin)
            val out = mutableListOf<VideoItem>()
            for (i in 0 until 6) lists.forEach { l -> l.getOrNull(i)?.let { out.add(it) } }
            out.toList()
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, top = 8.dp, bottom = 8.dp)) { YtLogo() }

        if (subs.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Outlined.Subscriptions, null, Modifier.height(56.dp), tint = cs.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Text("Subscriptions khaali hain", fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Kisi channel par Subscribe dabao, uske naye videos yahan dikhenge.",
                    textAlign = TextAlign.Center,
                    color = cs.onSurfaceVariant,
                    fontSize = 13.sp,
                )
            }
            return@Column
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(subs) { c ->
                Column(
                    Modifier.width(64.dp).clickable { nav.openChannel(c.url) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Avatar(c.avatar, c.name, 52.dp)
                    Text(c.name, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        when (val s = state) {
            UiState.Loading -> LoadingView()
            is UiState.Error -> ErrorView(s.msg) { retry++ }
            is UiState.Data -> LazyColumn(Modifier.fillMaxSize()) {
                items(s.value) { v ->
                    VideoCard(
                        v,
                        onClick = { PlayerController.open(v.url) },
                        onChannel = { nav.openChannel(v.uploaderUrl) },
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------------ You / Library

@Composable
fun LibraryScreen(nav: Nav) {
    val cs = MaterialTheme.colorScheme
    var filter by remember { mutableIntStateOf(0) } // 0 = sab, 1 = Downloaded, 2 = Playlists
    var sortAz by remember { mutableStateOf(false) }
    var sortMenu by remember { mutableStateOf(false) }

    class Row2(val title: String, val sub: String, val thumb: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val onClick: () -> Unit, val onDelete: (() -> Unit)? = null)

    val rows = buildList {
        if (filter != 2) {
            add(Row2("Downloads", "${DownloadCenter.items.size} downloads", "", Icons.Outlined.Download, onClick = { nav.push(Screen.Downloads) }))
        }
        if (filter == 0) {
            add(Row2("Liked videos", "Private · ${Store.liked.size} videos", Store.liked.firstOrNull()?.thumb ?: "", Icons.Outlined.ThumbUp, onClick = { nav.push(Screen.VideoList(ListKind.LIKED)) }))
            add(Row2("Watch later", "Private · ${Store.watchLater.size} videos", Store.watchLater.firstOrNull()?.thumb ?: "", Icons.Outlined.WatchLater, onClick = { nav.push(Screen.VideoList(ListKind.WATCH_LATER)) }))
        }
        if (filter != 1) {
            Store.playlists.toList().forEach { pl ->
                add(Row2(pl.name, "Playlist · ${pl.videos.size} videos", pl.videos.firstOrNull()?.thumb ?: "", Icons.Outlined.VideoLibrary,
                    { nav.push(Screen.Playlist(pl.name)) }, { Store.deletePlaylist(pl) }))
            }
        }
    }.let { if (sortAz) it.sortedBy { r -> r.title.lowercase() } else it }

    LazyColumn(Modifier.fillMaxSize()) {
        // Upar: profile chip + search + settings
        item {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(50), color = Color.Transparent, border = androidx.compose.foundation.BorderStroke(1.dp, cs.outline)) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(null, "You", 24.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("You · ${Store.subs.size} subs", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { nav.push(Screen.Search) }) { Icon(Icons.Outlined.Search, "Search") }
                IconButton(onClick = { nav.push(Screen.Settings) }) { Icon(Icons.Outlined.Settings, "Settings") }
            }
        }

        // History (badi cards)
        if (Store.history.isNotEmpty()) {
            item {
                Row(
                    Modifier.fillMaxWidth().clickable { nav.push(Screen.VideoList(ListKind.HISTORY)) }
                        .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("History", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.padding(start = 4.dp))
                }
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(Store.history.take(15)) { v -> HistoryCard(v) }
                }
            }
        }

        // Library heading + chips
        item {
            Text("Library", Modifier.padding(start = 16.dp, top = 28.dp, bottom = 12.dp), fontSize = 22.sp, fontWeight = FontWeight.Bold)
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Box {
                        Surface(onClick = { sortMenu = true }, shape = RoundedCornerShape(10.dp), color = cs.surfaceVariant) {
                            Row(Modifier.padding(start = 16.dp, end = 10.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(if (sortAz) "A-Z" else "Recent", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                Icon(Icons.Filled.KeyboardArrowDown, null)
                            }
                        }
                        DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                            DropdownMenuItem(text = { Text("Recent") }, onClick = { sortAz = false; sortMenu = false })
                            DropdownMenuItem(text = { Text("A-Z") }, onClick = { sortAz = true; sortMenu = false })
                        }
                    }
                }
                item { LibChip("Downloaded", filter == 1) { filter = if (filter == 1) 0 else 1 } }
                item { LibChip("Playlists", filter == 2) { filter = if (filter == 2) 0 else 2 } }
            }
            Spacer(Modifier.height(16.dp))
        }

        items(rows) { r ->
            var menu by remember { mutableStateOf(false) }
            Row(
                Modifier.fillMaxWidth().clickable { r.onClick() }.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                StackedThumb(r.thumb, r.icon, Modifier.width(168.dp))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f).padding(top = 2.dp)) {
                    Text(r.title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(r.sub, fontSize = 14.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                }
                if (r.onDelete != null) {
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreHoriz, "Menu") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text("Playlist delete karo") }, onClick = { menu = false; r.onDelete.invoke() })
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun LibChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) cs.onBackground else cs.surfaceVariant,
        contentColor = if (selected) cs.background else cs.onBackground,
    ) {
        Text(text, Modifier.padding(horizontal = 16.dp, vertical = 9.dp), fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

/** YouTube jaisa thumbnail: upar halki "stack" patti ke saath. */
@Composable
private fun StackedThumb(url: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Column(modifier) {
        Box(
            Modifier.padding(horizontal = 10.dp).fillMaxWidth().height(5.dp)
                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)).background(cs.onSurface.copy(alpha = 0.25f)),
        )
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(10.dp))) {
            Thumb(url, Modifier.fillMaxSize())
            Box(
                Modifier.align(Alignment.BottomEnd).padding(8.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xB3000000)).padding(4.dp),
            ) { Icon(icon, null, Modifier.size(20.dp), tint = Color.White) }
        }
    }
}

@Composable
private fun HistoryCard(v: VideoItem) {
    val cs = MaterialTheme.colorScheme
    var menu by remember { mutableStateOf(false) }
    Column(Modifier.width(270.dp).clickable { PlayerController.open(v.url) }) {
        StackedThumb(v.thumb, Icons.Outlined.PlayArrow, Modifier.fillMaxWidth())
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(v.title, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 21.sp)
                Text(v.uploader, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
            }
            Box {
                IconButton(onClick = { menu = true }, modifier = Modifier.size(32.dp)) { Icon(Icons.Outlined.MoreHoriz, "Menu") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("History se hatao") }, onClick = { menu = false; Store.removeFromHistory(v) })
                    DropdownMenuItem(
                        text = { Text(if (Store.isWatchLater(v.url)) "Watch later se hatao" else "Watch later mein jodo") },
                        onClick = { menu = false; Store.toggleWatchLater(v) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp)
            Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

// ------------------------------------------------------------------ Full list (History / Watch later / Liked)

@Composable
fun VideoListScreen(kind: ListKind, nav: Nav) {
    val list = when (kind) {
        ListKind.HISTORY -> Store.history
        ListKind.WATCH_LATER -> Store.watchLater
        ListKind.LIKED -> Store.liked
    }
    Column(Modifier.fillMaxSize()) {
        SubTopBar(
            kind.title,
            onBack = { nav.pop() },
            actions = {
                if (kind == ListKind.HISTORY && list.isNotEmpty()) {
                    IconButton(onClick = { Store.clearHistory() }) { Icon(Icons.Outlined.Delete, "Clear history") }
                }
            },
        )
        if (list.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Yahan abhi kuch nahi hai", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(list.toList()) { v ->
                    VideoRow(
                        v,
                        onClick = { PlayerController.open(v.url) },
                        trailing = {
                            IconButton(onClick = {
                                when (kind) {
                                    ListKind.HISTORY -> Store.removeFromHistory(v)
                                    ListKind.WATCH_LATER -> Store.toggleWatchLater(v)
                                    ListKind.LIKED -> Store.toggleLike(v)
                                }
                            }) { Icon(Icons.Outlined.Close, "Remove") }
                        },
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------------ Playlist screen

@Composable
fun PlaylistScreen(name: String, nav: Nav) {
    val pl = Store.playlists.firstOrNull { it.name == name }
    Column(Modifier.fillMaxSize()) {
        SubTopBar(
            name,
            onBack = { nav.pop() },
            actions = {
                if (pl != null) {
                    IconButton(onClick = { Store.deletePlaylist(pl); nav.pop() }) { Icon(Icons.Outlined.Delete, "Playlist delete karo") }
                }
            },
        )
        if (pl == null || pl.videos.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Is playlist mein abhi koi video nahi hai", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(pl.videos.toList()) { v ->
                    VideoRow(
                        v,
                        onClick = { PlayerController.open(v.url) },
                        trailing = {
                            IconButton(onClick = { Store.togglePlaylistVideo(pl, v) }) { Icon(Icons.Outlined.Close, "Remove") }
                        },
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------------ Settings

@Composable
fun SettingsScreen(nav: Nav) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize()) {
        SubTopBar("Settings", onBack = { nav.pop() })
        LazyColumn(Modifier.fillMaxSize()) {
        item {
            Column(Modifier.padding(top = 12.dp)) {
                Text("Settings", Modifier.padding(horizontal = 16.dp, vertical = 8.dp), fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                SettingRow("Background play", "Screen band ya app minimize hone par bhi audio chale", Store.backgroundPlay) {
                    Store.updateBackgroundPlay(it)
                }
                SettingRow("Picture-in-picture", "Home dabane par chhoti video window", Store.pip) {
                    Store.updatePip(it)
                }
                SettingRow("SponsorBlock", "Video ke andar ke sponsor / intro / outro hisse apne aap skip", Store.sponsorBlock) {
                    Store.updateSponsorBlock(it)
                }
                SettingRow("Autoplay", "Video khatam hone par agla video apne aap chale", Store.autoplay) {
                    Store.updateAutoplay(it)
                }
                Text(
                    "Shorts aaj: ${ShortsLimiter.todayMs / 60_000} / 120 minute · ek baar mein max 30 minute",
                    Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    fontSize = 12.sp,
                    color = cs.onSurfaceVariant,
                )
            }
        }
        item {
            Text(
                "YouTube Clone · NewPipeExtractor (GPLv3) se bana.\nYeh YouTube ka official app nahi hai.",
                Modifier.padding(16.dp),
                fontSize = 12.sp,
                color = cs.onSurfaceVariant,
            )
        }
        }
    }
}
