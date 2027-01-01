package com.nutriai.ui.schedule

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.nutriai.data.AppRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@HiltViewModel
class WaterTrackerViewModel @Inject constructor(val repository: AppRepository) : ViewModel()

@Composable
fun WaterTrackerScreen(viewModel: WaterTrackerViewModel = hiltViewModel()) {
    val scope = rememberCoroutineScope()
    var totalMl by remember { mutableIntStateOf(0) }
    var targetMl by remember { mutableIntStateOf(3000) }
    val logs = remember { mutableStateListOf<Pair<String, Int>>() }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var successMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.repository.latestCalc().getOrNull()?.let {
            targetMl = it.waterMl.toInt().takeIf { w -> w > 0 } ?: 3000
        }
    }

    LaunchedEffect(successMsg) {
        if (successMsg != null) { kotlinx.coroutines.delay(2000); successMsg = null }
    }

    val progress by animateFloatAsState(
        targetValue = (totalMl.toFloat() / targetMl).coerceIn(0f, 1f),
        animationSpec = tween(600),
        label = "water",
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text("💧 Water Tracker", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            if (errorMsg != null) {
                androidx.compose.material3.Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("⚠️ $errorMsg", Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall) }
                Spacer(Modifier.height(4.dp))
            }
            if (successMsg != null) {
                androidx.compose.material3.Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("✅ $successMsg", Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.bodySmall) }
                Spacer(Modifier.height(4.dp))
            }
        }

        // Ring
        item {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                val primary = MaterialTheme.colorScheme.primary
                val track = MaterialTheme.colorScheme.surfaceVariant
                Canvas(Modifier.size(200.dp)) {
                    val strokeWidth = 20.dp.toPx()
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    val topLeft = Offset(strokeWidth / 2, strokeWidth / 2)
                    drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(strokeWidth, cap = StrokeCap.Round))
                    drawArc(primary, -90f, 360f * progress, false, topLeft, arcSize, style = Stroke(strokeWidth, cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${totalMl}ml", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("of ${targetMl}ml", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val glasses = totalMl / 250
                    Text("🥛 $glasses glasses", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        // Quick add buttons
        item {
            Text("Quick Add", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf(150 to "🥛 Glass", 250 to "🫗 Cup", 500 to "🍶 Bottle", 750 to "🧴 Large").forEach { (ml, label) ->
                    FilledTonalButton(
                        onClick = {
                            loading = true; errorMsg = null
                            scope.launch {
                                val r = viewModel.repository.logWater(ml)
                                if (r.isSuccess) {
                                    totalMl += ml
                                    logs.add(0, LocalTime.now().format(DateTimeFormatter.ofPattern("hh:mm a")) to ml)
                                    successMsg = "+${ml}ml logged"
                                } else {
                                    errorMsg = "Failed to log — will sync when online"
                                    totalMl += ml
                                    logs.add(0, LocalTime.now().format(DateTimeFormatter.ofPattern("hh:mm a")) to ml)
                                }
                                loading = false
                            }
                        },
                        enabled = !loading,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(label.substringBefore(" "), fontSize = 20.sp)
                            Text("${ml}ml", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Custom
        item {
            var customMl by remember { mutableIntStateOf(200) }
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f).compositeOver(MaterialTheme.colorScheme.surface)),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("Custom Amount", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { customMl = (customMl - 50).coerceAtLeast(50) }) { Text("-") }
                        Spacer(Modifier.width(12.dp))
                        Text("${customMl}ml", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                        Spacer(Modifier.width(12.dp))
                        OutlinedButton(onClick = { customMl += 50 }) { Text("+") }
                        Spacer(Modifier.width(12.dp))
                        Button(onClick = {
                            loading = true
                            scope.launch {
                                viewModel.repository.logWater(customMl)
                                totalMl += customMl
                                logs.add(0, LocalTime.now().format(DateTimeFormatter.ofPattern("hh:mm a")) to customMl)
                                loading = false
                            }
                        }) { Text("Add") }
                    }
                }
            }
        }

        // Hydration tips
        item {
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f).compositeOver(MaterialTheme.colorScheme.surface)),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("💡 Hydration Tips", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("• Drink warm water on empty stomach (morning)", style = MaterialTheme.typography.bodySmall)
                    Text("• Jeera water after meals aids digestion", style = MaterialTheme.typography.bodySmall)
                    Text("• Avoid water during meals — 30 min before/after", style = MaterialTheme.typography.bodySmall)
                    Text("• Coconut water post-workout for electrolytes", style = MaterialTheme.typography.bodySmall)
                    Text("• Add lemon/cucumber for taste without calories", style = MaterialTheme.typography.bodySmall)
                    if (totalMl < targetMl / 2) {
                        Spacer(Modifier.height(4.dp))
                        Text("⚠️ You're behind — drink up!", color = Color(0xFFFF6B35), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Today's log
        if (logs.isNotEmpty()) {
            item {
                Text("Today's Log", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            items(logs) { (time, ml) ->
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("🕐 $time", style = MaterialTheme.typography.bodyMedium)
                        Text("+${ml}ml", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
