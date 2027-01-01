package com.nutriai.ui.health

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
class HealthScienceViewModel @Inject constructor(private val repo: AppRepository) : ViewModel() {
    var steamedFoods by mutableStateOf<List<JsonObject>>(emptyList()); private set
    var millets by mutableStateOf<List<JsonObject>>(emptyList()); private set
    var proteinSources by mutableStateOf<List<JsonObject>>(emptyList()); private set
    var loading by mutableStateOf(true); private set

    init {
        viewModelScope.launch {
            loading = true
            repo.steamedFoods().onSuccess { steamedFoods = it }
            repo.millets().onSuccess { millets = it }
            repo.proteinSources().onSuccess { proteinSources = it }
            loading = false
        }
    }
}

@Composable
fun HealthScienceScreen(modifier: Modifier = Modifier, vm: HealthScienceViewModel = hiltViewModel()) {
    Column(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().background(SpectrumBrush).padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md)) {
            Text("🧬 Health Science Lab", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Spacer(Modifier.height(4.dp))
            Text("Biology-backed food science — how each food works in your body", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
        }

        if (vm.loading) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Spacer(Modifier.height(8.dp))
                Text("Loading food science...", style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(horizontal = Spacing.screenHorizontal),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = Spacing.md),
            ) {
                // Steamed Foods
                item { SectionHeader("🥬 Steamed Foods Database", "Per-100g nutrition with body effects", Color(0xFF2E7D32)) }
                if (vm.steamedFoods.isNotEmpty()) {
                    item {
                        FoodScienceTable(
                            foods = vm.steamedFoods,
                            columns = listOf("Food", "Kcal", "Protein", "Fiber", "Body Effect"),
                            keys = listOf("name", "per100g.kcal", "per100g.proteinG", "per100g.fiberG", "bodyEffect"),
                            headerColor = Color(0xFF2E7D32),
                        )
                    }
                }

                // Millets
                item { Spacer(Modifier.height(8.dp)) }
                item { SectionHeader("🌾 Millets Database", "Ancient grains — GI, minerals, body effects", Color(0xFFE65100)) }
                if (vm.millets.isNotEmpty()) {
                    item {
                        FoodScienceTable(
                            foods = vm.millets,
                            columns = listOf("Millet", "Kcal", "Protein", "Iron", "GI", "Effect"),
                            keys = listOf("name", "per100g.kcal", "per100g.proteinG", "per100g.ironMg", "glycemicIndex", "bodyEffect"),
                            headerColor = Color(0xFFE65100),
                        )
                    }
                }

                // Protein Sources
                item { Spacer(Modifier.height(8.dp)) }
                item { SectionHeader("💪 Protein Sources", "Amino scores, absorption science, muscle impact", Color(0xFF1565C0)) }
                if (vm.proteinSources.isNotEmpty()) {
                    items(vm.proteinSources) { source -> ProteinSourceCard(source) }
                }

                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String, color: Color) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f).compositeOver(MaterialTheme.colorScheme.surface)),
        elevation = CardDefaults.cardElevation(2.dp),
    ) {
        Column(Modifier.padding(Spacing.md)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = color)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = color.copy(alpha = 0.8f))
        }
    }
}

@Composable
private fun FoodScienceTable(foods: List<JsonObject>, columns: List<String>, keys: List<String>, headerColor: Color) {
    val rows = foods.map { food ->
        keys.map { key ->
            if (key.contains(".")) {
                val parts = key.split(".")
                food[parts[0]]?.jsonObject?.get(parts[1])?.jsonPrimitive?.content ?: "-"
            } else {
                food[key]?.jsonPrimitive?.content ?: "-"
            }
        }
    }
    BorderedTable(headers = columns, rows = rows, weights = List(columns.size) { 1f })
}

@Composable
private fun ProteinSourceCard(source: JsonObject) {
    var expanded by mutableStateOf(false)
    val name = source["name"]?.jsonPrimitive?.content ?: "?"
    val aminoScore = source["aminoScore"]?.jsonPrimitive?.content ?: "?"
    val muscleEffect = source["muscleEffect"]?.jsonPrimitive?.content ?: ""
    val absorption = source["absorption"]?.jsonPrimitive?.content ?: ""
    val cookingMethod = source["cookingMethod"]?.jsonPrimitive?.content ?: ""
    val liverSafe = source["liverSafe"]?.jsonPrimitive?.content?.toBooleanStrictOrNull() ?: true
    val gutSafe = source["gutSafe"]?.jsonPrimitive?.content?.toBooleanStrictOrNull() ?: true
    val per100g = source["per100g"]?.jsonObject
    val kcal = per100g?.get("kcal")?.jsonPrimitive?.content ?: "?"
    val protein = per100g?.get("proteinG")?.jsonPrimitive?.content ?: "?"

    val safetyColor = if (liverSafe && gutSafe) BrandGreen else BrandAmber

    Card(
        Modifier.fillMaxWidth().clickable { expanded = !expanded },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = safetyColor.copy(alpha = 0.08f).compositeOver(MaterialTheme.colorScheme.surface)),
        elevation = CardDefaults.cardElevation(3.dp),
    ) {
        Column(Modifier.padding(Spacing.md)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("💪", fontSize = 22.sp)
                    Column {
                        Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                        Text("$kcal kcal · ${protein}g protein · PDCAAS: $aminoScore", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (liverSafe) Text("🫀", fontSize = 14.sp)
                    if (gutSafe) Text("🦠", fontSize = 14.sp)
                    Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null, modifier = Modifier.size(20.dp))
                }
            }

            AnimatedVisibility(expanded, enter = expandVertically(), exit = shrinkVertically()) {
                Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (muscleEffect.isNotEmpty()) {
                        ScienceRow("🏋️ Muscle:", muscleEffect, Color(0xFF1565C0))
                    }
                    if (absorption.isNotEmpty()) {
                        ScienceRow("⚗️ Absorption:", absorption, Color(0xFF6A1B9A))
                    }
                    if (cookingMethod.isNotEmpty()) {
                        ScienceRow("👨‍🍳 Cooking:", cookingMethod, BrandGreen)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SafetyBadge("Liver Safe", liverSafe)
                        SafetyBadge("Gut Safe", gutSafe)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScienceRow(label: String, text: String, color: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = color)
        Text(text, style = MaterialTheme.typography.bodySmall, lineHeight = 16.sp, color = Color(0xFF37474F))
    }
}

@Composable
private fun SafetyBadge(label: String, safe: Boolean) {
    val (bg, text) = if (safe) BrandGreen to "✅ $label" else KaizenCoral to "⚠️ $label"
    Text(
        text, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = bg,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(bg.copy(alpha = 0.12f)).padding(horizontal = 8.dp, vertical = 3.dp),
    )
}
