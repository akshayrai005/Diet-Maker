package com.nutriai.ui.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import com.nutriai.ui.components.Card
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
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
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject

private val CardShape = RoundedCornerShape(14.dp)

data class InsightScores(
    val overall: Int = 0, val grade: String = "?",
    val nutrition: Int = 0, val training: Int = 0,
    val recovery: Int = 0, val consistency: Int = 0,
)
data class Adjustment(val area: String = "", val action: String = "", val reason: String = "", val priority: String = "medium")
data class NextWeek(
    val calorieAdjustment: Int = 0, val volumeMultiplier: Double = 1.0,
    val restDaysRecommended: Int = 2, val focusAreas: List<String> = emptyList(),
    val adjustments: List<Adjustment> = emptyList(),
)
data class InsightsState(
    val loading: Boolean = true,
    val scores: InsightScores = InsightScores(),
    val highlights: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val nextWeek: NextWeek = NextWeek(),
    val streakDays: Int = 0,
    val bestDay: String? = null,
    val worstDay: String? = null,
    val error: String? = null,
)

@HiltViewModel
class WeeklyInsightsViewModel @Inject constructor(
    private val repository: AppRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(InsightsState())
    val state: StateFlow<InsightsState> = _state.asStateFlow()
    init { load() }
    fun load() {
        _state.value = _state.value.copy(loading = true)
        viewModelScope.launch {
            repository.weeklyReview().fold(
                onSuccess = { m ->
                    val s = m["scores"]?.jsonObject
                    val nw = m["nextWeek"]?.jsonObject
                    val adjs = nw?.get("adjustments")?.jsonArray?.mapNotNull { a ->
                        val am = a.jsonObject
                        Adjustment(am["area"]?.jsonPrimitive?.contentOrNull ?: "", am["action"]?.jsonPrimitive?.contentOrNull ?: "", am["reason"]?.jsonPrimitive?.contentOrNull ?: "", am["priority"]?.jsonPrimitive?.contentOrNull ?: "medium")
                    } ?: emptyList()
                    _state.value = InsightsState(
                        loading = false,
                        scores = InsightScores(
                            overall = s?.get("overall")?.jsonPrimitive?.intOrNull ?: 0,
                            grade = s?.get("grade")?.jsonPrimitive?.contentOrNull ?: "?",
                            nutrition = s?.get("nutrition")?.jsonPrimitive?.intOrNull ?: 0,
                            training = s?.get("training")?.jsonPrimitive?.intOrNull ?: 0,
                            recovery = s?.get("recovery")?.jsonPrimitive?.intOrNull ?: 0,
                            consistency = s?.get("consistency")?.jsonPrimitive?.intOrNull ?: 0,
                        ),
                        highlights = m["highlights"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull } ?: emptyList(),
                        warnings = m["warnings"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull } ?: emptyList(),
                        nextWeek = NextWeek(
                            calorieAdjustment = nw?.get("calorieAdjustment")?.jsonPrimitive?.intOrNull ?: 0,
                            volumeMultiplier = nw?.get("volumeMultiplier")?.jsonPrimitive?.doubleOrNull ?: 1.0,
                            restDaysRecommended = nw?.get("restDaysRecommended")?.jsonPrimitive?.intOrNull ?: 2,
                            focusAreas = nw?.get("focusAreas")?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull } ?: emptyList(),
                            adjustments = adjs,
                        ),
                        streakDays = m["streakDays"]?.jsonPrimitive?.intOrNull ?: 0,
                        bestDay = m["bestDay"]?.jsonPrimitive?.contentOrNull,
                        worstDay = m["worstDay"]?.jsonPrimitive?.contentOrNull,
                    )
                },
                onFailure = { _state.value = _state.value.copy(loading = false, error = it.message) },
            )
        }
    }
}

