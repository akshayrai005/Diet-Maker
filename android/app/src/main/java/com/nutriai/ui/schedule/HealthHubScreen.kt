package com.nutriai.ui.schedule

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.nutriai.data.AppRepository
import com.nutriai.data.remote.dto.*
import com.nutriai.ui.theme.Spacing
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HealthHubState(
    val tab: Int = 0,
    val comeback: ComebackPlan? = null,
    val sickDay: SickDayPlan? = null,
    val femalePlan: FemalePlanResponse? = null,
    val loading: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class HealthHubViewModel @Inject constructor(private val repo: AppRepository) : ViewModel() {
    private val _state = MutableStateFlow(HealthHubState())
    val state = _state.asStateFlow()

    fun loadComeback() {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            repo.comebackPlan().onSuccess { _state.value = _state.value.copy(comeback = it, loading = false) }
                .onFailure { _state.value = _state.value.copy(error = it.message, loading = false) }
        }
    }

    fun loadSickDay(location: String, days: Int, fever: Boolean) {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            repo.sickDayPlan(SickDayRequest(location, days, fever))
                .onSuccess { _state.value = _state.value.copy(sickDay = it, loading = false) }
                .onFailure { _state.value = _state.value.copy(error = it.message, loading = false) }
        }
    }

    fun loadFemalePlan(cycleDay: Int? = null) {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            repo.femalePlan(cycleDay, "bands")
                .onSuccess { _state.value = _state.value.copy(femalePlan = it, loading = false) }
                .onFailure { _state.value = _state.value.copy(error = it.message, loading = false) }
        }
    }

    fun setTab(t: Int) { _state.value = _state.value.copy(tab = t) }
}

