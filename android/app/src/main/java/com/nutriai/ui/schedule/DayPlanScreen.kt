package com.nutriai.ui.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.nutriai.data.AppRepository
import com.nutriai.data.remote.dto.DailyScheduleResponse
import com.nutriai.data.remote.dto.ScheduleBlock
import com.nutriai.ui.theme.BrandGreen
import com.nutriai.ui.theme.KaizenCoral
import com.nutriai.ui.theme.Spacing
import com.nutriai.ui.theme.SpectrumBrush
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DayPlanState(
    val loading: Boolean = true,
    val data: DailyScheduleResponse? = null,
    val error: String? = null,
)

@HiltViewModel
class DayPlanViewModel @Inject constructor(private val repository: AppRepository) : ViewModel() {
    private val _state = MutableStateFlow(DayPlanState())
    val state: StateFlow<DayPlanState> = _state.asStateFlow()
    init { load() }
    fun load() {
        _state.value = DayPlanState(loading = true)
        viewModelScope.launch {
            val r = repository.dailySchedule()
            _state.value = if (r.isSuccess) DayPlanState(loading = false, data = r.getOrNull())
            else DayPlanState(loading = false, error = r.exceptionOrNull()?.message ?: "Set up your profile first")
        }
    }
}

@Composable
fun DayPlanScreen(modifier: Modifier = Modifier, vm: DayPlanViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()

    Column(modifier.fillMaxSize()) {
        // Header
        Column(
            Modifier.fillMaxWidth().background(SpectrumBrush).padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md),
        ) {
            Text("📋 Your Day Plan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
            if (state.data != null) {
                Spacer(Modifier.height(4.dp))
                Text(state.data!!.greeting, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
            }
        }

        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            state.error != null -> Box(Modifier.fillMaxSize().padding(Spacing.lg), contentAlignment = Alignment.Center) {
                Text(state.error!!, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }
            state.data != null -> {
                val d = state.data!!
                LazyColumn(
                    Modifier.fillMaxSize().padding(horizontal = Spacing.screenHorizontal),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = Spacing.md),
                ) {
                    // Coach message
                    item {
                        Card(
                            Modifier.fillMaxWidth().padding(bottom = Spacing.md),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f).compositeOver(MaterialTheme.colorScheme.surface)),
                        ) {
                            Column(Modifier.padding(Spacing.md)) {
                                Text("💬 Coach says", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
                                Spacer(Modifier.height(4.dp))
                                Text(d.message, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    // Summary strip
                    item {
                        Row(Modifier.fillMaxWidth().padding(bottom = Spacing.md), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SummaryChip(Modifier.weight(1f), "🍽️", "${d.schedule.summary.totalMeals} meals")
                            SummaryChip(Modifier.weight(1f), "💧", "${d.schedule.summary.totalWaterReminders} water")
                            SummaryChip(Modifier.weight(1f), "💪", "${d.schedule.summary.trainingMinutes} min")
                            SummaryChip(Modifier.weight(1f), "😴", "${d.schedule.summary.sleepHours}h sleep")
                        }
                    }

                    // YOUR personalized macros from body stats
                    item {
                        val m = d.macros
                        val p = d.physique
                        Card(
                            Modifier.fillMaxWidth().padding(bottom = Spacing.md),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFEDE7F6)),
                        ) {
                            Column(Modifier.padding(Spacing.md)) {
                                Text("🎯 Your Daily Targets (based on your body)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = Color(0xFF4527A0))
                                if (p.currentWeightKg > 0) {
                                    Text("${p.currentWeightKg.toInt()}kg → ${p.targetWeightKg.toInt()}kg · ${p.heightCm.toInt()}cm" +
                                        (if (p.waistCm != null && p.targetWaistCm != null) " · Waist: ${p.waistCm!!.toInt()}\" → ${p.targetWaistCm!!.toInt()}\"" else ""),
                                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(Modifier.height(10.dp))

                                // Macro bars
                                MacroRow("🔥 Calories", "${m.dailyKcal.toInt()} kcal", "TDEE: ${m.tdee.toInt()} · BMR: ${m.bmr.toInt()}", Color(0xFFE65100))
                                MacroRow("💪 Protein", "${m.proteinG.toInt()}g", "${(m.proteinG * 4).toInt()} kcal · ${String.format("%.1f", m.proteinG / p.currentWeightKg.coerceAtLeast(1.0))}g/kg body weight", Color(0xFFD32F2F))
                                MacroRow("🧈 Fat", "${m.fatG.toInt()}g", "${(m.fatG * 9).toInt()} kcal", Color(0xFFF57C00))
                                MacroRow("🌾 Carbs", "${m.carbG.toInt()}g", "${(m.carbG * 4).toInt()} kcal", Color(0xFF388E3C))
                                MacroRow("🥦 Fiber", "${m.fiberG.toInt()}g", "Gut health + keeps you full", Color(0xFF2E7D32))
                                MacroRow("💧 Water", "${(m.waterMl / 1000).let { String.format("%.1f", it) }}L", "${m.waterMl.toInt()}ml across the day", Color(0xFF1565C0))

                                if (m.bodyFatPct > 0) {
                                    Spacer(Modifier.height(6.dp))
                                    Text("📐 Estimated body fat: ${String.format("%.1f", m.bodyFatPct)}%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF4527A0))
                                }

                                Spacer(Modifier.height(10.dp))
                                Text("💡 How to hit ${m.proteinG.toInt()}g protein:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = Color(0xFF4527A0))
                                Spacer(Modifier.height(6.dp))
                                val proteinPlan = buildProteinPlan(m.proteinG.toInt())
                                proteinPlan.forEach { line ->
                                    val emoji = line.take(2)
                                    val text = line.drop(2).trim()
                                    Row(
                                        Modifier.fillMaxWidth().padding(vertical = 2.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF4527A0).copy(alpha = 0.06f))
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(emoji, fontSize = 14.sp)
                                        Text(text, style = MaterialTheme.typography.labelSmall, color = Color(0xFF37474F), modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    // Gut Health section (constipation + gas)
                    item {
                        Card(
                            Modifier.fillMaxWidth().padding(bottom = Spacing.md),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = com.nutriai.ui.theme.SemanticColors.successBackground()),
                        ) {
                            Column(Modifier.padding(Spacing.md)) {
                                Text("🫄 Gut Health — Fix Constipation & Gas", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = Color(0xFF2E7D32))
                                Spacer(Modifier.height(8.dp))
                                val gutTips = listOf(
                                    "🍋 Morning: warm lemon water + pinch salt (empty stomach)",
                                    "🌾 1 tsp isabgol in warm water before bed — natural fiber",
                                    "🍈 Papaya (ripe) on empty stomach — natural laxative",
                                    "🌱 1 tbsp ground flaxseed in oats/curd — fixes constipation",
                                    "🥛 Homemade curd with every lunch — probiotics for gut",
                                    "🌿 Chew ajwain after heavy meals — instant gas relief",
                                    "💧 Jeera water post-lunch — reduces bloating",
                                    "🚶 10 min walk after dinner — aids digestion",
                                    "💧 3+ liters water daily — softens stool",
                                )
                                gutTips.forEach { tip ->
                                    Text(tip, style = MaterialTheme.typography.bodySmall, color = Color(0xFF37474F), modifier = Modifier.padding(vertical = 2.dp))
                                }
                            }
                        }
                    }

                    // Back & Belly Fat Burn section
                    item {
                        Card(
                            Modifier.fillMaxWidth().padding(bottom = Spacing.md),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = com.nutriai.ui.theme.SemanticColors.warningBackground()),
                        ) {
                            Column(Modifier.padding(Spacing.md)) {
                                Text("🔥 Back Fat + Belly Fat Burn Plan", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = Color(0xFFE65100))
                                Spacer(Modifier.height(8.dp))
                                val fatTips = listOf(
                                    "🎯 Calorie deficit is #1 — no exercise burns belly fat without it",
                                    "🏃 20 min HIIT or brisk walk daily — burns more fat than slow cardio",
                                    "💪 Lat pulldowns + seated rows = targets back fat directly",
                                    "🧘 Plank 3×45s + Russian twists 3×20 daily = tightens core",
                                    "🏋️ Deadlifts + bent-over rows = burns back fat + builds V-taper",
                                    "🚫 No sugar, no maida, no fried food = fastest way to lose belly",
                                    "⏰ Don't eat after 8 PM — gives gut 12h rest, burns fat overnight",
                                    "😴 7-8h sleep = cortisol down = belly fat reduces faster",
                                )
                                fatTips.forEach { tip ->
                                    Text(tip, style = MaterialTheme.typography.bodySmall, color = Color(0xFF37474F), modifier = Modifier.padding(vertical = 2.dp))
                                }
                            }
                        }
                    }

                    // Grip Adaptation section (for angled wrist)
                    item {
                        Card(
                            Modifier.fillMaxWidth().padding(bottom = Spacing.md),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = com.nutriai.ui.theme.SemanticColors.chipBackground()),
                        ) {
                            Column(Modifier.padding(Spacing.md)) {
                                Text("🤲 Exercise Form — Adapted for Your Grip", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = Color(0xFF1565C0))
                                Spacer(Modifier.height(8.dp))
                                val gripTips = listOf(
                                    "💪 Bicep curls: Use EZ bar or dumbbells — NOT straight bar. Angled grip protects wrist",
                                    "🔄 Hammer curls > regular curls — neutral grip, easier on wrist, hits brachialis too",
                                    "🏋️ Bench press: Use dumbbell press — each hand finds its natural angle",
                                    "🔧 Pull-ups: Use neutral grip handles (palms facing each other) if available",
                                    "⚡ Wrist curls: Skip if wrist hurts — forearms get enough from rows + curls",
                                    "🎯 Shoulder press: Dumbbells > barbell — allows natural rotation",
                                    "📐 General: If any straight-bar exercise hurts your wrist, switch to dumbbells or EZ bar",
                                )
                                gripTips.forEach { tip ->
                                    Text(tip, style = MaterialTheme.typography.bodySmall, color = Color(0xFF37474F), modifier = Modifier.padding(vertical = 2.dp))
                                }
                            }
                        }
                    }

                    // Foods to AVOID section
                    item {
                        Card(
                            Modifier.fillMaxWidth().padding(bottom = Spacing.md),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = KaizenCoral.copy(alpha = 0.08f).compositeOver(MaterialTheme.colorScheme.surface)),
                        ) {
                            Column(Modifier.padding(Spacing.md)) {
                                Text("🚫 Foods to AVOID today", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = KaizenCoral)
                                Spacer(Modifier.height(8.dp))
                                val avoidItems = listOf(
                                    "🍬 Sweets & mithai — empty calories, spikes insulin, kills fat burn",
                                    "🍟 Fried food (samosa, pakora, chips) — bad fats, bloating",
                                    "🥤 Sugary drinks (cola, packaged juice, chai with sugar) — liquid calories",
                                    "🍞 Maida (white bread, naan, biscuits) — spikes blood sugar, no fiber",
                                    "🧈 Excess ghee/butter — calorie dense, slows digestion",
                                    "🍕 Processed food (instant noodles, pizza, burgers) — sodium + bad fats",
                                    "🍺 Alcohol — kills protein synthesis, dehydrates, adds belly fat",
                                )
                                avoidItems.forEach { item ->
                                    Text(item, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 2.dp))
                                }
                            }
                        }
                    }

                    // Foods to EAT section
                    item {
                        Card(
                            Modifier.fillMaxWidth().padding(bottom = Spacing.md),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = BrandGreen.copy(alpha = 0.08f).compositeOver(MaterialTheme.colorScheme.surface)),
                        ) {
                            Column(Modifier.padding(Spacing.md)) {
                                Text("✅ Eat MORE of these", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = BrandGreen)
                                Spacer(Modifier.height(8.dp))
                                val goodItems = listOf(
                                    "🥚 Boiled eggs (4-6/day) — 6g protein each, cheap, easy",
                                    "🥗 Raw/boiled salad (cucumber, carrot, beetroot) — fiber + vitamins",
                                    "🫘 Dal / rajma / chole — plant protein + fiber",
                                    "🌾 Millets (ragi, jowar, bajra roti) — slow carbs, keeps you full",
                                    "🥣 Oats (plain, not flavored) — fiber + sustained energy",
                                    "🍗 Chicken breast / fish (grilled/boiled) — lean protein for muscle",
                                    "🥛 Paneer / curd / buttermilk — calcium + protein",
                                    "🥜 Handful of almonds/walnuts — healthy fats for recovery",
                                    "🍌 Banana (pre-workout) — quick energy for training",
                                    "🥦 Green veggies (palak, broccoli, beans) — micronutrients + fiber",
                                )
                                goodItems.forEach { item ->
                                    Text(item, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 2.dp))
                                }
                            }
                        }
                    }

                    // Timeline header
                    item {
                        Text("⏰ Your Timeline", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(bottom = Spacing.sm))
                    }

                    // Schedule blocks
                    items(d.schedule.blocks) { block ->
                        TimelineBlock(block)
                    }

                    // Bottom padding
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }
    }
}

@Composable
private fun MacroRow(label: String, value: String, sub: String, color: Color) {
    val rowShape = RoundedCornerShape(14.dp)
    val tint = color.copy(alpha = 0.16f).compositeOver(Color.White)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 5.dp)
            .shadow(8.dp, rowShape, ambientColor = color.copy(alpha = 0.30f), spotColor = color.copy(alpha = 0.45f))
            .clip(rowShape)
            .background(Brush.verticalGradient(listOf(Color.White, tint))),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).background(color.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label.take(2), fontSize = 16.sp)
                }
                Column {
                    Text(label.drop(2).trim(), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Box(
                Modifier.clip(RoundedCornerShape(8.dp)).background(color.copy(alpha = 0.18f)).padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = color)
            }
        }
    }
}

private fun buildProteinPlan(targetG: Int): List<String> {
    val perMeal = targetG / 5
    return listOf(
        "🍳 Breakfast: 3 eggs + oats → ~23g",
        "🍛 Lunch: chicken/paneer (150g) + dal → ~40g",
        "🥜 Snack: soya chunks (30g dry) or chana → ~16g",
        "💪 Post-workout: whey 1 scoop → ~30g",
        "🥗 Dinner: fish/tofu (150g) + curd → ~25g",
        "━━ Total: ~134g · adjust portions for your ${targetG}g target",
        "💰 Cheapest sources: Soya chunks > Eggs > Dal > Chicken",
    )
}

@Composable
private fun SummaryChip(modifier: Modifier, emoji: String, label: String) {
    val shape = RoundedCornerShape(14.dp)
    val c = Color(0xFF7B1FA2)
    Box(
        modifier
            .shadow(8.dp, shape, ambientColor = c.copy(alpha = 0.25f), spotColor = c.copy(alpha = 0.40f))
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color.White, c.copy(alpha = 0.10f).compositeOver(Color.White)))),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(emoji, fontSize = 20.sp)
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, maxLines = 1, fontSize = 11.sp)
        }
    }
}
@Composable
private fun TimelineBlock(block: ScheduleBlock) {
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()
    val (bgColor, accentColor) = when (block.type) {
        "wake" -> Pair(if (isDark) Color(0xFF3D2E1A) else Color(0xFFFFF3E0), Color(0xFFFF9800))
        "hydration" -> Pair(if (isDark) Color(0xFF1A2D4B) else Color(0xFFE3F2FD), Color(0xFF42A5F5))
        "meal" -> Pair(if (isDark) Color(0xFF1A3D2E) else Color(0xFFF1F8E9), Color(0xFF66BB6A))
        "exercise", "warmup", "cooldown" -> Pair(if (isDark) Color(0xFF3D1A2E) else Color(0xFFFCE4EC), Color(0xFFEC407A))
        "work" -> Pair(if (isDark) Color(0xFF2D1A3D) else Color(0xFFF3E5F5), Color(0xFFAB47BC))
        "walk" -> Pair(if (isDark) Color(0xFF1A3D2E) else Color(0xFFE8F5E9), Color(0xFF66BB6A))
        "rest", "break" -> Pair(if (isDark) Color(0xFF3D3A1A) else Color(0xFFFFF8E1), Color(0xFFFFC107))
        "sleep" -> Pair(if (isDark) Color(0xFF1A1A3D) else Color(0xFFE8EAF6), Color(0xFF5C6BC0))
        "supplement" -> Pair(if (isDark) Color(0xFF1A3D3D) else Color(0xFFE0F7FA), Color(0xFF26C6DA))
        else -> Pair(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
    }

    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Time column
        Column(Modifier.width(50.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(block.time, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = accentColor)
            Box(Modifier.width(2.dp).height(40.dp).background(accentColor.copy(alpha = 0.3f)))
        }

        // Content card
        Card(
            Modifier.weight(1f),
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = bgColor),
            elevation = CardDefaults.cardElevation(3.dp),
        ) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(block.emoji, fontSize = 22.sp)
                Column(Modifier.weight(1f)) {
                    Text(block.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = accentColor)
                    Text(block.detail, style = MaterialTheme.typography.bodySmall, color = Color(0xFF37474F), lineHeight = 16.sp)
                    if (!block.exercises.isNullOrEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        block.exercises!!.forEach { ex ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                com.nutriai.ui.move.ExerciseDemo(name = ex.name, muscleGroup = ex.muscleGroup, sizeDp = 32)
                                Text("${ex.name}: ${ex.sets}×${ex.reps}", style = MaterialTheme.typography.labelSmall, color = accentColor, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}
