package com.nutriai.ui.personality

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.nutriai.data.AppRepository
import com.nutriai.ui.components.KpiSurface
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

/** Today's story as chosen by the server. */
data class DailyStory(
    val title: String,
    val author: String,
    val themeLabel: String,
    val hook: String,
    val sectionTitle: String,
    val minutes: Int,
    val audioUrl: String,
    val reader: String,
    val poolSize: Int,
)

@HiltViewModel
class StoryViewModel @Inject constructor(private val repo: AppRepository) : ViewModel() {
    var story by mutableStateOf<DailyStory?>(null); private set
    var loading by mutableStateOf(true); private set
    var error by mutableStateOf<String?>(null); private set

    init { load() }

    fun load() {
        viewModelScope.launch {
            loading = true
            repo.growthStory().fold(
                onSuccess = { o -> story = parse(o); error = if (story == null) "Today's story was incomplete." else null },
                onFailure = { error = "Could not load today's story." },
            )
            loading = false
        }
    }

    private fun parse(o: JsonObject): DailyStory? {
        fun s(k: String) = o[k]?.jsonPrimitive?.contentOrNull
        return DailyStory(
            title = s("title") ?: return null,
            author = s("author").orEmpty(),
            themeLabel = s("themeLabel").orEmpty(),
            hook = s("hook").orEmpty(),
            sectionTitle = s("sectionTitle").orEmpty(),
            minutes = o["minutes"]?.jsonPrimitive?.intOrNull ?: 0,
            audioUrl = s("audioUrl") ?: return null,
            reader = s("reader").orEmpty(),
            poolSize = o["poolSize"]?.jsonPrimitive?.intOrNull ?: 0,
        )
    }
}

private val StoryTeal = Color(0xFF00897B)

private fun mmss(ms: Int): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}

/** ONE small card: today's story, read by a real human. Plus a button to the separate book reader. */
@Composable
fun StoryCard(modifier: Modifier = Modifier, vm: StoryViewModel = hiltViewModel()) {
    val ctx = LocalContext.current
    val ui by StoryPlayer.state.collectAsStateWithLifecycle()
    val s = vm.story
    var showReader by remember { mutableStateOf(false) }

    // Android 13+ needs notification permission for the lock-screen controls. Play either way.
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
        pending?.invoke()
        pending = null
    }
    fun withPermission(go: () -> Unit) {
        val needs = Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needs) { pending = go; permission.launch(Manifest.permission.POST_NOTIFICATIONS) } else go()
    }

    val mine = s != null && ui.active && ui.url == s.audioUrl

    KpiSurface(StoryTeal, modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            when {
                s == null && vm.loading ->
                    Text("Finding today's story…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                s == null ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(vm.error ?: "Could not load today's story.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        TextButton(onClick = { vm.load() }) { Text("Retry") }
                    }
                else -> {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("🎧 Today's story", style = MaterialTheme.typography.labelMedium, color = StoryTeal, fontWeight = FontWeight.ExtraBold)
                        Text(s.themeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(s.sectionTitle.ifBlank { s.title }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "From ${s.title}" + (if (s.author.isNotBlank()) " by ${s.author}" else "") +
                            (if (s.reader.isNotBlank()) " · read by ${s.reader}" else "") + " · ${s.minutes} min",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (s.hook.isNotBlank()) {
                        Text(s.hook, style = MaterialTheme.typography.bodyMedium, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, color = StoryTeal)
                    }
                    if (mine) {
                        val frac = if (ui.durMs > 0) ui.posMs.toFloat() / ui.durMs else 0f
                        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(StoryTeal.copy(alpha = 0.2f))) {
                            Box(Modifier.fillMaxWidth(frac.coerceIn(0f, 1f)).height(6.dp).clip(RoundedCornerShape(3.dp)).background(StoryTeal))
                        }
                        Text(
                            (if (ui.buffering) "Loading… " else "") + "${mmss(ui.posMs)} / ${mmss(ui.durMs)}",
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PlayerButton("−15s") { StoryPlayer.seekBy(ctx, -15_000) }
                            PlayerButton(if (ui.playing) "Pause" else "Play", primary = true, weight = 1.4f) { if (ui.playing) StoryPlayer.pause(ctx) else StoryPlayer.resume(ctx) }
                            PlayerButton("+15s") { StoryPlayer.seekBy(ctx, 15_000) }
                            PlayerButton("Stop") { StoryPlayer.stop(ctx) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0.8f to "0.8x", 1.0f to "1x", 1.25f to "1.25x", 1.5f to "1.5x").forEach { (r, label) ->
                                FilterChip(selected = ui.rate == r, onClick = { StoryPlayer.setRate(ctx, r) }, label = { Text(label) })
                            }
                        }
                        Text("Keeps playing with the app closed. Press Stop when you are done.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        val resume = StoryPlayer.resumeMs(ctx, s.audioUrl)
                        Button(
                            onClick = { withPermission { StoryPlayer.play(ctx, s.audioUrl, s.sectionTitle.ifBlank { s.title }, "${s.title} · read by ${s.reader}") } },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(if (resume > 3_000) "▶ Resume from ${mmss(resume)}" else "▶ Play today's story") }
                    }
                    ui.message?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = StoryTeal, fontWeight = FontWeight.SemiBold) }
                }
            }
            OutlinedButton(onClick = { showReader = true }, modifier = Modifier.fillMaxWidth()) { Text("📚 Read my books") }
        }
    }
    if (showReader) BookReaderDialog(onClose = { showReader = false })
}

