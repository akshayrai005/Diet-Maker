package com.nutriai.ui.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nutriai.data.AppRepository
import com.nutriai.ui.theme.Spacing
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

private val Sharp = RoundedCornerShape(0.dp)

data class MuscleStatus(val group: String, val status: String, val hoursSince: Int, val readyIn: Int, val color: String)
data class SleepInfo(val score: Int, val grade: String, val avgHours: Double, val consistency: Int, val debtHours: Double, val recommendation: String)
data class DeficitInfo(val score: Int, val avgDeficit: Int, val daysOnTarget: Int, val daysOver: Int, val weeklyTrend: String, val projectedWeeklyLossKg: Double, val proteinAdherence: Int)

data class RecoveryState(
    val loading: Boolean = true,
    val overallRecovery: Int = 0,
    val sleep: SleepInfo = SleepInfo(0, "?", 0.0, 0, 0.0, ""),
    val muscles: List<MuscleStatus> = emptyList(),
    val deficit: DeficitInfo = DeficitInfo(0, 0, 0, 0, "maintaining", 0.0, 0),
    val tips: List<String> = emptyList(),
    val error: String? = null,
)

@HiltViewModel
class RecoveryViewModel @Inject constructor(private val repository: AppRepository) : ViewModel() {
    private val _state = MutableStateFlow(RecoveryState())
    val state: StateFlow<RecoveryState> = _state.asStateFlow()
    init { load() }
    fun load() {
        _state.value = _state.value.copy(loading = true)
        viewModelScope.launch {
            repository.recoveryReport().fold(
                onSuccess = { data ->
                    val m = data as? Map<*, *> ?: return@fold
                    val sl = m["sleep"] as? Map<*, *>
                    val def = m["deficit"] as? Map<*, *>
                    val muscles = (m["muscles"] as? List<*>)?.mapNotNull { item ->
                        val im = item as? Map<*, *> ?: return@mapNotNull null
                        MuscleStatus(
                            group = im["group"] as? String ?: "",
                            status = im["status"] as? String ?: "",
                            hoursSince = (im["hoursSince"] as? Number)?.toInt() ?: 0,
                            readyIn = (im["readyIn"] as? Number)?.toInt() ?: 0,
                            color = im["color"] as? String ?: "#888",
                        )
                    } ?: emptyList()
                    _state.value = RecoveryState(
                        loading = false,
                        overallRecovery = (m["overallRecovery"] as? Number)?.toInt() ?: 0,
                        sleep = SleepInfo(
                            score = (sl?.get("score") as? Number)?.toInt() ?: 0,
                            grade = sl?.get("grade") as? String ?: "?",
                            avgHours = (sl?.get("avgHours") as? Number)?.toDouble() ?: 0.0,
                            consistency = (sl?.get("consistency") as? Number)?.toInt() ?: 0,
                            debtHours = (sl?.get("debtHours") as? Number)?.toDouble() ?: 0.0,
                            recommendation = sl?.get("recommendation") as? String ?: "",
                        ),
                        muscles = muscles,
                        deficit = DeficitInfo(
                            score = (def?.get("score") as? Number)?.toInt() ?: 0,
                            avgDeficit = (def?.get("avgDeficit") as? Number)?.toInt() ?: 0,
                            daysOnTarget = (def?.get("daysOnTarget") as? Number)?.toInt() ?: 0,
                            daysOver = (def?.get("daysOver") as? Number)?.toInt() ?: 0,
                            weeklyTrend = def?.get("weeklyTrend") as? String ?: "maintaining",
                            projectedWeeklyLossKg = (def?.get("projectedWeeklyLossKg") as? Number)?.toDouble() ?: 0.0,
                            proteinAdherence = (def?.get("proteinAdherence") as? Number)?.toInt() ?: 0,
                        ),
                        tips = (m["tips"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
                    )
                },
                onFailure = { _state.value = _state.value.copy(loading = false, error = it.message) },
            )
        }
    }
}

@Composable
fun RecoveryScreen(vm: RecoveryViewModel = hiltViewModel()) {
    val state by vm.state.collectAsState()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Text("🔋 Recovery Dashboard", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        if (state.loading) { CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally).padding(Spacing.xl)); return@Column }
        if (state.error != null) { Text("⚠️ ${state.error}", color = MaterialTheme.colorScheme.error); return@Column }

        // Overall
        Card(shape = Sharp, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(Modifier.padding(Spacing.lg).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Overall Recovery", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text("${state.overallRecovery}%", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                LinearProgressIndicator(
                    progress = { state.overallRecovery / 100f },
                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
                    color = when { state.overallRecovery >= 80 -> Color(0xFF10B981); state.overallRecovery >= 60 -> Color(0xFFFFB547); else -> Color(0xFFEF4444) },
                )
            }
        }

        // Sleep
        Card(shape = Sharp, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text("😴 Sleep Quality", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    StatChip("Score", "${state.sleep.score}/100")
                    StatChip("Grade", state.sleep.grade)
                    StatChip("Avg", "${state.sleep.avgHours}h")
                    StatChip("Debt", "${state.sleep.debtHours}h")
                }
                LinearProgressIndicator(progress = { state.sleep.consistency / 100f }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)), color = Color(0xFF8B5CF6))
                Text("Consistency: ${state.sleep.consistency}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("💡 ${state.sleep.recommendation}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
        }

        // Muscle Recovery
        Card(shape = Sharp, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("💪 Muscle Recovery", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                state.muscles.forEach { muscle ->
                    val statusColor = try { Color(android.graphics.Color.parseColor(muscle.color)) } catch (_: Exception) { MaterialTheme.colorScheme.primary }
                    val emoji = when (muscle.status) { "fresh" -> "🟢"; "ready" -> "✅"; "recovering" -> "🟡"; "overtrained" -> "🔴"; else -> "⚪" }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(emoji, fontSize = 14.sp)
                            Text(muscle.group.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(muscle.status.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodySmall, color = statusColor, fontWeight = FontWeight.SemiBold)
                            if (muscle.readyIn > 0) Text("${muscle.readyIn}h left", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Calorie Deficit
        Card(shape = Sharp, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text("🔥 Calorie Deficit Adherence", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    StatChip("Score", "${state.deficit.score}%")
                    StatChip("Avg deficit", "${state.deficit.avgDeficit} kcal")
                    StatChip("On target", "${state.deficit.daysOnTarget} days")
                }
                val trendEmoji = when (state.deficit.weeklyTrend) { "losing" -> "📉"; "gaining" -> "📈"; else -> "➡️" }
                Text("$trendEmoji Trend: ${state.deficit.weeklyTrend} · Projected: ${state.deficit.projectedWeeklyLossKg} kg/week", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text("🥩 Protein adherence: ${state.deficit.proteinAdherence}%", style = MaterialTheme.typography.bodyMedium)
                if (state.deficit.daysOver > 2) Text("⚠️ Over-ate on ${state.deficit.daysOver} days this week", style = MaterialTheme.typography.bodySmall, color = Color(0xFFEF4444))
            }
        }

        // Tips
        if (state.tips.isNotEmpty()) {
            Card(shape = Sharp, colors = CardDefaults.cardColors(containerColor = Color(0xFF38BDF8).copy(alpha = 0.1f))) {
                Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("💡 Recovery Tips", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    state.tips.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
