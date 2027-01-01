package com.nutriai.ui.personality

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nutriai.data.AppRepository
import com.nutriai.ui.components.KpiSurface
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

data class PersonalityTask(
    val day: Long,
    val category: String,
    val categoryLabel: String,
    val emoji: String,
    val title: String,
    val steps: List<String>,
    val minimum: String,
    val why: String,
)

@HiltViewModel
class PersonalityViewModel @Inject constructor(
    private val repo: AppRepository,
    @ApplicationContext private val ctx: Context,
) : ViewModel() {
    private val prefs get() = ctx.getSharedPreferences("personality_prefs", Context.MODE_PRIVATE)

    var task by mutableStateOf<PersonalityTask?>(null); private set
    var loading by mutableStateOf(true); private set
    var error by mutableStateOf<String?>(null); private set
    var doneToday by mutableStateOf(false); private set
    var streak by mutableStateOf(prefs.getInt("streak", 0)); private set

    init { load() }

    fun load() {
        viewModelScope.launch {
            loading = true
            repo.growthTask().fold(
                onSuccess = { o ->
                    task = parse(o)
                    error = null
                    doneToday = task?.let { prefs.getLong("done_day", -1) == it.day } == true
                    // A streak only counts if yesterday or today was done.
                    val last = prefs.getLong("last_done_day", -10)
                    val day = task?.day ?: 0
                    if (day - last > 1) { streak = 0; prefs.edit().putInt("streak", 0).apply() } else streak = prefs.getInt("streak", 0)
                },
                onFailure = { error = it.message ?: "Could not load" },
            )
            loading = false
        }
    }

    fun markDone() {
        val t = task ?: return
        if (doneToday) return
        val last = prefs.getLong("last_done_day", -10)
        val next = if (last == t.day - 1) prefs.getInt("streak", 0) + 1 else 1
        prefs.edit().putLong("done_day", t.day).putLong("last_done_day", t.day).putInt("streak", next).apply()
        streak = next
        doneToday = true
    }

    private fun parse(o: JsonObject): PersonalityTask? {
        fun s(k: String) = o[k]?.jsonPrimitive?.contentOrNull
        return PersonalityTask(
            day = o["day"]?.jsonPrimitive?.longOrNull ?: return null,
            category = s("category") ?: "",
            categoryLabel = s("categoryLabel") ?: "",
            emoji = s("emoji") ?: "🧠",
            title = s("title") ?: return null,
            steps = o["steps"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull } ?: emptyList(),
            minimum = s("minimum") ?: "",
            why = s("why") ?: "",
        )
    }
}

private fun colorFor(category: String): Color = when (category) {
    "talk" -> Color(0xFFE91E63)
    "body" -> Color(0xFF009688)
    "work" -> Color(0xFF3F51B5)
    "people" -> Color(0xFFFF7043)
    else -> Color(0xFF8E24AA)
}

/** One small personality task for today. Hard day? Switch to the minimum version; it still counts. */
@Composable
fun PersonalityTaskCard(modifier: Modifier = Modifier, vm: PersonalityViewModel = hiltViewModel()) {
    val t = vm.task
    var hardDay by remember { mutableStateOf(false) }
    val accent = colorFor(t?.category ?: "")

    KpiSurface(accent, modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            when {
                t == null && vm.loading ->
                    Text("Loading today's personality task…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                t == null ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Personality task could not load.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { vm.load() }) { Text("Retry") }
                    }
                else -> {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${t.emoji} Today's personality task", style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.ExtraBold)
                        Text(t.categoryLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(t.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    if (!hardDay) {
                        t.steps.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                    } else {
                        Text("Hard day minimum: ${t.minimum}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Text("Why: ${t.why}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !hardDay, onClick = { hardDay = false }, label = { Text("Full task") })
                        FilterChip(selected = hardDay, onClick = { hardDay = true }, label = { Text("Hard day") })
                    }
                    if (vm.doneToday) {
                        Text("✅ Done today · ${vm.streak}-day streak", style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.ExtraBold)
                    } else {
                        Button(onClick = { vm.markDone() }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (hardDay) "Done (minimum)" else "Done")
                        }
                        if (vm.streak > 0) Text("🔥 ${vm.streak}-day streak. Do it today to keep it.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
