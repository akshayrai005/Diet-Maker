package com.nutriai.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import android.view.HapticFeedbackConstants
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.nutriai.data.AppRepository
import com.nutriai.data.remote.dto.FoodLogEntry
import com.nutriai.data.remote.dto.FoodLogPer100g
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

/**
 * A one-tap pre-built Indian meal (Section 15 of the spec). Macros are the TOTAL for the whole combo;
 * we log it as grams = 100 with per-100g = these totals, so the server records exactly this.
 */
data class QuickCombo(
    val label: String,
    val emoji: String,
    val kcal: Double,
    val proteinG: Double,
    val carbG: Double,
    val fatG: Double,
) {
    val subtitle get() = "~${kcal.toInt()} kcal · ${proteinG.toInt()}g protein"
}

private val COMBOS_BY_SLOT = mapOf(
    "wakeup" to listOf(
        QuickCombo("Warm lemon water + soaked almonds (10)", "🌅", 70.0, 2.0, 3.0, 6.0),
        QuickCombo("Jeera water (empty stomach)", "💧", 5.0, 0.0, 1.0, 0.0),
    ),
    "breakfast" to listOf(
        QuickCombo("3 boiled eggs + 1 toast", "🥚", 290.0, 22.0, 15.0, 16.0),
        QuickCombo("Oats with milk + banana", "🥣", 320.0, 12.0, 52.0, 8.0),
        QuickCombo("Moong dal chilla (2) + chutney", "🫓", 220.0, 15.0, 28.0, 5.0),
        QuickCombo("Poha with peanuts", "🍚", 280.0, 8.0, 42.0, 10.0),
        QuickCombo("Idli (3) + sambar", "🍘", 250.0, 10.0, 44.0, 4.0),
    ),
    "midmorning" to listOf(
        QuickCombo("Roasted chana (50g)", "🫘", 180.0, 10.0, 25.0, 5.0),
        QuickCombo("Apple + 10 almonds", "🍎", 140.0, 4.0, 18.0, 7.0),
        QuickCombo("Sprouts salad (100g)", "🌱", 115.0, 8.0, 15.0, 1.0),
    ),
    "lunch" to listOf(
        QuickCombo("Chicken (150g) + rice + dal", "🍗", 550.0, 50.0, 55.0, 12.0),
        QuickCombo("Paneer (150g) + 2 roti + sabzi", "🧀", 520.0, 30.0, 45.0, 24.0),
        QuickCombo("Rajma + brown rice + curd", "🫘", 450.0, 20.0, 60.0, 10.0),
        QuickCombo("Soya chunks curry + 2 roti", "🫘", 420.0, 32.0, 48.0, 10.0),
        QuickCombo("Fish curry (150g) + rice", "🐟", 480.0, 40.0, 50.0, 10.0),
    ),
    "eveningsnack" to listOf(
        QuickCombo("1 scoop whey protein", "💪", 120.0, 24.0, 3.0, 1.5),
        QuickCombo("Boiled egg whites (4)", "🥚", 68.0, 14.0, 1.0, 0.0),
        QuickCombo("Peanut butter toast", "🥜", 250.0, 10.0, 20.0, 15.0),
        QuickCombo("Makhana (roasted, 30g)", "🌰", 100.0, 3.0, 20.0, 0.5),
    ),
    "dinner" to listOf(
        QuickCombo("Grilled chicken + salad", "🥗", 300.0, 42.0, 10.0, 10.0),
        QuickCombo("2 roti + dal + sabzi + curd", "🫓", 380.0, 18.0, 55.0, 8.0),
        QuickCombo("Tofu stir-fry + brown rice", "🧊", 350.0, 18.0, 42.0, 12.0),
        QuickCombo("Egg bhurji (3 eggs) + roti", "🍳", 380.0, 24.0, 30.0, 18.0),
        QuickCombo("Khichdi + curd", "🍚", 300.0, 12.0, 48.0, 6.0),
    ),
    "bedtime" to listOf(
        QuickCombo("Haldi milk (turmeric)", "🥛", 100.0, 4.0, 10.0, 4.0),
        QuickCombo("Isabgol + warm water", "💧", 20.0, 0.0, 5.0, 0.0),
    ),
)

private val COMBOS = COMBOS_BY_SLOT.values.flatten().distinctBy { it.label }

data class QuickLogState(
    val recents: List<FoodLogEntry> = emptyList(),
    val todayAll: List<FoodLogEntry> = emptyList(),
    /** Most recently performed exercises (name to last set) - tap to instantly repeat that set. */
    val exerciseRecents: List<Pair<String, com.nutriai.data.remote.dto.LastPerformance>> = emptyList(),
    val toast: String? = null,
)

