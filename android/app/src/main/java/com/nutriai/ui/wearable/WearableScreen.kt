package com.nutriai.ui.wearable

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.nutriai.data.health.HealthConnectManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WearableState(
    val loading: Boolean = true,
    val available: Boolean = false,
    val connected: Boolean = false,
    val steps: Long = 0,
    val heartRate: Int? = null,
    val sleepHours: Double? = null,
    val bp: Pair<Int, Int>? = null,
    val spo2: Int? = null,
    val temp: Double? = null,
    val extras: HealthConnectManager.Extras = HealthConnectManager.Extras(),
    val dailySteps: Map<String, Long> = emptyMap(),
)

@HiltViewModel
class WearableViewModel @Inject constructor(
    private val hc: HealthConnectManager,
) : ViewModel() {
    var state by mutableStateOf(WearableState())
        private set

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            state = state.copy(loading = true)
            val avail = hc.isAvailable()
            val connected = if (avail) hc.hasStepPermission() else false
            val steps = if (connected) hc.readTodaySteps() else 0
            val hr = if (connected) hc.readLatestHeartRate() else null
            val sleep = if (connected) hc.readLastSleepHours() else null
            val bp = if (connected) hc.readLatestBloodPressure() else null
            val spo2 = if (connected) hc.readLatestOxygenSaturation() else null
            val temp = if (connected) hc.readLatestBodyTemperature() else null
            val extras = if (connected) hc.readExtras() else HealthConnectManager.Extras()
            val daily = if (connected) hc.readDailySteps(7) else emptyMap()
            state = WearableState(
                loading = false,
                available = avail,
                connected = connected,
                steps = steps,
                heartRate = hr,
                sleepHours = sleep,
                bp = bp,
                spo2 = spo2,
                temp = temp,
                extras = extras,
                dailySteps = daily,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WearableScreen(viewModel: WearableViewModel = hiltViewModel()) {
    val s = viewModel.state

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        if (s.loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Column
        }

        if (!s.available) {
            StatusCard("Health Connect not available", "Install Google Health Connect from Play Store to sync wearable data.", Color(0xFFFFA726))
            return@Column
        }

        if (!s.connected) {
            StatusCard("Wearable not connected", "Go to Settings → Connect Health Connect to sync steps, heart rate, sleep and more from your watch/band.", Color(0xFF42A5F5))
            return@Column
        }

        Text("Wearable Dashboard", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MetricCard("🚶", "Steps", "${s.steps}", Color(0xFF4CAF50))
            MetricCard("❤️", "Heart Rate", s.heartRate?.let { "$it bpm" } ?: "—", Color(0xFFE53935))
            MetricCard("😴", "Sleep", s.sleepHours?.let { "${it}h" } ?: "—", Color(0xFF7E57C2))
            MetricCard("🩺", "Blood Pressure", s.bp?.let { "${it.first}/${it.second}" } ?: "—", Color(0xFFEF5350))
            MetricCard("🫁", "SpO2", s.spo2?.let { "$it%" } ?: "—", Color(0xFF42A5F5))
            MetricCard("🌡️", "Temperature", s.temp?.let { "$it°C" } ?: "—", Color(0xFFFF7043))
        }

        if (s.extras.any) {
            Spacer(Modifier.height(20.dp))
            Text("Activity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                s.extras.distanceKm?.let { MetricCard("📏", "Distance", "%.1f km".format(it), Color(0xFF26A69A)) }
                s.extras.caloriesBurned?.let { MetricCard("🔥", "Calories", "$it kcal", Color(0xFFFF7043)) }
                s.extras.exerciseSessions?.let { MetricCard("💪", "Sessions", "$it", Color(0xFF5C6BC0)) }
                s.extras.exerciseMinutes?.let { MetricCard("⏱️", "Active", "$it min", Color(0xFF66BB6A)) }
                s.extras.restingHr?.let { MetricCard("💓", "Resting HR", "$it bpm", Color(0xFFEC407A)) }
                s.extras.weightKg?.let { MetricCard("⚖️", "Weight", "%.1f kg".format(it), Color(0xFF8D6E63)) }
                s.extras.heightCm?.let { MetricCard("📐", "Height", "%.0f cm".format(it), Color(0xFF78909C)) }
                s.extras.bmrKcal?.let { MetricCard("🧬", "BMR", "$it kcal", Color(0xFFAB47BC)) }
            }
        }

        if (s.dailySteps.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            Text("Steps This Week", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            StepsChart(s.dailySteps)
        }

        Spacer(Modifier.height(24.dp))
        Text(
            "Data synced from Health Connect. Connect your smartwatch or fitness band (Fastrack, boAt, Noise, Fitbit, Wear OS) to Health Connect for automatic sync.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StatusCard(title: String, desc: String, color: Color) {
    Card(
        Modifier.fillMaxWidth().padding(32.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.12f)),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
            Spacer(Modifier.height(8.dp))
            Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MetricCard(emoji: String, label: String, value: String, color: Color) {
    Card(
        modifier = Modifier.width(160.dp).animateContentSize(),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.08f)),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(emoji, fontSize = 24.sp)
                Spacer(Modifier.width(8.dp))
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(8.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
private fun StepsChart(daily: Map<String, Long>) {
    val sorted = daily.entries.sortedBy { it.key }
    val max = sorted.maxOfOrNull { it.value } ?: 1L
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom,
        ) {
            sorted.forEach { (date, steps) ->
                val frac = (steps.toFloat() / max).coerceIn(0.05f, 1f)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${steps / 1000}k", style = MaterialTheme.typography.labelSmall, fontSize = 9.sp)
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier
                            .width(28.dp)
                            .height((frac * 80).dp)
                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                            .background(Color(0xFF4CAF50).copy(alpha = 0.7f)),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(date.takeLast(2), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
