package com.nutriai.ui.personality

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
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
import kotlinx.serialization.json.jsonPrimitive

data class AreaInfo(val key: String, val emoji: String, val title: String, val blurb: String, val color: Color)
data class Way(val title: String, val steps: List<String>, val minimum: String, val why: String)

/** Loads every way in one area from the server when the card is opened, and keeps it for the session. */
@HiltViewModel
class AreaViewModel @Inject constructor(private val repo: AppRepository) : ViewModel() {
    val ways = mutableStateMapOf<String, List<Way>>()
    val failed = mutableStateMapOf<String, Boolean>()
    val loading = mutableStateMapOf<String, Boolean>()

    fun load(key: String) {
        if (ways.containsKey(key) || loading[key] == true) return
        viewModelScope.launch {
            loading[key] = true; failed[key] = false
            repo.growthArea(key).fold(
                onSuccess = { o ->
                    ways[key] = (o["tasks"] as? JsonArray)?.mapNotNull { e ->
                        val t = e as? JsonObject ?: return@mapNotNull null
                        Way(
                            title = t["title"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null,
                            steps = (t["steps"] as? JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty(),
                            minimum = t["minimum"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                            why = t["why"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                        )
                    }.orEmpty()
                },
                onFailure = { failed[key] = true },
            )
            loading[key] = false
        }
    }
}

/** One area. Tap to see every way in it; tap a way to see its steps. */
@Composable
fun AreaCard(a: AreaInfo, vm: AreaViewModel, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    var openWay by remember { mutableStateOf<String?>(null) }
    val list = vm.ways[a.key]
    KpiSurface(a.color, modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                Modifier.fillMaxWidth().clickable { open = !open; if (open) vm.load(a.key) },
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("${a.emoji} ${a.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                // A real button: filled, raised, with an arrow, in the card's own colour.
                val onButton = if (a.color.luminance() > 0.5f) Color(0xFF3A2A00) else Color.White
                Row(
                    Modifier
                        .shadow(4.dp, RoundedCornerShape(50))
                        .clip(RoundedCornerShape(50))
                        .background(Brush.verticalGradient(listOf(a.color.copy(alpha = 0.85f), a.color)))
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        if (open) "Hide" else (list?.let { "View all ${it.size}" } ?: "See all ways"),
                        fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = onButton,
                    )
                    Text(if (open) "\u25B4" else "\u203A", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = onButton)
                }
            }
            Text(a.blurb, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (open) {
                when {
                    list != null -> list.forEachIndexed { i, w ->
                        HorizontalDivider(Modifier.padding(top = 6.dp))
                        Column(Modifier.fillMaxWidth().clickable { openWay = if (openWay == w.title) null else w.title }.padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("${i + 1}. ${w.title}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            if (openWay == w.title) {
                                w.steps.forEach { Text("\u2022 $it", style = MaterialTheme.typography.bodySmall) }
                                if (w.minimum.isNotBlank()) Text("Hard day: ${w.minimum}", style = MaterialTheme.typography.bodySmall, color = a.color, fontWeight = FontWeight.SemiBold)
                                if (w.why.isNotBlank()) Text("Why: ${w.why}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    vm.failed[a.key] == true -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Could not load this list.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { vm.load(a.key) }) { Text("Retry") }
                    }
                    else -> Text("Loading\u2026", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