@HiltViewModel
class QuickLogViewModel @Inject constructor(private val repository: AppRepository) : ViewModel() {
    private val _state = MutableStateFlow(QuickLogState())
    val state: StateFlow<QuickLogState> = _state.asStateFlow()

    val combos: List<QuickCombo> get() {
        val slot = currentSlot()
        val slotCombos = COMBOS_BY_SLOT[slot].orEmpty()
        val rest = COMBOS.filter { it !in slotCombos }.take(5)
        return slotCombos + rest
    }
    val currentSlotLabel: String get() = currentSlot().replaceFirstChar { it.uppercase() }

    /** The meal slot that fits the current time of day, matching the app's slot vocabulary. */
    fun currentSlot(): String = com.nutriai.util.MealSlot.now()

    fun loadRecents() {
        viewModelScope.launch {
            val entries = repository.todayLogs().getOrNull().orEmpty()
            // Most recent first, de-duplicated by food name, capped at 5 for one-tap re-logging.
            val recent = entries.asReversed().distinctBy { it.foodName.lowercase() }.take(5)
            _state.value = _state.value.copy(recents = recent, todayAll = entries)
        }
        viewModelScope.launch {
            val last = repository.lastPerformance().getOrDefault(emptyMap())
            val recent = last.entries
                .sortedByDescending { it.value.performedAt ?: "" }
                .take(5)
                .map { it.key to it.value }
            _state.value = _state.value.copy(exerciseRecents = recent)
        }
    }

    fun logComboForSlot(combo: QuickCombo, slot: String) {
        viewModelScope.launch {
            val r = repository.logNamed(
                slot = slot,
                name = combo.label,
                per100g = FoodLogPer100g(kcal = combo.kcal, proteinG = combo.proteinG, carbG = combo.carbG, fatG = combo.fatG),
                grams = 100.0,
                method = "quicklog",
            )
            _state.value = _state.value.copy(toast = if (r.isSuccess) "Logged ${combo.label} for ${slot} 🍽️" else "Couldn't log - try again")
            if (r.isSuccess) loadRecents()
        }
    }

    fun logCombo(combo: QuickCombo) {
        viewModelScope.launch {
            val r = repository.logNamed(
                slot = currentSlot(),
                name = combo.label,
                per100g = FoodLogPer100g(kcal = combo.kcal, proteinG = combo.proteinG, carbG = combo.carbG, fatG = combo.fatG),
                grams = 100.0,
                method = "quicklog",
            )
            _state.value = _state.value.copy(
                toast = if (r.isSuccess) "Logged ${combo.label} 🍽️" else "Couldn't log - try again",
            )
            if (r.isSuccess) loadRecents()
        }
    }

    fun logRecent(entry: FoodLogEntry) {
        viewModelScope.launch {
            // Re-log the same quantity; reconstruct per-100g from the stored totals.
            val g = entry.grams.takeIf { it > 0 } ?: 100.0
            val factor = 100.0 / g
            val r = repository.logNamed(
                slot = currentSlot(),
                name = entry.foodName,
                per100g = FoodLogPer100g(
                    kcal = entry.kcal * factor,
                    proteinG = entry.proteinG * factor,
                    carbG = entry.carbG * factor,
                    fatG = entry.fatG * factor,
                    fiberG = entry.fiberG * factor,
                    sugarG = entry.sugarG * factor,
                    sodiumMg = entry.sodiumMg * factor,
                ),
                grams = g,
                method = "quicklog",
            )
            _state.value = _state.value.copy(toast = if (r.isSuccess) "Logged ${entry.foodName} again ✅" else "Couldn't log - try again")
            if (r.isSuccess) loadRecents()
        }
    }

    /** Repeats the last-logged set for an exercise (same weight/reps) in one tap - no dialog. */
    fun logExerciseRecent(name: String, perf: com.nutriai.data.remote.dto.LastPerformance) {
        viewModelScope.launch {
            val r = repository.logExercise(
                com.nutriai.data.remote.dto.ExerciseLogRequest(
                    exerciseName = name,
                    weightKg = perf.weightKg,
                    reps = perf.reps,
                    sets = if (perf.reps != null) 1 else null,
                ),
            )
            _state.value = _state.value.copy(toast = if (r.isSuccess) "Logged $name 🏋️" else "Couldn't log - try again")
            if (r.isSuccess) loadRecents()
        }
    }

    fun logWater() {
        viewModelScope.launch {
            val r = repository.logWater(250)
            _state.value = _state.value.copy(toast = if (r.isSuccess) "+1 glass of water 💧" else "Couldn't log water")
        }
    }

    fun markSkipped() {
        _state.value = _state.value.copy(toast = "Meal marked as skipped - try to eat something small so you don't lose muscle.")
    }

    fun clearToast() { _state.value = _state.value.copy(toast = null) }
}

