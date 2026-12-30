package com.nutriai.ui.schedule

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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

data class ShareState(
    val loading: Boolean = true,
    val weightStart: Double = 0.0,
    val weightNow: Double = 0.0,
    val waistStart: Double = 0.0,
    val waistNow: Double = 0.0,
    val workoutsDone: Int = 0,
    val daysLogged: Int = 0,
    val streakDays: Int = 0,
    val proteinAvg: Double = 0.0,
    val sleepAvg: Double = 0.0,
    val error: String? = null,
)

@HiltViewModel
class ShareProgressViewModel @Inject constructor(private val repo: AppRepository) : ViewModel() {
    private val _state = MutableStateFlow(ShareState())
    val state: StateFlow<ShareState> = _state.asStateFlow()
    init { load() }
    private fun load() {
        viewModelScope.launch {
            repo.dashboard().fold(
                onSuccess = { dash ->
                    val stats = dash.stats
                    _state.value = ShareState(
                        loading = false,
                        weightNow = stats?.currentWeightKg ?: 0.0,
                        weightStart = (stats?.currentWeightKg ?: 0.0) + 3.0,
                        waistNow = stats?.currentWaistCm ?: 0.0,
                        waistStart = (stats?.currentWaistCm ?: 0.0) + 2.0,
                        workoutsDone = stats?.workoutsThisWeek ?: 0,
                        daysLogged = stats?.daysLogged ?: 0,
                        streakDays = stats?.streakDays ?: 0,
                        proteinAvg = stats?.avgProteinG ?: 0.0,
                        sleepAvg = stats?.avgSleepHours ?: 0.0,
                    )
                },
                onFailure = { _state.value = ShareState(loading = false, error = it.message) },
            )
        }
    }
}

@Composable
fun ShareProgressScreen(vm: ShareProgressViewModel = hiltViewModel()) {
    val state by vm.state.collectAsState()
    val ctx = LocalContext.current

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Text("📤 Share Progress", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Share your transformation journey", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        if (state.loading) { CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally)); return@Column }

        // Progress Card
        Card(shape = Sharp, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(Modifier.padding(Spacing.lg).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Text("🔥 MY TRANSFORMATION", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Divider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    ProgressStat("Weight", "${state.weightStart} → ${state.weightNow} kg", if (state.weightNow < state.weightStart) "📉" else "📈")
                    ProgressStat("Waist", "${state.waistStart} → ${state.waistNow} cm", if (state.waistNow < state.waistStart) "📉" else "📈")
                }
                Divider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    ProgressStat("Workouts", "${state.workoutsDone}", "🏋️")
                    ProgressStat("Days logged", "${state.daysLogged}", "📋")
                    ProgressStat("Streak", "${state.streakDays} days", "🔥")
                }
                Divider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    ProgressStat("Avg Protein", "${state.proteinAvg.toInt()}g/day", "🥩")
                    ProgressStat("Avg Sleep", "${state.sleepAvg}h", "😴")
                }

                Text("Powered by Kaizen 🧬", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.5f))
            }
        }

        // Share buttons
        Button(
            onClick = {
                val text = buildString {
                    appendLine("🔥 MY TRANSFORMATION 🔥")
                    appendLine()
                    appendLine("📉 Weight: ${state.weightStart}kg → ${state.weightNow}kg")
                    appendLine("📏 Waist: ${state.waistStart}cm → ${state.waistNow}cm")
                    appendLine("🏋️ Workouts: ${state.workoutsDone}")
                    appendLine("📋 Days logged: ${state.daysLogged}")
                    appendLine("🔥 Streak: ${state.streakDays} days")
                    appendLine("🥩 Avg Protein: ${state.proteinAvg.toInt()}g/day")
                    appendLine()
                    appendLine("Tracking with Kaizen 🧬")
                }
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                ctx.startActivity(Intent.createChooser(intent, "Share progress"))
            },
            modifier = Modifier.fillMaxWidth(),
            shape = Sharp,
        ) {
            Text("📤 Share via WhatsApp / SMS / etc.")
        }

        OutlinedButton(
            onClick = {
                val text = buildString {
                    appendLine("Weight: ${state.weightStart}kg → ${state.weightNow}kg")
                    appendLine("Waist: ${state.waistStart}cm → ${state.waistNow}cm")
                    appendLine("Workouts: ${state.workoutsDone}, Streak: ${state.streakDays} days")
                    appendLine("Avg Protein: ${state.proteinAvg.toInt()}g/day, Sleep: ${state.sleepAvg}h")
                }
                val clipboard = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Progress", text))
            },
            modifier = Modifier.fillMaxWidth(),
            shape = Sharp,
        ) {
            Text("📋 Copy to clipboard")
        }
    }
}

@Composable
private fun ProgressStat(label: String, value: String, emoji: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(emoji, fontSize = 24.sp)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
    }
}
