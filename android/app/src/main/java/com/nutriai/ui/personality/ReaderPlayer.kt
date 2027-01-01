package com.nutriai.ui.personality

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class ReaderUi(
    val active: Boolean = false,
    val playing: Boolean = false,
    val bookId: String = "",
    val title: String = "",
    val chunk: Int = 0,
    val chunks: Int = 0,
    val page: Int = 0,
    val rate: Float = 1.0f,
    val voice: String = "",
    val message: String? = null,
)

/** Control surface for reading a book aloud with the phone's text-to-speech voice (synthetic, not a human). */
object ReaderPlayer {
    private val _state = MutableStateFlow(ReaderUi())
    val state: StateFlow<ReaderUi> get() = _state
    internal fun update(block: (ReaderUi) -> ReaderUi) { _state.value = block(_state.value) }

    const val ACTION_PLAY = "com.nutriai.reader.PLAY"
    const val ACTION_PAUSE = "com.nutriai.reader.PAUSE"
    const val ACTION_RESUME = "com.nutriai.reader.RESUME"
    const val ACTION_STOP = "com.nutriai.reader.STOP"
    const val ACTION_SKIP = "com.nutriai.reader.SKIP"
    const val ACTION_RATE = "com.nutriai.reader.RATE"
    const val EXTRA_BOOK_ID = "book_id"
    const val EXTRA_TITLE = "title"
    const val EXTRA_RATE = "rate"
    const val EXTRA_DELTA = "delta"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    fun savedRate(ctx: Context): Float = prefs(ctx).getFloat("rate", 1.0f)
    private fun intent(ctx: Context, a: String) = Intent(ctx, ReaderService::class.java).setAction(a)

    fun play(ctx: Context, book: BookInfo) {
        BookLibrary.setLast(ctx, book.id)
        ContextCompat.startForegroundService(
            ctx,
            intent(ctx, ACTION_PLAY).putExtra(EXTRA_BOOK_ID, book.id).putExtra(EXTRA_TITLE, book.title).putExtra(EXTRA_RATE, savedRate(ctx)),
        )
    }

    fun pause(ctx: Context) { ctx.startService(intent(ctx, ACTION_PAUSE)) }
    fun resume(ctx: Context) { ctx.startService(intent(ctx, ACTION_RESUME)) }
    fun stop(ctx: Context) { ctx.startService(intent(ctx, ACTION_STOP)) }
    fun skip(ctx: Context, delta: Int) { ctx.startService(intent(ctx, ACTION_SKIP).putExtra(EXTRA_DELTA, delta)) }

    fun setRate(ctx: Context, rate: Float) {
        prefs(ctx).edit().putFloat("rate", rate).apply()
        update { it.copy(rate = rate) }
        if (_state.value.active) ctx.startService(intent(ctx, ACTION_RATE).putExtra(EXTRA_RATE, rate))
    }
}
