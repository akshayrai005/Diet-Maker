package com.nutriai.ui.personality

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.nutriai.MainActivity
import com.nutriai.R
import java.util.Locale

/**
 * Reads a saved book aloud with the phone's text-to-speech voice, one paragraph at a time with a short pause
 * between, as a foreground service so it keeps going with the app closed. Saves the position as it goes.
 */
class ReaderService : Service(), TextToSpeech.OnInitListener {
    private val main = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ready = false
    private var playing = false
    private var bookId = ""
    private var title = ""
    private var chunks: List<Pair<Int, String>> = emptyList()
    private var index = 0
    private var rate = 1f
    private var voiceName = ""
    private var audioManager: AudioManager? = null
    private var focus: AudioFocusRequest? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ReaderPlayer.ACTION_PLAY -> load(intent)
            ReaderPlayer.ACTION_PAUSE -> pauseReading()
            ReaderPlayer.ACTION_RESUME -> { playing = true; speakCurrent() }
            ReaderPlayer.ACTION_SKIP -> skip(intent.getIntExtra(ReaderPlayer.EXTRA_DELTA, 0))
            ReaderPlayer.ACTION_RATE -> { rate = intent.getFloatExtra(ReaderPlayer.EXTRA_RATE, 1f); tts?.setSpeechRate(rate); ReaderPlayer.update { it.copy(rate = rate) } }
            ReaderPlayer.ACTION_STOP -> stopAll()
            else -> if (tts == null) stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun load(i: Intent) {
        bookId = i.getStringExtra(ReaderPlayer.EXTRA_BOOK_ID).orEmpty()
        title = i.getStringExtra(ReaderPlayer.EXTRA_TITLE).orEmpty()
        rate = i.getFloatExtra(ReaderPlayer.EXTRA_RATE, 1f)
        createChannel()
        ServiceCompat.startForeground(this, NOTIF_ID, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        chunks = BookLibrary.readChunks(this, bookId)
        if (chunks.isEmpty()) {
            ReaderPlayer.update { it.copy(message = "Could not open that book.") }
            stopAll(keepMessage = true)
            return
        }
        index = BookLibrary.position(this, bookId).coerceIn(0, chunks.lastIndex)
        playing = true
        ReaderPlayer.update { ReaderUi(active = true, playing = true, bookId = bookId, title = title, chunk = index, chunks = chunks.size, page = chunks[index].first, rate = rate) }
        if (tts == null) tts = TextToSpeech(applicationContext, this) else if (ready) speakCurrent()
    }

    override fun onInit(status: Int) {
        val t = tts ?: return
        if (status != TextToSpeech.SUCCESS) {
            ReaderPlayer.update { it.copy(message = "This phone has no text-to-speech voice. Install Speech Services by Google.") }
            stopAll(keepMessage = true)
            return
        }
        chooseVoice(t)
        t.setSpeechRate(rate)
        t.setAudioAttributes(android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_MEDIA).setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH).build())
        t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                if (utteranceId?.startsWith("s") != true) return // advance after the pause that follows each paragraph
                main.post {
                    if (!playing) return@post
                    if (index >= chunks.lastIndex) {
                        BookLibrary.savePosition(this@ReaderService, bookId, 0)
                        ReaderPlayer.update { it.copy(message = "Finished the book.") }
                        stopAll(keepMessage = true)
                    } else {
                        index++
                        speakCurrent()
                    }
                }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                main.post { if (playing) { index = (index + 1).coerceAtMost(chunks.lastIndex); speakCurrent() } }
            }
        })
        ready = true
        speakCurrent()
    }

    /** The best installed English voice: highest quality, offline first, Indian/US/UK English preferred. */
    private fun chooseVoice(t: TextToSpeech) {
        val best = runCatching {
            t.voices.orEmpty().filter { it.locale.language == "en" && !it.features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) }
                .sortedWith(
                    compareByDescending<Voice> { it.quality }
                        .thenBy { it.isNetworkConnectionRequired }
                        .thenByDescending { if (it.locale.country == "IN") 3 else if (it.locale.country == "US") 2 else if (it.locale.country == "GB") 1 else 0 },
                ).firstOrNull()
        }.getOrNull()
        if (best != null) { t.voice = best; voiceName = best.name } else { t.language = Locale.ENGLISH; voiceName = "default English" }
        ReaderPlayer.update { it.copy(voice = voiceName) }
    }

    private fun speakCurrent() {
        val t = tts ?: return
        if (!ready || !playing || index !in chunks.indices) return
        if (!requestFocus()) { pauseReading(); return }
        BookLibrary.savePosition(this, bookId, index)
        ReaderPlayer.update { it.copy(playing = true, chunk = index, page = chunks[index].first) }
        refreshNotification()
        t.speak(chunks[index].second, TextToSpeech.QUEUE_FLUSH, null, "c$index")
        t.playSilentUtterance(450, TextToSpeech.QUEUE_ADD, "s$index") // short pause between paragraphs
    }

    private fun skip(delta: Int) {
        if (chunks.isEmpty()) return
        index = (index + delta).coerceIn(0, chunks.lastIndex)
        if (playing) speakCurrent() else {
            BookLibrary.savePosition(this, bookId, index)
            ReaderPlayer.update { it.copy(chunk = index, page = chunks[index].first) }
        }
    }

    private fun pauseReading() {
        playing = false
        tts?.stop()
        BookLibrary.savePosition(this, bookId, index)
        ReaderPlayer.update { it.copy(playing = false) }
        refreshNotification()
    }

    private fun requestFocus(): Boolean {
        val am = audioManager ?: (getSystemService(Context.AUDIO_SERVICE) as AudioManager).also { audioManager = it }
        if (Build.VERSION.SDK_INT < 26) return true
        if (focus != null) return true
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setOnAudioFocusChangeListener { change -> if (change == AudioManager.AUDIOFOCUS_LOSS) main.post { pauseReading() } }
            .build()
        val ok = am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        if (ok) focus = req
        return ok
    }

    private fun stopAll(keepMessage: Boolean = false) {
        playing = false
        if (bookId.isNotBlank() && chunks.isNotEmpty() && !keepMessage) BookLibrary.savePosition(this, bookId, index)
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
        if (Build.VERSION.SDK_INT >= 26) focus?.let { audioManager?.abandonAudioFocusRequest(it) }
        focus = null
        val msg = if (keepMessage) ReaderPlayer.state.value.message else null
        ReaderPlayer.update { ReaderUi(rate = it.rate, voice = it.voice, message = msg) }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        tts?.shutdown()
        tts = null
        ReaderPlayer.update { ReaderUi(rate = it.rate, voice = it.voice, message = it.message) }
        super.onDestroy()
    }

    // ---------------------------------------------------------------- notification
    private fun createChannel() {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Book reader", NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) })
        }
    }

    private fun act(label: String, icon: Int, a: String, delta: Int = 0): NotificationCompat.Action {
        val i = Intent(this, ReaderService::class.java).setAction(a).putExtra(ReaderPlayer.EXTRA_DELTA, delta)
        val pi = PendingIntent.getService(this, a.hashCode() + delta, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return NotificationCompat.Action.Builder(icon, label, pi).build()
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title.ifBlank { "Reading aloud" })
            .setContentText("Phone voice (synthetic)" + if (chunks.isNotEmpty()) " · part ${index + 1} of ${chunks.size}" else "")
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(act("Back", android.R.drawable.ic_media_previous, ReaderPlayer.ACTION_SKIP, -1))
            .addAction(
                if (playing) act("Pause", android.R.drawable.ic_media_pause, ReaderPlayer.ACTION_PAUSE)
                else act("Play", android.R.drawable.ic_media_play, ReaderPlayer.ACTION_RESUME),
            )
            .addAction(act("Next", android.R.drawable.ic_media_next, ReaderPlayer.ACTION_SKIP, 1))
            .addAction(act("Stop", android.R.drawable.ic_menu_close_clear_cancel, ReaderPlayer.ACTION_STOP))
            .build()
    }

    private fun refreshNotification() {
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(NOTIF_ID, buildNotification())
    }

    companion object {
        private const val CHANNEL = "book_reader"
        private const val NOTIF_ID = 7302
    }
}
