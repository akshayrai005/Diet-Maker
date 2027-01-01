@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.nutriai.ui.move

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import com.nutriai.ui.components.Card
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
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

private val Sharp = RoundedCornerShape(14.dp)

data class ExHistoryEntry(
    val date: String,
    val sets: Int,
    val reps: Int,
    val weightKg: Double,
    val volume: Double = weightKg * sets * reps,
)

data class ExHistoryState(
    val loading: Boolean = true,
    val exercises: List<String> = emptyList(),
    val selected: String? = null,
    val history: List<ExHistoryEntry> = emptyList(),
    val error: String? = null,
)

@HiltViewModel
class ExerciseHistoryViewModel @Inject constructor(
    private val repository: AppRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(ExHistoryState())
    val state: StateFlow<ExHistoryState> = _state.asStateFlow()

    init { loadExerciseNames() }

    private fun loadExerciseNames() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true)
            repository.exerciseLogHistory().fold(
                onSuccess = { data ->
                    val names = data["exerciseNames"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull } ?: emptyList()
                    _state.value = _state.value.copy(loading = false, exercises = names)
                },
                onFailure = { _state.value = _state.value.copy(loading = false, error = it.message) },
            )
        }
    }

    fun selectExercise(name: String) {
        _state.value = _state.value.copy(selected = name, loading = true)
        viewModelScope.launch {
            repository.exerciseLogForName(name).fold(
                onSuccess = { data ->
                    val entries = data.mapNotNull { item ->
                        ExHistoryEntry(
                            date = item["date"]?.jsonPrimitive?.contentOrNull ?: "",
                            sets = item["sets"]?.jsonPrimitive?.intOrNull ?: 0,
                            reps = item["reps"]?.jsonPrimitive?.intOrNull ?: 0,
                            weightKg = item["weightKg"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                        )
                    }
                    _state.value = _state.value.copy(loading = false, history = entries)
                },
                onFailure = { _state.value = _state.value.copy(loading = false, error = it.message) },
            )
        }
    }
}

@Composable
fun ExerciseHistoryScreen(vm: ExerciseHistoryViewModel = hiltViewModel()) {
    val state by vm.state.collectAsState()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Text("📈 Exercise History", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Track your progression per exercise", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        if (state.loading && state.selected == null) {
            CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally).padding(Spacing.xl))
        }

        if (state.exercises.isNotEmpty() || state.selected != null) {
            var expanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                OutlinedTextField(
                    value = state.selected ?: "Select exercise...",
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    state.exercises.forEach { name ->
                        DropdownMenuItem(
                            text = { Text(name) },
                            onClick = { vm.selectExercise(name); expanded = false },
                        )
                    }
                }
            }
        }

        if (state.selected != null && !state.loading && state.history.isNotEmpty()) {
            val history = state.history
            val maxWeight = history.maxOf { it.weightKg }
            val maxVolume = history.maxOf { it.volume }
            val maxReps = history.maxOf { it.reps }

            Card(shape = Sharp, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(Spacing.md).fillMaxWidth()) {
                    Text("🏆 Personal Records", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(Spacing.sm))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        PRChip("Heaviest", "${String.format("%.1f", maxWeight)} kg")
                        PRChip("Most reps", "$maxReps")
                        PRChip("Max volume", "${String.format("%.0f", maxVolume)} kg")
                    }
                }
            }

            if (history.size >= 2) {
                Card(shape = Sharp, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(Spacing.md)) {
                        Text("📊 Weight Progression", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(Spacing.sm))
                        val lineColor = MaterialTheme.colorScheme.primary
                        val dotColor = MaterialTheme.colorScheme.primary
                        Canvas(Modifier.fillMaxWidth().height(150.dp)) {
                            val w = size.width
                            val h = size.height
                            val pad = 8.dp.toPx()
                            val minW = history.minOf { it.weightKg }
                            val maxW = history.maxOf { it.weightKg }
                            val range = (maxW - minW).coerceAtLeast(1.0)
                            val stepX = (w - pad * 2) / (history.size - 1).coerceAtLeast(1)

                            val path = Path()
                            history.forEachIndexed { i, e ->
                                val x = pad + i * stepX
                                val y = h - pad - ((e.weightKg - minW) / range * (h - pad * 2)).toFloat()
                                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                drawCircle(dotColor, 4.dp.toPx(), Offset(x, y))
                            }
                            drawPath(path, lineColor, style = Stroke(2.dp.toPx()))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(history.first().date.takeLast(5), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(history.last().date.takeLast(5), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            Card(shape = Sharp, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("📋 Session Log", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    history.reversed().forEach { e ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(e.date.takeLast(10), style = MaterialTheme.typography.bodySmall)
                            Text("${e.sets}×${e.reps} @ ${String.format("%.1f", e.weightKg)}kg", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text("vol: ${String.format("%.0f", e.volume)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if (state.error != null) {
            Text("⚠️ ${state.error}", color = MaterialTheme.colorScheme.error)
        }
        if (state.exercises.isEmpty() && !state.loading) {
            Text("No exercise logs yet. Start logging workouts to see your history here!", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PRChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
    }
}
