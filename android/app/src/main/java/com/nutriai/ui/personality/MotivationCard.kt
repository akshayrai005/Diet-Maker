package com.nutriai.ui.personality

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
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

data class GitaVerse(
    val chapter: Int, val verse: Int, val speaker: String, val sanskrit: String, val meaning: String,
    val translation: String, val url: String, val number: Int, val total: Int,
)

/** Today's message from the server, written from the user's real logs, plus the verse of the day. */
data class Motivation(
    val title: String, val message: String, val nudge: String?,
    val workoutDays: Int, val foodDays: Int, val daysSinceWorkout: Int?,
    val verse: GitaVerse?, val credit: String,
)

@HiltViewModel
class MotivationViewModel @Inject constructor(private val repo: AppRepository) : ViewModel() {
    var data by mutableStateOf<Motivation?>(null); private set
    var loading by mutableStateOf(true); private set
    var error by mutableStateOf<String?>(null); private set

    init { load() }

    fun load() {
        viewModelScope.launch {
            loading = true
            repo.growthMotivation().fold(
                onSuccess = { o -> data = parse(o); error = if (data == null) "Today's message was incomplete." else null },
                onFailure = { error = "Could not load today's message." },
            )
            loading = false
        }
    }

    private fun parse(o: JsonObject): Motivation? {
        fun s(obj: JsonObject, k: String) = obj[k]?.jsonPrimitive?.contentOrNull
        fun i(obj: JsonObject, k: String) = obj[k]?.jsonPrimitive?.intOrNull
        val stats = o["stats"] as? JsonObject
        val v = o["verse"] as? JsonObject
        val verse = v?.let {
            GitaVerse(
                chapter = i(it, "chapter") ?: return@let null, verse = i(it, "verse") ?: return@let null,
                speaker = s(it, "speaker").orEmpty(), sanskrit = s(it, "sanskrit") ?: return@let null,
                meaning = s(it, "meaning").orEmpty(), translation = s(it, "translation").orEmpty(),
                url = s(it, "url").orEmpty(), number = i(it, "number") ?: 0, total = i(it, "total") ?: 0,
            )
        }
        return Motivation(
            title = s(o, "title") ?: return null,
            message = s(o, "message") ?: return null,
            nudge = s(o, "nudge"),
            workoutDays = stats?.let { i(it, "workoutDays7") } ?: 0,
            foodDays = stats?.let { i(it, "foodDays7") } ?: 0,
            daysSinceWorkout = stats?.let { i(it, "daysSinceWorkout") },
            verse = verse,
            credit = s(o, "credit").orEmpty(),
        )
    }
}

private val FriendOrange = Color(0xFFF4511E)
private val VerseSaffron = Color(0xFFEF6C00)

/** A short message from a friend, using your name and this week's real numbers. */
@Composable
fun MotivationCard(vm: MotivationViewModel, modifier: Modifier = Modifier) {
    val m = vm.data
    KpiSurface(FriendOrange, modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            when {
                m != null -> {
                    Text("💪 ${m.title}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(m.message, style = MaterialTheme.typography.bodyMedium)
                    m.nudge?.let { Text(it, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = FriendOrange) }
                    Text(
                        "Last 7 days: ${m.workoutDays} workout ${if (m.workoutDays == 1) "day" else "days"} · ${m.foodDays} ${if (m.foodDays == 1) "day" else "days"} of food logged",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                vm.loading -> Text("Getting today's message…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                else -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(vm.error ?: "Could not load today's message.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    TextButton(onClick = { vm.load() }) { Text("Retry") }
                }
            }
        }
    }
}

/** One Gita verse a day, in order through all 700, with the 1922 translation one tap away and the credit the licence asks for. */
@Composable
fun GitaVerseCard(vm: MotivationViewModel, modifier: Modifier = Modifier) {
    val m = vm.data ?: return
    val uri = LocalUriHandler.current
    var showOld by remember { mutableStateOf(false) }
    KpiSurface(VerseSaffron, modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val v = m.verse
            if (v == null) {
                Text("🕉️ Gita verse of the day", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = VerseSaffron)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Today's verse could not be reached. Try again in a minute.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    TextButton(onClick = { vm.load() }) { Text("Retry") }
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("🕉️ Gita verse of the day", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = VerseSaffron)
                    Text("Chapter ${v.chapter} · Verse ${v.verse}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(v.sanskrit, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(v.meaning, style = MaterialTheme.typography.bodyMedium)
                if (showOld && v.translation.isNotBlank()) {
                    Text(
                        "1922 translation (Annie Besant)" + if (v.speaker.isNotBlank()) " · spoken by ${v.speaker}" else "",
                        style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(v.translation, style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    if (v.translation.isNotBlank()) TextButton(onClick = { showOld = !showOld }) { Text(if (showOld) "Hide 1922 translation" else "Read the 1922 translation") }
                    if (v.url.isNotBlank()) TextButton(onClick = { uri.openUri(v.url) }) { Text("readgita.com") }
                }
                Text(
                    "Verse ${v.number} of ${v.total}, in order. ${m.credit}",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
