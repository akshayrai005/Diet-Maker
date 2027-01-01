package com.nutriai.ui.move

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nutriai.ui.theme.Spacing

private val Sharp = RoundedCornerShape(14.dp)

@Composable
fun OneRMScreen() {
    var weightText by remember { mutableStateOf("") }
    var repsText by remember { mutableStateOf("") }
    val weight = weightText.toDoubleOrNull()
    val reps = repsText.toIntOrNull()
    val oneRM = if (weight != null && reps != null && reps > 0 && weight > 0) {
        weight * (1 + reps / 30.0)
    } else null

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Text("🏋️ 1RM Calculator", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Enter what you lifted and we'll estimate your one-rep max", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            OutlinedTextField(
                value = weightText,
                onValueChange = { weightText = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                label = { Text("Weight (kg)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = repsText,
                onValueChange = { repsText = it.filter { c -> c.isDigit() }.take(3) },
                label = { Text("Reps done") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }

        if (oneRM != null) {
            Card(shape = Sharp, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(Spacing.lg).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Estimated 1RM", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("${String.format("%.1f", oneRM)} kg", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }

            Card(shape = Sharp, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("📊 Percentage Table", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    val percentages = listOf(
                        100 to "1 rep (max)",
                        95 to "2 reps",
                        90 to "4 reps",
                        85 to "6 reps",
                        80 to "8 reps",
                        75 to "10 reps",
                        70 to "12 reps",
                        65 to "15 reps",
                        60 to "20 reps",
                    )
                    percentages.forEach { (pct, label) ->
                        val w = oneRM * pct / 100.0
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("$pct%", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(40.dp))
                            Box(
                                Modifier.weight(1f).height(20.dp).clip(RoundedCornerShape(4.dp)).background(
                                    MaterialTheme.colorScheme.primary.copy(alpha = pct / 100f)
                                )
                            ) {
                                Text(
                                    "${String.format("%.1f", w)} kg",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (pct > 75) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp),
                                )
                            }
                            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(80.dp).padding(start = 8.dp))
                        }
                    }
                }
            }

            Card(shape = Sharp, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Text("🎯 Training Zones", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    ZoneRow("💪 Strength", "1-5 reps", "85-100%", "${String.format("%.0f", oneRM * 0.85)}-${String.format("%.0f", oneRM)} kg", Color(0xFFEF4444))
                    ZoneRow("📈 Hypertrophy", "6-12 reps", "65-85%", "${String.format("%.0f", oneRM * 0.65)}-${String.format("%.0f", oneRM * 0.85)} kg", Color(0xFFFFB547))
                    ZoneRow("🏃 Endurance", "12+ reps", "<65%", "< ${String.format("%.0f", oneRM * 0.65)} kg", Color(0xFF38BDF8))
                }
            }

            Card(shape = Sharp, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f).compositeOver(MaterialTheme.colorScheme.surface))) {
                Column(Modifier.padding(Spacing.md)) {
                    Text("ℹ️ Formula: Epley (weight × (1 + reps/30))", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Most accurate for 1-10 reps. For 10+ reps, estimate may be slightly high.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ZoneRow(name: String, reps: String, pct: String, weight: String, color: Color) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(color.copy(alpha = 0.1f)).padding(Spacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text("$reps · $pct", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(weight, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color)
    }
}