@Composable
fun HealthHubScreen(vm: HealthHubViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = Spacing.screenHorizontal),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        contentPadding = PaddingValues(vertical = Spacing.md),
    ) {
        item {
            Text("🏥 Health Hub", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            Text("Comeback • Sick Day • Female Plan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(Spacing.sm))
        }

        // Tab selector
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("🔄 Comeback", "🤒 Sick Day", "👩 Female Plan").forEachIndexed { i, label ->
                    val active = selectedTab == i
                    Card(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { selectedTab = i },
                        colors = CardDefaults.cardColors(containerColor = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(label, Modifier.padding(10.dp).fillMaxWidth(), style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
            }
        }

        if (s.loading) {
            item { Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
        }

        s.error?.let { item { Text("⚠️ $it", color = MaterialTheme.colorScheme.error) } }

        when (selectedTab) {
            0 -> { // Comeback
                item {
                    Button(onClick = { vm.loadComeback() }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Text("Check my comeback status")
                    }
                }
                s.comeback?.let { cb ->
                    item { ComebackCard(cb) }
                    items(cb.dailyPlan) { day -> ComebackDayCard(day) }
                    if (cb.nutritionAdjustments.isNotEmpty()) item { BulletSection("🍽️ Nutrition during comeback", cb.nutritionAdjustments, Color(0xFF388E3C)) }
                    if (cb.warnings.isNotEmpty()) item { BulletSection("⚠️ Watch out", cb.warnings, Color(0xFFE65100)) }
                }
            }
            1 -> { // Sick Day
                item { SickDaySelector(onSelect = { loc, days, fever -> vm.loadSickDay(loc, days, fever) }) }
                s.sickDay?.let { sd ->
                    item { SickDayCard(sd) }
                    item { BulletSection("✅ Eat more", sd.nutritionPlan.eatMore, Color(0xFF388E3C)) }
                    item { BulletSection("🚫 Avoid", sd.nutritionPlan.avoid, Color(0xFFD32F2F)) }
                    item { BulletSection("💊 Supplements", sd.nutritionPlan.supplements, Color(0xFF1565C0)) }
                    if (sd.nutritionPlan.meals.isNotEmpty()) {
                        item { Text("🍽️ Sick Day Meals", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
                        items(sd.nutritionPlan.meals) { m ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Text(m.time, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(70.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(m.meal, style = MaterialTheme.typography.bodySmall)
                                    Text(m.why, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    item { BulletSection("💡 Recovery tips", sd.recoveryTips, Color(0xFF4527A0)) }
                    item { BulletSection("🏥 See a doctor if", sd.whenToSeeDoctor, Color(0xFFD32F2F)) }
                    if (sd.returnProtocol.steps.isNotEmpty()) item { BulletSection("🔄 Return to training", sd.returnProtocol.steps, Color(0xFF1565C0)) }
                }
            }
            2 -> { // Female Plan
                item {
                    var cycleDay by remember { mutableStateOf("") }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            cycleDay, { cycleDay = it.filter { c -> c.isDigit() } },
                            label = { Text("Cycle day (1-28)") }, singleLine = true,
                            modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp),
                        )
                        Button(onClick = { vm.loadFemalePlan(cycleDay.toIntOrNull()) }, shape = RoundedCornerShape(12.dp)) {
                            Text("Get plan")
                        }
                    }
                }
                s.femalePlan?.let { fp ->
                    // Diet summary
                    item {
                        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFCE4EC))) {
                            Column(Modifier.padding(Spacing.md)) {
                                Text("🍽️ ${fp.firstName}'s Daily Diet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFFC2185B))
                                Text("${fp.diet.dailyKcal} kcal · P:${fp.diet.proteinG}g · C:${fp.diet.carbG}g · F:${fp.diet.fatG}g", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(8.dp))
                                fp.diet.meals.forEach { m ->
                                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                        Text("${m.time}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(65.dp), color = Color(0xFFC2185B))
                                        Text(m.meal, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                        Text("${m.proteinG}g P", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                    if (fp.diet.tips.isNotEmpty()) item { BulletSection("💡 Tips", fp.diet.tips, Color(0xFFC2185B)) }
                    if (fp.diet.avoid.isNotEmpty()) item { BulletSection("🚫 Avoid", fp.diet.avoid, Color(0xFFD32F2F)) }

                    // Weekly workout
                    item { Text("🏋️‍♀️ Weekly Home Workout", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
                    items(fp.workout) { day ->
                        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))) {
                            Column(Modifier.padding(Spacing.sm)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(day.focus, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text(day.duration, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                day.cycleNote?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = Color(0xFFC2185B), modifier = Modifier.padding(vertical = 4.dp)) }
                                day.exercises.forEach { ex ->
                                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                                        Text("•", Modifier.width(16.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text("${ex.name} — ${ex.sets}×${ex.reps}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                            Text(ex.cue, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                                            if (ex.equipment != "none") Text("Equipment: ${ex.equipment}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF7B1FA2), fontSize = 9.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComebackCard(cb: ComebackPlan) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD))) {
        Column(Modifier.padding(Spacing.md)) {
            Text(if (cb.daysOff <= 1) "✅ No break detected!" else "🔄 ${cb.daysOff} days since last workout", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF1565C0))
            if (cb.rampDays > 0) Text("Ramp-back: ${cb.rampDays} days at ${(cb.volumeMultiplier * 100).toInt()}% volume", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(8.dp))
            Text(cb.motivationalNote, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = Color(0xFF37474F))
        }
    }
}

@Composable
private fun ComebackDayCard(day: ComebackDay) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, Color(0xFF90CAF9))) {
        Row(Modifier.padding(Spacing.sm).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text("Day ${day.dayNumber}: ${day.focus}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text(day.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${day.volumePct}% vol", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF1565C0))
                Text("${day.intensityPct}% wt", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SickDaySelector(onSelect: (String, Int, Boolean) -> Unit) {
    var symptom by remember { mutableStateOf("") }
    var days by remember { mutableStateOf("1") }
    var fever by remember { mutableStateOf(false) }

    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))) {
        Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("How are you feeling?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

            Text("Symptoms:", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("above_neck" to "🤧 Cold/Runny nose", "below_neck" to "🤒 Cough/Body ache", "fever" to "🌡️ Fever").forEach { (key, label) ->
                    val active = symptom == key
                    Card(
                        Modifier.clip(RoundedCornerShape(8.dp)).clickable { symptom = key; if (key == "fever") fever = true },
                        colors = CardDefaults.cardColors(containerColor = if (active) Color(0xFFFFCC80) else MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, if (active) Color(0xFFE65100) else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                    ) {
                        Text(label, Modifier.padding(8.dp), style = MaterialTheme.typography.labelSmall, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(days, { days = it.filter { c -> c.isDigit() } }, label = { Text("Days sick") }, singleLine = true, modifier = Modifier.width(100.dp), shape = RoundedCornerShape(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(fever, { fever = it })
                    Text("Fever?", style = MaterialTheme.typography.labelMedium)
                }
            }

            Button(onClick = { if (symptom.isNotBlank()) onSelect(symptom, days.toIntOrNull() ?: 1, fever) }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), enabled = symptom.isNotBlank()) {
                Text("Get sick-day plan")
            }
        }
    }
}

@Composable
private fun SickDayCard(sd: SickDayPlan) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = if (sd.canTrain) Color(0xFFE8F5E9) else Color(0xFFFFEBEE))) {
        Column(Modifier.padding(Spacing.md)) {
            Text(if (sd.canTrain) "✅ Light training OK" else "🛑 FULL REST — No training", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = if (sd.canTrain) Color(0xFF2E7D32) else Color(0xFFC62828))
            Text(sd.trainingAdvice, style = MaterialTheme.typography.bodySmall, color = Color(0xFF37474F))
            if (sd.canTrain) Text("Max ${sd.maxDurationMin} min · ${(sd.volumeMultiplier * 100).toInt()}% volume · ${(sd.intensityMultiplier * 100).toInt()}% weight", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
            Spacer(Modifier.height(4.dp))
            Text("💧 ${sd.nutritionPlan.hydrationTarget}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF1565C0))
            Text("💪 ${sd.nutritionPlan.proteinTarget}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun BulletSection(title: String, items: List<String>, color: Color) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, color.copy(alpha = 0.2f))) {
        Column(Modifier.padding(Spacing.sm)) {
            Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = color)
            items.forEach { item ->
                Text("• $item", style = MaterialTheme.typography.bodySmall, color = Color(0xFF37474F), modifier = Modifier.padding(start = 4.dp, top = 2.dp))
            }
        }
    }
}
