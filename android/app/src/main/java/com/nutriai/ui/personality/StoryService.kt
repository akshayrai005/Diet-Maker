package com.nutriai.ui.personality

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.nutriai.MainActivity
import com.nutriai.R

/**
 * Plays the daily LibriVox story as a foreground media service, so it keeps going with the app closed or the
 * screen locked (over headphones too) until the user presses Stop. Remembers where it stopped.
 */
class StoryService : Service() {
    private val main = Handler(Looper.getMainLooper())
    private var player: ExoPlayer? = null
    private var url = ""
    private var title = ""
    private var subtitle = ""
    private var lastSave = 0L

    private val ticker = object : Runnable {
        override fun run() {
            val p = player ?: return
            val pos = p.currentPosition.toInt().coerceAtLeast(0)
            val dur = if (p.duration == C.TIME_UNSET) 0 else p.duration.toInt()
            StoryPlayer.update { it.copy(posMs = pos, durMs = dur) }
            val now = System.currentTimeMillis()
            if (now - lastSave > 5_000) { lastSave = now; StoryPlayer.saveResume(this@StoryService, url, pos) }
            main.postDelayed(this, 500)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            StoryPlayer.ACTION_PLAY -> start(intent)
            StoryPlayer.ACTION_PAUSE -> { player?.pause(); saveNow(); refreshNotification() }
            StoryPlayer.ACTION_RESUME -> { player?.play(); refreshNotification() }
            StoryPlayer.ACTION_SEEK -> player?.let {
                val d = intent.getIntExtra(StoryPlayer.EXTRA_DELTA_MS, 0)
                val dur = if (it.duration == C.TIME_UNSET) Long.MAX_VALUE else it.duration
                it.seekTo((it.currentPosition + d).coerceIn(0L, dur))
            }
            StoryPlayer.ACTION_RATE -> applyRate(intent.getFloatExtra(StoryPlayer.EXTRA_RATE, 1f))
            StoryPlayer.ACTION_STOP -> stopAll()
            else -> if (player == null) stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun start(i: Intent) {
        url = i.getStringExtra(StoryPlayer.EXTRA_URL).orEmpty()
        title = i.getStringExtra(StoryPlayer.EXTRA_TITLE).orEmpty()
        subtitle = i.getStringExtra(StoryPlayer.EXTRA_SUBTITLE).orEmpty()
        val rate = i.getFloatExtra(StoryPlayer.EXTRA_RATE, 1f)
        createChannel()
        ServiceCompat.startForeground(this, NOTIF_ID, buildNotification(true), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        if (url.isBlank()) { stopAll(); return }

        player?.release()
        val p = ExoPlayer.Builder(this)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(), true)
            .setHandleAudioBecomingNoisy(true) // pauses when headphones are unplugged
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        player = p
        p.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                StoryPlayer.update { it.copy(buffering = state == Player.STATE_BUFFERING) }
                if (state == Player.STATE_ENDED) {
                    StoryPlayer.clearResume(this@StoryService, url)
                    StoryPlayer.update { it.copy(message = "Today's story is finished. Well done.") }
                    stopAll(keepMessage = true)
                }
            }
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                StoryPlayer.update { it.copy(playing = isPlaying) }
                refreshNotification()
            }
            override fun onPlayerError(error: PlaybackException) {
                saveNow()
                StoryPlayer.update { it.copy(message = "Could not play the story. Check your internet and try again.") }
                stopAll(keepMessage = true)
            }
        })
        p.setMediaItem(MediaItem.fromUri(url))
        p.prepare()
        val at = StoryPlayer.resumeMs(this, url)
        if (at > 3_000) p.seekTo((at - 2_000).toLong()) // back up a couple of seconds so you catch the thread
        applyRate(rate)
        p.playWhenReady = true
        StoryPlayer.update { StoryUi(active = true, playing = true, buffering = true, url = url, rate = rate, posMs = at) }
        main.removeCallbacks(ticker)
        main.post(ticker)
    }

    private fun applyRate(r: Float) { player?.playbackParameters = PlaybackParameters(r) }

    private fun saveNow() {
        val p = player ?: return
        if (url.isNotBlank()) StoryPlayer.saveResume(this, url, p.currentPosition.toInt())
    }

    private fun stopAll(keepMessage: Boolean = false) {
        saveNow()
        main.removeCallbacks(ticker)
        player?.release()
        player = null
        val msg = if (keepMessage) StoryPlayer.state.value.message else null
        StoryPlayer.update { StoryUi(rate = it.rate, message = msg) }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        main.removeCallbacks(ticker)
        player?.release()
        player = null
        StoryPlayer.update { StoryUi(rate = it.rate, message = it.message) }
        super.onDestroy()
    }

    // ---------------------------------------------------------------- notification
    private fun createChannel() {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Daily story", NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) })
        }
    }

    private fun action(label: String, icon: Int, act: String, extra: (Intent) -> Unit = {}): NotificationCompat.Action {
        val i = Intent(this, StoryService::class.java).setAction(act).also(extra)
        val pi = PendingIntent.getService(this, act.hashCode() + (i.getIntExtra(StoryPlayer.EXTRA_DELTA_MS, 0)), i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return NotificationCompat.Action.Builder(icon, label, pi).build()
    }

    private fun buildNotification(playing: Boolean): Notification {
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title.ifBlank { "Today's story" })
            .setContentText(subtitle)
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(action("-15s", android.R.drawable.ic_media_rew, StoryPlayer.ACTION_SEEK) { it.putExtra(StoryPlayer.EXTRA_DELTA_MS, -15_000) })
            .addAction(
                if (playing) action("Pause", android.R.drawable.ic_media_pause, StoryPlayer.ACTION_PAUSE)
                else action("Play", android.R.drawable.ic_media_play, StoryPlayer.ACTION_RESUME),
            )
            .addAction(action("+15s", android.R.drawable.ic_media_ff, StoryPlayer.ACTION_SEEK) { it.putExtra(StoryPlayer.EXTRA_DELTA_MS, 15_000) })
            .addAction(action("Stop", android.R.drawable.ic_menu_close_clear_cancel, StoryPlayer.ACTION_STOP))
            .build()
    }

    private fun refreshNotification() {
        if (player == null) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID, buildNotification(player?.isPlaying == true || player?.playWhenReady == true))
    }

    companion object {
        private const val CHANNEL = "daily_story"
        private const val NOTIF_ID = 7301
    }
}
