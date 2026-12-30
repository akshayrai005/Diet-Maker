package com.nutriai.ui.move

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nutriai.ui.theme.BrandGreen
import com.nutriai.ui.theme.Spacing
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.RectangleShape as Sharp

private data class TimerPreset(val seconds: Int, val label: String)

private val PRESETS = listOf(
    TimerPreset(30, "30s"),
    TimerPreset(60, "1m"),
    TimerPreset(90, "1m 30s"),
    TimerPreset(120, "2m"),
    TimerPreset(180, "3m"),
)

private enum class ExerciseType(val label: String, val suggestedSeconds: Int, val description: String) {
    COMPOUND("Compound", 120, "Bench, Squat, Deadlift, OHP — 90-180s"),
    ISOLATION("Isolation", 75, "Curls, Laterals, Flyes — 60-90s"),
    ABS("Abs / Core", 35, "Crunches, Planks, Leg raises — 30-45s"),
    HIIT("HIIT / Circuit", 20, "Burpees, Jumping — 15-30s"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RestTimerScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var totalSeconds by remember { mutableIntStateOf(90) }
    var remainingSeconds by remember { mutableIntStateOf(0) }
    var isRunning by remember { mutableStateOf(false) }
    var isDone by remember { mutableStateOf(false) }
    var selectedType by remember { mutableStateOf<ExerciseType?>(null) }

    LaunchedEffect(isRunning, remainingSeconds) {
        if (isRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
        } else if (isRunning && remainingSeconds == 0) {
            isRunning = false
            isDone = true
            vibrateDevice(context)
        }
    }

    val progress by animateFloatAsState(
        targetValue = if (totalSeconds > 0 && isRunning) remainingSeconds.toFloat() / totalSeconds else if (isDone) 0f else 1f,
        animationSpec = tween(300),
        label = "progress",
    )

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Exercise type selector
        Card(
            shape = Sharp,
            elevation = CardDefaults.cardElevation(2.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(Modifier.padding(Spacing.md)) {
                Text("🏋️ Exercise Type", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text("Auto-suggests rest time", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(Spacing.sm))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    ExerciseType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                selectedType = type
                                totalSeconds = type.suggestedSeconds
                                if (!isRunning) {
                                    remainingSeconds = type.suggestedSeconds
                                    isDone = false
                                }
                            },
                            label = { Text(type.label, style = MaterialTheme.typography.bodySmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandGreen.copy(alpha = 0.15f),
                                selectedLabelColor = BrandGreen,
                            ),
                        )
                    }
                }
                selectedType?.let {
                    Text(it.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = Spacing.xs))
                }
            }
        }

        Spacer(Modifier.height(Spacing.lg))

        // Time presets
        Card(
            shape = Sharp,
            elevation = CardDefaults.cardElevation(2.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(Modifier.padding(Spacing.md), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("⏱️ Rest Duration", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(Spacing.sm))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    PRESETS.forEach { preset ->
                        FilterChip(
                            selected = totalSeconds == preset.seconds && !isRunning,
                            onClick = {
                                totalSeconds = preset.seconds
                                remainingSeconds = preset.seconds
                                isRunning = false
                                isDone = false
                            },
                            label = { Text(preset.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(Spacing.xl))

        // Circular timer
        val ringColor = when {
            isDone -> Color(0xFFFF7B6B)
            isRunning -> BrandGreen
            else -> MaterialTheme.colorScheme.primary
        }
        val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)

        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(220.dp)) {
            Canvas(Modifier.size(200.dp)) {
                val strokeWidth = 12.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2, strokeWidth / 2)
                drawArc(trackColor, 0f, 360f, false, topLeft, arcSize, style = Stroke(strokeWidth, cap = StrokeCap.Round))
                drawArc(ringColor, -90f, 360f * progress, false, topLeft, arcSize, style = Stroke(strokeWidth, cap = StrokeCap.Round))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val mins = remainingSeconds / 60
                val secs = remainingSeconds % 60
                Text(
                    if (isDone) "Done!" else String.format("%d:%02d", mins, secs),
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDone) Color(0xFFFF7B6B) else MaterialTheme.colorScheme.onSurface,
                )
                if (!isRunning && !isDone) {
                    Text("of ${totalSeconds / 60}m ${totalSeconds % 60}s", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Spacer(Modifier.height(Spacing.xl))

        // Control buttons
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            if (isRunning) {
                OutlinedButton(onClick = {
                    isRunning = false
                    isDone = false
                    remainingSeconds = totalSeconds
                }) { Text("⏹ Skip") }
                Button(onClick = {
                    remainingSeconds += 30
                    totalSeconds += 30
                }, colors = ButtonDefaults.buttonColors(containerColor = BrandGreen)) { Text("+30s") }
            } else {
                Button(
                    onClick = {
                        if (isDone || remainingSeconds == 0) remainingSeconds = totalSeconds
                        isRunning = true
                        isDone = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                    modifier = Modifier.height(56.dp),
                ) {
                    Text(if (isDone) "🔄 Restart" else "▶ Start", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(Spacing.xl))

        // Tips
        Card(
            shape = Sharp,
            elevation = CardDefaults.cardElevation(2.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(Modifier.padding(Spacing.md)) {
                Text("💡 Rest Tips", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(Spacing.xs))
                listOf(
                    "Strength (1-5 reps) → 3-5 min rest",
                    "Hypertrophy (6-12 reps) → 60-120s rest",
                    "Endurance (12+ reps) → 30-60s rest",
                    "Supersets → 0s between, 90s after pair",
                    "Don't scroll phone — stay focused 💪",
                ).forEach {
                    Text("• $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

private fun vibrateDevice(context: Context) {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            mgr?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            vibrator?.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    } catch (_: Exception) {}
}
