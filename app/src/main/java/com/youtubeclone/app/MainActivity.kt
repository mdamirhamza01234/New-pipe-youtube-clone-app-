package com.youtubeclone.app

import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.drawable.Icon
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import com.youtubeclone.app.data.Store
import com.youtubeclone.app.player.PlayerController
import com.youtubeclone.app.ui.AppRoot
import com.youtubeclone.app.ui.UiFlags
import com.youtubeclone.app.ui.YtTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        setContent { YtTheme { AppRoot() } }
        // Play/pause badle to PiP ka button bhi badle
        PlayerController.exo.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { updatePipActions() }
        })
    }

    // ---------- PiP popup ka play/pause button ----------
    private val pipReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != ACTION_PIP_TOGGLE) return
            val p = PlayerController.exo
            if (p.isPlaying) p.pause() else p.play()
            updatePipActions()
        }
    }
    private var pipReceiverOn = false

    private fun pipParams(): PictureInPictureParams {
        val b = PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9))
        if (Build.VERSION.SDK_INT >= 26) {
            val playing = PlayerController.exo.isPlaying
            val pi = PendingIntent.getBroadcast(
                this, 0, Intent(ACTION_PIP_TOGGLE).setPackage(packageName),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val action = RemoteAction(
                Icon.createWithResource(
                    this,
                    if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                ),
                if (playing) "Pause" else "Play",
                if (playing) "Pause" else "Play",
                pi,
            )
            b.setActions(listOf(action))
        }
        return b.build()
    }

    private fun updatePipActions() {
        if (Build.VERSION.SDK_INT >= 26 && isInPictureInPictureMode) {
            try { setPictureInPictureParams(pipParams()) } catch (_: Throwable) {}
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /** youtube.com / youtu.be link par tap karne se video seedha is app mein khulta hai. */
    private fun handleIntent(i: Intent?) {
        if (i?.action == Intent.ACTION_VIEW) {
            i.data?.toString()?.let { PlayerController.open(it) }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT >= 26 &&
            Store.pip &&
            PlayerController.expanded &&
            PlayerController.exo.isPlaying
        ) {
            enterPictureInPictureMode(pipParams())
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        UiFlags.inPip = isInPictureInPictureMode
        if (isInPictureInPictureMode) {
            if (!pipReceiverOn) {
                ContextCompat.registerReceiver(
                    this, pipReceiver, IntentFilter(ACTION_PIP_TOGGLE), ContextCompat.RECEIVER_NOT_EXPORTED,
                )
                pipReceiverOn = true
            }
            updatePipActions()
        } else if (pipReceiverOn) {
            try { unregisterReceiver(pipReceiver) } catch (_: Throwable) {}
            pipReceiverOn = false
        }
    }

    override fun onStop() {
        super.onStop()
        val inPip = Build.VERSION.SDK_INT >= 24 && isInPictureInPictureMode
        if (!Store.backgroundPlay && !inPip) PlayerController.exo.pause()
    }

    companion object {
        private const val ACTION_PIP_TOGGLE = "com.youtubeclone.app.PIP_TOGGLE"
    }
}
