package com.youtubeclone.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youtubeclone.app.data.bestUrl
import com.youtubeclone.app.player.PlayerController

@Composable
fun AppRoot() {
    val nav = remember { Nav() }
    val cs = MaterialTheme.colorScheme
    val homeList = rememberLazyListState()

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    // Back: pehle screen se wapas, phir kisi bhi tab se Home par
    BackHandler(enabled = nav.stack.isNotEmpty() && !PlayerController.expanded) { nav.pop() }
    BackHandler(enabled = nav.stack.isEmpty() && nav.tab != 0 && !PlayerController.expanded) { nav.tab = 0 }

    val onShorts = nav.stack.isEmpty() && nav.tab == 1

    var splash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(900)
        splash = false
    }

    // App khulte hi chup-chaap GitHub par naya build check karo
    LaunchedEffect(Unit) { com.youtubeclone.app.update.UpdateChecker.check() }

    Surface(Modifier.fillMaxSize(), color = cs.background, contentColor = cs.onBackground) {
        Box(Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = cs.background,
                contentColor = cs.onBackground,
                bottomBar = {
                    Column {
                        if (PlayerController.url != null && !PlayerController.expanded && !onShorts) {
                            MiniPlayer(
                                if (nav.stack.isEmpty()) Modifier else Modifier.navigationBarsPadding(),
                            )
                        }
                        if (nav.stack.isEmpty()) BottomBar(nav)
                    }
                },
            ) { pad ->
                Box(Modifier.padding(pad).fillMaxSize()) {
                    when (val top = nav.stack.lastOrNull()) {
                        null -> when (nav.tab) {
                            0 -> HomeScreen(nav, homeList)
                            1 -> ShortsScreen()
                            2 -> SubscriptionsScreen(nav)
                            else -> LibraryScreen(nav)
                        }
                        is Screen.Search -> SearchScreen(nav)
                        is Screen.Channel -> ChannelScreen(top.url, nav)
                        is Screen.VideoList -> VideoListScreen(top.kind, nav)
                        is Screen.Downloads -> DownloadsScreen(nav)
                        is Screen.Settings -> SettingsScreen(nav)
                        is Screen.ChannelShorts -> ShortsScreen(fixed = top.videos, startIndex = top.index, onBack = { nav.pop() })
                        is Screen.WebPlaylist -> WebPlaylistScreen(top.url, top.name, nav)
                        is Screen.Playlist -> PlaylistScreen(top.name, nav)
                    }
                }
            }

            if (PlayerController.url != null && PlayerController.expanded) {
                WatchScreen(nav)
            }

            if (!splash && com.youtubeclone.app.update.UpdateChecker.available && !PlayerController.expanded) {
                UpdateBanner(Modifier.align(Alignment.TopCenter))
            }

            // Laal alert / block message: hamesha dikhe (pehle galti se update-banner ke andar tha)
            FocusAlert()

            if (splash) {
                Box(Modifier.fillMaxSize().background(Color(0xFF0F0F0F)), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.size(84.dp).clip(CircleShape).background(YtRed),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.PlayArrow, null, Modifier.size(52.dp), tint = Color.White)
                        }
                        Spacer(Modifier.height(16.dp))
                        Text("YouTube Clone", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomBar(nav: Nav) {
    val cs = MaterialTheme.colorScheme
    val colors = NavigationBarItemDefaults.colors(
        indicatorColor = Color.Transparent,
        selectedIconColor = cs.onBackground,
        selectedTextColor = cs.onBackground,
        unselectedIconColor = cs.onBackground,
        unselectedTextColor = cs.onBackground,
    )
    NavigationBar(containerColor = cs.background, tonalElevation = 0.dp) {
        NavigationBarItem(
            selected = nav.tab == 0,
            onClick = { nav.tab = 0 },
            icon = { Icon(if (nav.tab == 0) Icons.Filled.Home else Icons.Outlined.Home, "Home") },
            label = { Text("Home", fontSize = 10.sp) },
            colors = colors,
        )
        NavigationBarItem(
            selected = nav.tab == 1,
            onClick = { nav.tab = 1 },
            icon = { Icon(if (nav.tab == 1) Icons.Filled.PlayCircle else Icons.Outlined.PlayCircleOutline, "Shorts") },
            label = { Text("Shorts", fontSize = 10.sp) },
            colors = colors,
        )
        NavigationBarItem(
            selected = nav.tab == 2,
            onClick = { nav.tab = 2 },
            icon = { Icon(if (nav.tab == 2) Icons.Filled.Subscriptions else Icons.Outlined.Subscriptions, "Subscriptions") },
            label = { Text("Subscriptions", fontSize = 10.sp) },
            colors = colors,
        )
        NavigationBarItem(
            selected = nav.tab == 3,
            onClick = { nav.tab = 3 },
            icon = { Icon(if (nav.tab == 3) Icons.Filled.AccountCircle else Icons.Outlined.AccountCircle, "You") },
            label = { Text("You", fontSize = 10.sp) },
            colors = colors,
        )
    }
}

/** Naya build mila to upar dikhta hai — ek tap mein download + install prompt. */
@Composable
private fun UpdateBanner(modifier: Modifier = Modifier) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val u = com.youtubeclone.app.update.UpdateChecker
    androidx.compose.material3.Surface(
        modifier = modifier.fillMaxWidth().statusBarsPadding().padding(10.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        color = YtRed,
        contentColor = Color.White,
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Naya version (${u.newVersionName}) available hai",
                    modifier = Modifier.weight(1f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
                if (u.downloading) {
                    androidx.compose.material3.CircularProgressIndicator(
                        Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp,
                    )
                } else {
                    androidx.compose.material3.TextButton(onClick = { scope.launch { u.downloadAndInstall(ctx) } }) {
                        Text("Update", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (u.downloading) {
                Spacer(Modifier.height(8.dp))
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { u.progress },
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.3f),
                )
            }
            u.error?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, fontSize = 11.sp, color = Color.White.copy(alpha = 0.85f))
            }
        }
    }
}

/** Video minimize karne par neeche dikhne wala mini player — YouTube jaisa, live video ke saath. */
@Composable
private fun MiniPlayer(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val info = PlayerController.info
    Column(modifier.fillMaxWidth()) {
        // Patla progress bar, mini player ke upar edge par
        val pos = PlayerController.positionMs
        val dur = PlayerController.durationMs
        if (dur > 0) {
            androidx.compose.foundation.layout.Box(
                Modifier.fillMaxWidth().height(2.dp).background(Color.White.copy(alpha = 0.25f)),
            ) {
                androidx.compose.foundation.layout.Box(
                    Modifier
                        .fillMaxWidth(fraction = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f))
                        .height(2.dp)
                        .background(Color(0xFF00C853)),
                )
            }
        }
    Surface(
        onClick = { PlayerController.expanded = true },
        modifier = Modifier.fillMaxWidth(),
        color = cs.surfaceVariant,
        contentColor = cs.onBackground,
    ) {
        Row(Modifier.height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.ui.viewinterop.AndroidView(
                factory = { c ->
                    androidx.media3.ui.PlayerView(c).apply {
                        player = PlayerController.exo
                        useController = false
                        resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        setShutterBackgroundColor(android.graphics.Color.BLACK)
                    }
                },
                update = { it.player = PlayerController.exo },
                onRelease = { it.player = null },
                modifier = Modifier.width(100.dp).height(56.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                info?.name ?: "Loading…",
                Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
            IconButton(onClick = {
                if (PlayerController.isPlaying) PlayerController.exo.pause() else PlayerController.exo.play()
            }) {
                Icon(
                    if (PlayerController.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    "Play/Pause",
                )
            }
            IconButton(onClick = { PlayerController.close() }) { Icon(Icons.Filled.Close, "Close") }
        }
    }
    }
}