/**
 * Quick-log bottom sheet reached from the dashboard's floating "+" button. Built for busy users who
 * won't open the app several times a day: one-tap Indian combos, re-log recent foods, add water, or
 * mark a meal skipped - all without leaving whatever screen they're on. Every action auto-picks the
 * meal slot from the time of day.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickLogSheet(
    onDismiss: () -> Unit,
    viewModel: QuickLogViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    androidx.compose.runtime.LaunchedEffect(Unit) { viewModel.loadRecents() }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = com.nutriai.ui.theme.Spacing.screenHorizontal).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("⚡ Quick log", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            state.toast?.let { msg ->
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                ) { Text(msg, Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Medium) }
                androidx.compose.runtime.LaunchedEffect(msg) { kotlinx.coroutines.delay(2200); viewModel.clearToast() }
            }

            // Water + skipped, side by side.
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionCard("💧", "Log water", "+1 glass (250ml)", Modifier.weight(1f)) { viewModel.logWater() }
                QuickActionCard("⏭️", "Skipped meal", "Mark this meal skipped", Modifier.weight(1f)) { viewModel.markSkipped() }
            }

            // Catch-up log — full day table so you can batch-log in evening
            var catchUpOpen by remember { mutableStateOf(false) }
            Card(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { catchUpOpen = !catchUpOpen },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color(0xFFFFF3E0)),
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("📋 Catch-up: Log whole day", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(if (catchUpOpen) "▲" else "▼", style = MaterialTheme.typography.labelSmall)
                    }
                    if (!catchUpOpen) Text("Busy? Tap to log all missed meals at once", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (catchUpOpen) {
                val slotOrder = listOf("wakeup" to "🌅 6:00 AM", "breakfast" to "🍳 8:00 AM", "midmorning" to "🥜 10:30 AM", "lunch" to "🍛 1:00 PM", "eveningsnack" to "💪 5:00 PM", "dinner" to "🥗 8:00 PM", "bedtime" to "🌙 10:00 PM")
                val loggedSlots = state.todayAll.map { it.mealSlot.lowercase() }.toSet()
                slotOrder.forEach { (slot, timeLabel) ->
                    val alreadyLogged = slot in loggedSlots
                    val slotCombos = COMBOS_BY_SLOT[slot].orEmpty()
                    Card(
                        Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = if (alreadyLogged) androidx.compose.ui.graphics.Color(0xFFE8F5E9) else MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (alreadyLogged) androidx.compose.ui.graphics.Color(0xFF81C784) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(timeLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                if (alreadyLogged) Text("✅ Logged", style = MaterialTheme.typography.labelSmall, color = androidx.compose.ui.graphics.Color(0xFF388E3C), fontWeight = FontWeight.Bold)
                            }
                            if (!alreadyLogged && slotCombos.isNotEmpty()) {
                                slotCombos.forEach { combo ->
                                    Row(
                                        Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).clickable { viewModel.logComboForSlot(combo, slot) }.padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("${combo.emoji} ${combo.label}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                        Text("${combo.kcal.toInt()} kcal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("  + Log", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            } else if (!alreadyLogged) {
                                Text("No suggestions — use search above", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            if (state.exerciseRecents.isNotEmpty()) {
                Text("🏋️ Quick workout - repeat last set", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                state.exerciseRecents.forEach { (name, perf) ->
                    val subtitle = listOfNotNull(
                        perf.weightKg?.let { "${if (it == it.toLong().toDouble()) it.toLong().toString() else it.toString()}kg" },
                        perf.reps?.let { "${it} reps" },
                    ).joinToString(" × ").ifBlank { "last set" }
                    QuickRow("🔁", name, subtitle) { viewModel.logExerciseRecent(name, perf) }
                }
            }

            if (state.recents.isNotEmpty()) {
                Text("🔄 Recent - tap to re-log", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                state.recents.forEach { entry ->
                    QuickRow("🔁", entry.foodName, "${entry.kcal.toInt()} kcal · ${entry.proteinG.toInt()}g protein") { viewModel.logRecent(entry) }
                }
            }

            Text("🍽️ ${viewModel.currentSlotLabel} meals", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            viewModel.combos.forEach { combo ->
                QuickRow(combo.emoji, combo.label, combo.subtitle) { viewModel.logCombo(combo) }
            }
        }
    }
}

@Composable
private fun QuickActionCard(emoji: String, title: String, subtitle: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val view = LocalView.current
    Card(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK); onClick() }
            .heightIn(min = 64.dp)
            .semantics { contentDescription = title },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("$emoji $title", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f))
        }
    }
}

@Composable
private fun QuickRow(emoji: String, title: String, subtitle: String, onClick: () -> Unit) {
    val view = LocalView.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK); onClick() }
            .heightIn(min = 52.dp)
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .semantics { contentDescription = "Log $title" },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(emoji, style = MaterialTheme.typography.titleMedium)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("+ Log", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
}
