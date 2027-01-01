package com.nutriai.ui.personality

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nutriai.data.AppRepository
import com.nutriai.ui.components.KpiSurface
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

private val ReactIndigo = Color(0xFF3949AB)

data class Situation(val emoji: String, val title: String, val formula: String, val example: String)

/** "How to react": today's situation (formula and exact words) plus the full list. Served by the API, not stored in the app. */
@HiltViewModel
class ReactViewModel @Inject constructor(private val repo: AppRepository) : ViewModel() {
    var today by mutableStateOf<Situation?>(null); private set
    var all by mutableStateOf<List<Situation>>(emptyList()); private set
    var loading by mutableStateOf(true); private set
    var error by mutableStateOf<String?>(null); private set

    init { load() }

    fun load() {
        viewModelScope.launch {
            loading = true
            repo.growthReact().fold(
                onSuccess = { o ->
                    today = one(o["today"] as? JsonObject)
                    all = (o["all"] as? JsonArray)?.mapNotNull { one(it as? JsonObject) }.orEmpty()
                    error = if (today == null) "Today's situation was incomplete." else null
                },
                onFailure = { error = "Could not load today's situation." },
            )
            loading = false
        }
    }

    private fun one(o: JsonObject?): Situation? {
        o ?: return null
        fun s(k: String) = o[k]?.jsonPrimitive?.contentOrNull
        return Situation(s("emoji").orEmpty(), s("title") ?: return null, s("formula") ?: return null, s("example") ?: return null)
    }
}

@Composable
private fun SituationBody(s: Situation) {
    Text("${s.emoji} ${s.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Text(
        s.formula.split(" / ").mapIndexed { i, part -> "${i + 1}. ${part.replaceFirstChar { c -> c.uppercase() }}" }.joinToString("\n"),
        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = ReactIndigo,
    )
    Text("Say it like this:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text("\u201C${s.example.trim('"')}\u201D", style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
}

/** One "how to react" situation a day, with a tap to browse all of them. */
@Composable
fun ReactCard(modifier: Modifier = Modifier, vm: ReactViewModel = hiltViewModel()) {
    var showAll by remember { mutableStateOf(false) }
    KpiSurface(ReactIndigo, modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val t = vm.today
            when {
                t != null -> {
                    Text("🧭 How to react today", style = MaterialTheme.typography.labelMedium, color = ReactIndigo, fontWeight = FontWeight.ExtraBold)
                    SituationBody(t)
                    if (vm.all.size > 1) {
                        TextButton(onClick = { showAll = !showAll }) { Text(if (showAll) "Hide the list" else "All ${vm.all.size} situations") }
                    }
                    if (showAll) {
                        vm.all.forEach { s ->
                            HorizontalDivider()
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(vertical = 6.dp)) { SituationBody(s) }
                        }
                    }
                }
                vm.loading -> Text("Getting today's situation\u2026", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                else -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(vm.error ?: "Could not load today's situation.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    TextButton(onClick = { vm.load() }) { Text("Retry") }
                }
            }
        }
    }
}
