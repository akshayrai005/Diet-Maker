package com.nutriai.ui.personality

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** What the UI shows about the daily story. [StoryService] updates it; screens only read it. */
data class StoryUi(
    val active: Boolean = false,
    val playing: Boolean = false,
    val buffering: Boolean = false,
    val url: String = "",
    val posMs: Int = 0,
    val durMs: Int = 0,
    val rate: Float = 1.0f,
    val message: String? = null,
)

/** Control surface for the human-narrated daily story (a LibriVox recording streamed from the internet). */
object StoryPlayer {
    private val _state = MutableStateFlow(StoryUi())
    val state: StateFlow<StoryUi> get() = _state

    internal fun update(block: (StoryUi) -> StoryUi) { _state.value = block(_state.value) }

    const val ACTION_PLAY = "com.nutriai.story.PLAY"
    const val ACTION_PAUSE = "com.nutriai.story.PAUSE"
    const val ACTION_RESUME = "com.nutriai.story.RESUME"
    const val ACTION_STOP = "com.nutriai.story.STOP"
    const val ACTION_SEEK = "com.nutriai.story.SEEK"
    const val ACTION_RATE = "com.nutriai.story.RATE"
    const val EXTRA_URL = "url"
    const val EXTRA_TITLE = "title"
    const val EXTRA_SUBTITLE = "subtitle"
    const val EXTRA_RATE = "rate"
    const val EXTRA_DELTA_MS = "delta_ms"

    private const val PREFS = "story_prefs"
    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    fun savedRate(ctx: Context): Float = prefs(ctx).getFloat("rate", 1.0f)
    fun resumeMs(ctx: Context, url: String): Int = prefs(ctx).getInt("pos_" + url.hashCode(), 0)
    internal fun saveResume(ctx: Context, url: String, ms: Int) = prefs(ctx).edit().putInt("pos_" + url.hashCode(), ms).apply()
    internal fun clearResume(ctx: Context, url: String) = prefs(ctx).edit().remove("pos_" + url.hashCode()).apply()

    private fun intent(ctx: Context, action: String) = Intent(ctx, StoryService::class.java).setAction(action)

    fun play(ctx: Context, url: String, title: String, subtitle: String) {
        val i = intent(ctx, ACTION_PLAY)
            .putExtra(EXTRA_URL, url).putExtra(EXTRA_TITLE, title).putExtra(EXTRA_SUBTITLE, subtitle)
            .putExtra(EXTRA_RATE, savedRate(ctx))
        ContextCompat.startForegroundService(ctx, i)
    }

    fun pause(ctx: Context) { ctx.startService(intent(ctx, ACTION_PAUSE)) }
    fun resume(ctx: Context) { ctx.startService(intent(ctx, ACTION_RESUME)) }
    fun stop(ctx: Context) { ctx.startService(intent(ctx, ACTION_STOP)) }
    fun seekBy(ctx: Context, deltaMs: Int) { ctx.startService(intent(ctx, ACTION_SEEK).putExtra(EXTRA_DELTA_MS, deltaMs)) }

    fun setRate(ctx: Context, rate: Float) {
        prefs(ctx).edit().putFloat("rate", rate).apply()
        update { it.copy(rate = rate) }
        if (_state.value.active) ctx.startService(intent(ctx, ACTION_RATE).putExtra(EXTRA_RATE, rate))
    }
}
