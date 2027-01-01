package com.nutriai.ui.health

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nutriai.data.AppRepository
import com.nutriai.ui.components.BorderedTable
import com.nutriai.ui.theme.BrandGreen
import com.nutriai.ui.theme.KaizenCoral
import com.nutriai.ui.theme.Spacing
import com.nutriai.ui.theme.SpectrumBrush
import com.nutriai.ui.theme.BrandAmber
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject

@HiltViewModel
class EliteDietViewModel @Inject constructor(private val repo: AppRepository) : ViewModel() {
    var data by mutableStateOf<JsonObject?>(null); private set
    var loading by mutableStateOf(true); private set

    init {
        viewModelScope.launch {
            loading = true
            repo.eliteDiets().onSuccess { data = it }
            loading = false
        }
    }
}

@Composable
fun EliteDietScreen(modifier: Modifier = Modifier, vm: EliteDietViewModel = hiltViewModel()) {
    Column(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().background(SpectrumBrush).padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md)) {
            Text("🏆 Elite Athlete Diets", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Spacer(Modifier.height(4.dp))
            Text("Virat Kohli vs Natural Bodybuilder — cooking methods, meal patterns", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
        }

        if (vm.loading) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Spacer(Modifier.height(8.dp))
                Text("Loading elite diets...", style = MaterialTheme.typography.bodyMedium)
            }
        } else if (vm.data != null) {
            val d = vm.data!!
            LazyColumn(
                Modifier.fillMaxSize().padding(horizontal = Spacing.screenHorizontal),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = Spacing.md),
            ) {
                // Virat Kohli
                val virat = d["viratKohli"]?.jsonObject
                if (virat != null) {
                    item { AthleteHeader("🏏 Virat Kohli", virat["philosophy"]?.jsonPrimitive?.content ?: "", Color(0xFF1565C0)) }
                    item { CookingBreakdownCard(virat["cookingBreakdown"]?.jsonObject, Color(0xFF1565C0)) }
                    val meals = virat["mealPattern"]?.jsonArray
                    if (meals != null) {
                        item { MealPatternTable(meals, Color(0xFF1565C0)) }
                    }
                }

                // Natural Bodybuilder
                item { Spacer(Modifier.height(8.dp)) }
                val bb = d["naturalBodybuilder"]?.jsonObject
                if (bb != null) {
                    item { AthleteHeader("🏋️ Natural Bodybuilder", bb["philosophy"]?.jsonPrimitive?.content ?: "", Color(0xFFE65100)) }
                    item { CookingBreakdownCard(bb["cookingBreakdown"]?.jsonObject, Color(0xFFE65100)) }
                    val meals = bb["mealPattern"]?.jsonArray
                    if (meals != null) {
                        item { MealPatternTable(meals, Color(0xFFE65100)) }
                    }
                }

                // Key Insight / Your Hybrid
                item { Spacer(Modifier.height(8.dp)) }
                val insight = d["keyInsight"]?.jsonObject
                if (insight != null) {
                    item { InsightCard(insight) }
                }

                item { Spacer(Modifier.height(80.dp)) }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(Spacing.lg), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("⚠️ Could not load elite diets", style = MaterialTheme.typography.bodyMedium)
                Text("Check your internet connection", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun AthleteHeader(title: String, philosophy: String, color: Color) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f).compositeOver(MaterialTheme.colorScheme.surface)),
        elevation = CardDefaults.cardElevation(4.dp),
    ) {
        Column(Modifier.padding(Spacing.md)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = color)
            if (philosophy.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text("\"$philosophy\"", style = MaterialTheme.typography.bodySmall, color = color.copy(alpha = 0.8f), fontWeight = FontWeight.Medium, lineHeight = 16.sp)
            }
        }
    }
}

@Composable
private fun CookingBreakdownCard(breakdown: JsonObject?, color: Color) {
    if (breakdown == null) return
    val methods = breakdown.entries.sortedByDescending { it.value.jsonPrimitive.content.removeSuffix("%").toIntOrNull() ?: 0 }

    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(3.dp),
    ) {
        Column(Modifier.padding(Spacing.md)) {
            Text("👨‍🍳 Cooking Methods", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = color)
            Spacer(Modifier.height(8.dp))
            for (method in methods) {
                val pct = method.value.jsonPrimitive.content.removeSuffix("%").toIntOrNull() ?: 0
                val barColor = when {
                    pct >= 30 -> BrandGreen
                    pct >= 15 -> BrandAmber
                    pct > 0 -> Color(0xFF90A4AE)
                    else -> KaizenCoral
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(method.key.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, modifier = Modifier.width(80.dp))
                    // Progress bar
                    Row(Modifier.weight(1f).height(14.dp).clip(RoundedCornerShape(7.dp)).background(Color(0xFFEEEEEE))) {
                        if (pct > 0) {
                            Spacer(Modifier.fillMaxWidth(pct / 100f).height(14.dp).clip(RoundedCornerShape(7.dp)).background(barColor))
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("${method.value.jsonPrimitive.content}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = barColor)
                }
            }
        }
    }
}

@Composable
private fun MealPatternTable(meals: JsonArray, color: Color) {
    val rows = meals.mapNotNull { m ->
        val obj = m.jsonObject
        listOf(
            obj["time"]?.jsonPrimitive?.content ?: "-",
            obj["meal"]?.jsonPrimitive?.content ?: "-",
            obj["protein"]?.jsonPrimitive?.content ?: "-",
        )
    }
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(Modifier.padding(Spacing.md)) {
            Text("🕐 Daily Meal Pattern", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = color)
            Spacer(Modifier.height(8.dp))
            BorderedTable(headers = listOf("Time", "Meal", "Protein"), rows = rows, weights = listOf(1f, 2f, 1f))
        }
    }
}

@Composable
private fun InsightCard(insight: JsonObject) {
    val approach = insight["approach"]?.jsonPrimitive?.content ?: ""
    val sources = insight["proteinSources"]?.jsonArray

    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
        elevation = CardDefaults.cardElevation(4.dp),
    ) {
        Column(Modifier.padding(Spacing.md)) {
            Text("🎯 Your Hybrid Plan", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = Color(0xFFE65100))
            Spacer(Modifier.height(4.dp))
            Text(approach, style = MaterialTheme.typography.bodySmall, lineHeight = 18.sp, color = Color(0xFF37474F))

            if (sources != null && sources.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("💪 Protein Sources Breakdown", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color(0xFF1565C0))
                Spacer(Modifier.height(4.dp))
                val rows = sources.mapNotNull { s ->
                    val obj = s.jsonObject
                    listOf(
                        obj["source"]?.jsonPrimitive?.content ?: "-",
                        obj["amount"]?.jsonPrimitive?.content ?: "-",
                        obj["protein"]?.jsonPrimitive?.content ?: "-",
                    )
                }
                BorderedTable(headers = listOf("Source", "Amount", "Protein"), rows = rows, weights = listOf(1.5f, 1f, 1f))
            }
        }
    }
}