@Composable
fun WeeklyInsightsScreen(vm: WeeklyInsightsViewModel = hiltViewModel()) {
    val state by vm.state.collectAsState()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Text("📊 Weekly Review", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        if (state.loading) {
            CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally).padding(Spacing.xl))
            return@Column
        }
        if (state.error != null) {
            Text("⚠️ ${state.error}", color = MaterialTheme.colorScheme.error)
            return@Column
        }

        // Overall score
        Card(shape = CardShape, elevation = CardDefaults.cardElevation(3.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(Modifier.padding(Spacing.lg).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Week Score", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text("${state.scores.overall}/100", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text("Grade: ${state.scores.grade}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                if (state.streakDays > 0) Text("🔥 ${state.streakDays} day streak!", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }

        // Category scores
        Card(shape = CardShape, elevation = CardDefaults.cardElevation(3.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                ScoreBar("🍽️ Nutrition", state.scores.nutrition, Color(0xFF10B981))
                ScoreBar("🏋️ Training", state.scores.training, Color(0xFF3B82F6))
                ScoreBar("😴 Recovery", state.scores.recovery, Color(0xFF8B5CF6))
                ScoreBar("📋 Consistency", state.scores.consistency, Color(0xFFFFB547))
            }
        }

        // Highlights
        if (state.highlights.isNotEmpty()) {
            Card(shape = CardShape, elevation = CardDefaults.cardElevation(3.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF10B981).copy(alpha = 0.1f).compositeOver(MaterialTheme.colorScheme.surface))) {
                Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("✅ Highlights", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                    state.highlights.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }

        // Warnings
        if (state.warnings.isNotEmpty()) {
            Card(shape = CardShape, elevation = CardDefaults.cardElevation(3.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFEF4444).copy(alpha = 0.1f).compositeOver(MaterialTheme.colorScheme.surface))) {
                Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("⚠️ Needs Attention", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color(0xFFEF4444))
                    state.warnings.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }

        // Next week adjustments
        if (state.nextWeek.adjustments.isNotEmpty()) {
            Card(shape = CardShape, elevation = CardDefaults.cardElevation(3.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Text("📋 Next Week Plan", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    if (state.nextWeek.calorieAdjustment != 0) {
                        val sign = if (state.nextWeek.calorieAdjustment > 0) "+" else ""
                        Text("🔥 Calories: $sign${state.nextWeek.calorieAdjustment} kcal/day", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Text("💪 Volume: ${(state.nextWeek.volumeMultiplier * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                    Text("🛌 Rest days: ${state.nextWeek.restDaysRecommended}", style = MaterialTheme.typography.bodyMedium)
                    if (state.nextWeek.focusAreas.isNotEmpty()) {
                        Text("🎯 Focus: ${state.nextWeek.focusAreas.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Divider(Modifier.padding(vertical = 4.dp))
                    state.nextWeek.adjustments.forEach { adj ->
                        val icon = when (adj.priority) { "high" -> "🔴"; "medium" -> "🟡"; else -> "🟢" }
                        Column(Modifier.padding(vertical = 2.dp)) {
                            Text("$icon ${adj.action}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(adj.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Best/worst day
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            state.bestDay?.let {
                Card(shape = CardShape, elevation = CardDefaults.cardElevation(3.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF10B981).copy(alpha = 0.1f).compositeOver(MaterialTheme.colorScheme.surface)), modifier = Modifier.weight(1f).padding(end = 4.dp)) {
                    Column(Modifier.padding(Spacing.sm), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🏆 Best Day", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text(it.takeLast(5), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
            state.worstDay?.let {
                Card(shape = CardShape, elevation = CardDefaults.cardElevation(3.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFEF4444).copy(alpha = 0.1f).compositeOver(MaterialTheme.colorScheme.surface)), modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                    Column(Modifier.padding(Spacing.sm), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("📉 Weakest Day", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text(it.takeLast(5), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreBar(label: String, score: Int, color: Color) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text("$score/100", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { score / 100f },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = color.copy(alpha = 0.15f),
        )
    }
}
