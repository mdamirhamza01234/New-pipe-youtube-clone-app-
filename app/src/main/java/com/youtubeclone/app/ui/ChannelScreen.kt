@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.youtubeclone.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youtubeclone.app.data.ChannelPage
import com.youtubeclone.app.data.PlaylistEntry
import com.youtubeclone.app.data.Repo
import com.youtubeclone.app.data.Store
import com.youtubeclone.app.data.TabRef
import com.youtubeclone.app.data.VideoItem
import com.youtubeclone.app.player.PlayerController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.Page

/** Ek tab (Videos / Shorts / ...) ka loaded data. */
class TabState {
    val items = mutableStateListOf<Any>()
    var next by mutableStateOf<Page?>(null)
    var loading by mutableStateOf(false)
    var loaded by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
}

private suspend fun loadTab(st: TabState, t: TabRef) {
    if (st.loading || (st.loaded && st.next == null)) return
    st.loading = true
    st.error = null
    try {
        val r = withContext(Dispatchers.IO) {
            if (!st.loaded) Repo.channelTab(t) else st.next?.let { Repo.channelTabMore(t, it) }
        }
        if (r != null) {
            st.items.addAll(r.items.filter { n ->
                when (n) {
                    is VideoItem -> st.items.none { it is VideoItem && it.url == n.url }
                    is PlaylistEntry -> st.items.none { it is PlaylistEntry && it.url == n.url }
                    else -> true
                }
            })
            st.next = r.next
        }
        st.loaded = true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        st.error = e.message ?: "Load nahi hua"
        st.loaded = true
    } finally {
        st.loading = false
    }
}

@Composable
fun ChannelScreen(url: String, nav: Nav) {
    var retry by remember { mutableIntStateOf(0) }
    val state by rememberLoad(url to retry) { Repo.channelPage(url) }

    Column(Modifier.fillMaxSize()) {
        val title = (state as? UiState.Data)?.value?.channel?.name ?: ""
        SubTopBar(title, onBack = { nav.pop() })

        when (val s = state) {
            UiState.Loading -> LoadingView()
            is UiState.Error -> ErrorView(s.msg) { retry++ }
            is UiState.Data -> ChannelContent(s.value, nav)
        }
    }
}

