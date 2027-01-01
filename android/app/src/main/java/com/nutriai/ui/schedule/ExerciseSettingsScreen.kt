package com.nutriai.ui.schedule

import androidx.compose.ui.graphics.compositeOver

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.nutriai.data.AppRepository
import com.nutriai.notifications.ReminderPrefs
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ExerciseSettingsViewModel @Inject constructor(
    val repository: AppRepository,
    val reminderPrefs: ReminderPrefs,
) : ViewModel()

@Composable
fun ExerciseSettingsScreen(viewModel: ExerciseSettingsViewModel = hiltViewModel()) {
    val scope = rememberCoroutineScope()
    var workoutHour by remember { mutableIntStateOf(17) }
    var workoutMinute by remember { mutableIntStateOf(30) }
    var restDayReminder by remember { mutableStateOf(true) }
    var autoDeload by remember { mutableStateOf(true) }
    var defaultRestSec by remember { mutableFloatStateOf(90f) }
    val restDays = remember { mutableStateListOf<String>() }
    val allDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    LaunchedEffect(Unit) {
        val (h, m) = viewModel.reminderPrefs.workoutTime()
        workoutHour = h
        workoutMinute = m
    }

    Column(
        Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("⚙️ Exercise Settings", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

        // Workout time
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f).compositeOver(MaterialTheme.colorScheme.surface))) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("🕐 Workout Time", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Your meals and supplements will be timed around this", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Hour:", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = workoutHour.toFloat(),
                        onValueChange = { workoutHour = it.toInt() },
                        valueRange = 5f..22f,
                        steps = 16,
                        modifier = Modifier.weight(1f),
                    )
                    Text("${workoutHour.toString().padStart(2, '0')}:${workoutMinute.toString().padStart(2, '0')}", fontWeight = FontWeight.Bold)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Min:", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = workoutMinute.toFloat(),
                        onValueChange = {
                            workoutMinute = (it.toInt() / 15) * 15
                            scope.launch {
                                viewModel.reminderPrefs.setWorkoutTime(workoutHour, workoutMinute)
                                viewModel.repository.replanForWorkoutTime()
                            }
                        },
                        valueRange = 0f..45f,
                        steps = 2,
                        modifier = Modifier.weight(1f),
                    )
                }
                val slot = when {
                    workoutHour < 11 -> "🌅 Morning session — pre-workout meal at ${workoutHour - 1}:00"
                    workoutHour < 16 -> "☀️ Afternoon session — lunch adjusted before workout"
                    workoutHour < 20 -> "🌆 Evening session — post-workout dinner by ${workoutHour + 2}:00"
                    else -> "🌙 Late session — keep dinner light"
                }
                Text(slot, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }

        // Rest days
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f).compositeOver(MaterialTheme.colorScheme.surface))) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("🛋️ Rest Days", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Select your preferred rest days (AI will plan around them)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    allDays.forEach { day ->
                        val on = day in restDays
                        androidx.compose.foundation.layout.Box(
                            Modifier.weight(1f).height(40.dp)
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                                .background(if (on) androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(androidx.compose.ui.graphics.Color(0xFFE91E63), androidx.compose.ui.graphics.Color(0xFF7B1FA2))) else androidx.compose.ui.graphics.SolidColor(androidx.compose.ui.graphics.Color.White))
                                .clickable { if (on) restDays.remove(day) else restDays.add(day) },
                            contentAlignment = Alignment.Center,
                        ) { Text(day, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (on) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color(0xFF374151), maxLines = 1) }
                    }
                }
                if (restDays.isEmpty()) Text("💡 Recommended: 2 rest days per week (e.g. Wed + Sun)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
            }
        }

        // Default rest between sets
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f).compositeOver(MaterialTheme.colorScheme.surface))) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("⏱️ Default Rest Between Sets", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Slider(
                        value = defaultRestSec,
                        onValueChange = { defaultRestSec = it },
                        valueRange = 30f..300f,
                        steps = 8,
                        modifier = Modifier.weight(1f),
                    )
                    Text("${defaultRestSec.toInt()}s", fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
                }
                val tip = when {
                    defaultRestSec < 60 -> "⚡ Short rest — good for fat burn and endurance"
                    defaultRestSec < 120 -> "💪 Moderate — ideal for hypertrophy (muscle growth)"
                    else -> "🏋️ Long rest — best for heavy strength work"
                }
                Text(tip, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }

        // Toggles
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f).compositeOver(MaterialTheme.colorScheme.surface))) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("🔧 Preferences", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Rest day reminders", style = MaterialTheme.typography.bodyMedium)
                        Text("Notify on rest days to stretch/walk", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = restDayReminder, onCheckedChange = { restDayReminder = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Auto deload weeks", style = MaterialTheme.typography.bodyMedium)
                        Text("Reduce volume every 4-6 weeks automatically", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = autoDeload, onCheckedChange = { autoDeload = it })
                }
            }
        }

        Spacer(Modifier.height(32.dp))
    }
}