@Composable
private fun ChannelContent(d: ChannelPage, nav: Nav) {
    val cs = MaterialTheme.colorScheme
    val c = d.channel
    var expanded by remember { mutableStateOf(false) }
    var sel by remember { mutableIntStateOf(0) } // 0 = Home
    var savePl by remember { mutableStateOf<PlaylistEntry?>(null) }
    savePl?.let { SaveWebPlaylistDialog(it) { savePl = null } }
    val labels = listOf("Home") + d.tabs.map { it.label }
    val states = remember(d) { d.tabs.associateWith { TabState() } }

    // Home ke liye Videos / Shorts / Playlists, warna chuna hua tab
    LaunchedEffect(sel) {
        if (sel == 0) {
            for (t in d.tabs) if (t.label in listOf("Videos", "Shorts", "Playlists")) loadTab(states.getValue(t), t)
        } else {
            val t = d.tabs[sel - 1]
            loadTab(states.getValue(t), t)
        }
    }

    LazyColumn(Modifier.fillMaxSize()) {
        if (d.banner.isNotEmpty()) {
            item {
                Thumb(
                    d.banner,
                    Modifier.padding(horizontal = 12.dp).fillMaxWidth().aspectRatio(16f / 3.2f).clip(RoundedCornerShape(8.dp)),
                )
            }
        }
        item {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(c.avatar, c.name, 84.dp)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(c.name, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                            if (d.verified) Icon(Icons.Filled.Verified, "Verified", Modifier.padding(start = 6.dp), tint = cs.onSurfaceVariant)
                        }
                        val sub = formatSubs(c.subs)
                        if (sub.isNotEmpty()) Text(sub, fontSize = 14.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
                    }
                }
                if (c.desc.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        c.desc,
                        fontSize = 14.sp,
                        color = cs.onSurfaceVariant,
                        maxLines = if (expanded) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { expanded = !expanded },
                    )
                    if (!expanded) Text("...more", fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.clickable { expanded = true })
                }
                Spacer(Modifier.height(14.dp))
                SubscribeButton(Store.isSubscribed(c.url)) { Store.toggleSub(c) }
            }
        }
        item {
            ScrollableTabRow(
                selectedTabIndex = sel,
                edgePadding = 8.dp,
                containerColor = Color.Transparent,
                contentColor = cs.onBackground,
            ) {
                labels.forEachIndexed { i, l ->
                    Tab(selected = sel == i, onClick = { sel = i }, text = { Text(l, fontSize = 15.sp, fontWeight = FontWeight.Medium) })
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        if (sel == 0) {
            homeSections(d, states, nav, { savePl = it }) { sel = it }
        } else {
            val t = d.tabs[sel - 1]
            tabBody(t, states.getValue(t), nav) { savePl = it }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.homeSections(
    d: ChannelPage,
    states: Map<TabRef, TabState>,
    nav: Nav,
    onHold: (PlaylistEntry) -> Unit,
    goTab: (Int) -> Unit,
) {
    fun st(label: String) = d.tabs.firstOrNull { it.label == label }?.let { it to states.getValue(it) }
    val v = st("Videos")
    val sh = st("Shorts")
    val pl = st("Playlists")
    val anyLoading = listOfNotNull(v, sh, pl).any { !it.second.loaded }

    v?.second?.items?.filterIsInstance<VideoItem>()?.takeIf { it.isNotEmpty() }?.let { vids ->
        item {
            SectionTitle("Latest videos") { goTab(d.tabs.indexOf(v.first) + 1) }
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
                items(vids.take(10)) { x ->
                    Column(Modifier.width(280.dp).clickable { PlayerController.open(x.url) }) {
                        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(12.dp))) {
                            Thumb(x.thumb, Modifier.fillMaxSize())
                            DurationBadge(x.duration, Modifier.align(Alignment.BottomEnd).padding(6.dp))
                        }
                        Text(x.title, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
                        Text(meta(x), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
    sh?.second?.items?.filterIsInstance<VideoItem>()?.takeIf { it.isNotEmpty() }?.let { vids ->
        item {
            SectionTitle("Shorts") { goTab(d.tabs.indexOf(sh.first) + 1) }
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                items(vids.take(10)) { x ->
                    Column(Modifier.width(130.dp).clickable { nav.push(Screen.ChannelShorts(vids, vids.indexOf(x))) }) {
                        Thumb(x.thumb, Modifier.fillMaxWidth().aspectRatio(9f / 16f).clip(RoundedCornerShape(10.dp)))
                        Text(x.title, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
    }
    pl?.second?.items?.filterIsInstance<PlaylistEntry>()?.takeIf { it.isNotEmpty() }?.let { lists ->
        item {
            SectionTitle("Playlists") { goTab(d.tabs.indexOf(pl.first) + 1) }
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
                items(lists.take(10)) { x ->
                    Column(Modifier.width(200.dp).combinedClickable(onClick = { nav.push(Screen.WebPlaylist(x.url, x.name)) }, onLongClick = { onHold(x) })) {
                        PlaylistThumb(x, Modifier.fillMaxWidth())
                        Text(x.name, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                        if (x.count >= 0) Text("${x.count} videos", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
    if (anyLoading) item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
}

/** Playlist jaisa thumbnail: upar stack patti + neeche-right "playlist, N videos" badge. */
@Composable
private fun PlaylistThumb(x: PlaylistEntry, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Column(modifier) {
        Box(Modifier.padding(horizontal = 18.dp).fillMaxWidth().height(4.dp).clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)).background(cs.onSurface.copy(alpha = 0.2f)))
        Box(Modifier.padding(horizontal = 9.dp).fillMaxWidth().height(4.dp).clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)).background(cs.onSurface.copy(alpha = 0.4f)))
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(10.dp))) {
            Thumb(x.thumb, Modifier.fillMaxSize())
            Row(
                Modifier.align(Alignment.BottomEnd).padding(6.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xCC000000)).padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.AutoMirrored.Filled.PlaylistPlay, null, Modifier.size(18.dp), tint = Color.White)
                if (x.count >= 0) Text("${x.count}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 3.dp))
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String, onClick: () -> Unit) {
    Text(
        "$text  ›",
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp),
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
    )
}

private fun androidx.compose.foundation.lazy.LazyListScope.tabBody(t: TabRef, st: TabState, nav: Nav, onHold: (PlaylistEntry) -> Unit) {
    val isShorts = t.label == "Shorts"
    if (isShorts) {
        val vids = st.items.filterIsInstance<VideoItem>()
        items(vids.chunked(3)) { row ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
                row.forEach { x ->
                    Column(Modifier.weight(1f).padding(bottom = 8.dp).clickable { nav.push(Screen.ChannelShorts(vids, vids.indexOf(x))) }) {
                        Thumb(x.thumb, Modifier.fillMaxWidth().aspectRatio(9f / 16f).clip(RoundedCornerShape(10.dp)))
                        Text(x.title, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp, start = 2.dp))
                        if (x.views >= 0) Text(formatViews(x.views), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 2.dp))
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    } else {
        items(st.items.toList()) { it0 ->
            when (it0) {
                is VideoItem -> VideoRow(it0, onClick = { PlayerController.open(it0.url) })
                is PlaylistEntry -> Row(
                    Modifier.fillMaxWidth().combinedClickable(onClick = { nav.push(Screen.WebPlaylist(it0.url, it0.name)) }, onLongClick = { onHold(it0) }).padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    PlaylistThumb(it0, Modifier.width(168.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(it0.name, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        Text("Playlist", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (it0.count >= 0) Text("${it0.count} videos · Dabake rakho = meri playlist mein save", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
    if (st.loaded && st.items.isEmpty()) {
        item {
            Text(
                st.error ?: "Yahan abhi kuch nahi mila",
                Modifier.padding(24.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    // Neeche pahunchte hi agla page apne aap load
    if (!st.loaded || st.next != null) {
        item {
            androidx.compose.runtime.LaunchedEffect(st.items.size, st.loaded) { loadTab(st, t) }
            Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        }
    }
}

@Composable
fun WebPlaylistScreen(url: String, name: String, nav: Nav) {
    var retry by remember { mutableIntStateOf(0) }
    val state by rememberLoad(url to retry) { Repo.webPlaylist(url) }
    Column(Modifier.fillMaxSize()) {
        SubTopBar(name, onBack = { nav.pop() })
        when (val s = state) {
            UiState.Loading -> LoadingView()
            is UiState.Error -> ErrorView(s.msg) { retry++ }
            is UiState.Data -> LazyColumn(Modifier.fillMaxSize()) {
                items(s.value) { v -> VideoRow(v, onClick = { PlayerController.open(v.url) }) }
            }
        }
    }
}

/** Channel ki playlist ko apni playlist mein save karo: pehle naam pucho. */
@Composable
private fun SaveWebPlaylistDialog(x: PlaylistEntry, onDismiss: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var name by remember { mutableStateOf(x.name) }
    var busy by remember { mutableStateOf(false) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Meri playlist mein save karo") },
        text = {
            Column {
                Text("Playlist ka naam likho:", fontSize = 14.sp)
                Spacer(Modifier.height(8.dp))
                androidx.compose.material3.OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, enabled = !busy)
                if (busy) {
                    Spacer(Modifier.height(10.dp))
                    Text("Videos la raha hun...", fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(
                enabled = !busy && name.isNotBlank(),
                onClick = {
                    busy = true
                    scope.launch {
                        try {
                            val vids = withContext(Dispatchers.IO) { Repo.webPlaylist(x.url) }
                            val pl = Store.createPlaylist(name)
                            if (pl != null) Store.addPlaylistVideos(pl, vids)
                            android.widget.Toast.makeText(ctx, "${vids.size} video \"${name.trim()}\" mein save ho gaye", android.widget.Toast.LENGTH_LONG).show()
                            onDismiss()
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            throw e
                        } catch (e: Throwable) {
                            busy = false
                            android.widget.Toast.makeText(ctx, "Save nahi hui, internet check karo", android.widget.Toast.LENGTH_LONG).show()
                        }
                    }
                },
            ) { Text("Save") }
        },
        dismissButton = { androidx.compose.material3.TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )
}
