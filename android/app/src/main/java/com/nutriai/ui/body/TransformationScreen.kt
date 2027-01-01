package com.nutriai.ui.body

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nutriai.data.AppRepository
import com.nutriai.ui.theme.HydrationColor
import com.nutriai.ui.theme.KaizenCoral
import com.nutriai.ui.theme.KaizenLavender
import com.nutriai.ui.theme.MovementColor
import com.nutriai.ui.theme.NutritionColor
import com.nutriai.ui.theme.RecoveryColor
import com.nutriai.ui.theme.Spacing
import com.nutriai.ui.theme.kaizenColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject

@HiltViewModel
class TransformationViewModel @Inject constructor(private val repo: AppRepository) : ViewModel() {
    var data by mutableStateOf<JsonObject?>(null); private set
    var loading by mutableStateOf(true); private set
    var error by mutableStateOf<String?>(null); private set

    init { load() }

    private fun load() {
        viewModelScope.launch {
            loading = true
            repo.transformation().fold(
                onSuccess = { data = it; error = null },
                onFailure = { error = it.message },
            )
            loading = false
        }
    }
}

@Composable
fun TransformationScreen(vm: TransformationViewModel = hiltViewModel()) {
    val tokens = MaterialTheme.kaizenColors
    val shape = RoundedCornerShape(14.dp)

    if (vm.loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            androidx.compose.material3.CircularProgressIndicator(color = NutritionColor)
        }
        return
    }

    val data = vm.data
    if (data == null || vm.error != null) {
        Box(Modifier.fillMaxSize().padding(Spacing.md), contentAlignment = Alignment.Center) {
            Text(vm.error ?: "Failed to load", color = KaizenCoral, textAlign = TextAlign.Center)
        }
        return
    }

    val firstName = data["firstName"]?.jsonPrimitive?.contentOrNull ?: "Champ"
    val current = data["current"]?.jsonObject
    val target = data["target"]?.jsonObject
    val timeline = data["timeline"]?.jsonArray
    val phases = data["phases"]?.jsonArray
    val reactions = data["reactions"]?.jsonArray
    val disclaimer = data["disclaimer"]?.jsonPrimitive?.contentOrNull

    Column(
        Modifier
            .fillMaxSize()
            .background(tokens.pageBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        // Hero card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = shape,
            elevation = CardDefaults.cardElevation(8.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(tokens.cardGradientStart, tokens.cardGradientEnd)))
                    .padding(Spacing.lg),
            ) {
                Column {
                    Text("🔮 Your Transformation", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = Color.White)
                    Spacer(Modifier.height(4.dp))
                    Text("$firstName — 12 Month Projection", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
                }
            }
        }

        // Current vs Target KPIs
        if (current != null && target != null) {
            Text("Current vs Target", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = tokens.primaryText)
            val kpiColors = listOf(KaizenCoral, NutritionColor, MovementColor, HydrationColor, KaizenLavender, RecoveryColor)
            val metrics = listOf(
                Triple("Weight", current["weightKg"], target["weightKg"]),
                Triple("Body Fat %", current["bodyFatPct"], target["bodyFatPct"]),
                Triple("Waist cm", current["waistCm"], target["waistCm"]),
                Triple("Chest cm", current["chestCm"], target["chestCm"]),
                Triple("Arms cm", current["armCm"], target["armCm"]),
                Triple("Forearm cm", current["forearmCm"], target["forearmCm"]),
            )
            metrics.chunked(2).forEachIndexed { rowIdx, row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    row.forEachIndexed { colIdx, (label, cur, tgt) ->
                        val color = kpiColors[(rowIdx * 2 + colIdx) % kpiColors.size]
                        val curVal = cur?.jsonPrimitive?.doubleOrNull ?: 0.0
                        val tgtVal = tgt?.jsonPrimitive?.doubleOrNull ?: 0.0
                        Card(
                            modifier = Modifier.weight(1f),
                            shape = shape,
                            elevation = CardDefaults.cardElevation(6.dp),
                            colors = CardDefaults.cardColors(containerColor = tokens.elevatedSurface),
                        ) {
                            Column(Modifier.padding(Spacing.md)) {
                                Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.secondaryText)
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("%.1f".format(curVal), fontWeight = FontWeight.Bold, fontSize = 20.sp, color = tokens.primaryText)
                                    Text("→", color = tokens.secondaryText, fontSize = 14.sp)
                                    Text("%.1f".format(tgtVal), fontWeight = FontWeight.Bold, fontSize = 20.sp, color = color)
                                }
                                Spacer(Modifier.height(6.dp))
                                val progress = if (curVal != tgtVal) {
                                    ((curVal - tgtVal).let { if (label.contains("Weight") || label.contains("Waist") || label.contains("Fat")) (1 - it / (curVal - tgtVal + 0.01)).toFloat() else 0f }).coerceIn(0f, 1f)
                                } else 1f
                                LinearProgressIndicator(
                                    progress = { 0.05f },
                                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                                    color = color,
                                    trackColor = color.copy(alpha = 0.15f),
                                )
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        // Phase breakdown
        if (phases != null && phases.isNotEmpty()) {
            Text("Transformation Phases", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = tokens.primaryText)
            val phaseColors = listOf(KaizenCoral, MovementColor, KaizenLavender)
            val phaseEmojis = listOf("🔥", "💪", "✨")
            phases.forEachIndexed { i, phase ->
                val p = phase.jsonObject
                val name = p["name"]?.jsonPrimitive?.contentOrNull ?: ""
                val weeks = p["weeks"]?.jsonPrimitive?.contentOrNull ?: ""
                val goal = p["goal"]?.jsonPrimitive?.contentOrNull ?: ""
                val color = phaseColors[i % phaseColors.size]
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = shape,
                    elevation = CardDefaults.cardElevation(6.dp),
                    colors = CardDefaults.cardColors(containerColor = tokens.elevatedSurface),
                ) {
                    Row(Modifier.padding(Spacing.md), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).background(color.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(phaseEmojis[i % phaseEmojis.size], fontSize = 20.sp)
                        }
                        Column(Modifier.weight(1f)) {
                            Text("$name • $weeks", fontWeight = FontWeight.Bold, color = color)
                            Text(goal, style = MaterialTheme.typography.bodySmall, color = tokens.secondaryText)
                        }
                    }
                }
            }
        }

        // Timeline table
        if (timeline != null && timeline.isNotEmpty()) {
            Text("Month-by-Month Projection", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = tokens.primaryText)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = shape,
                elevation = CardDefaults.cardElevation(6.dp),
                colors = CardDefaults.cardColors(containerColor = tokens.elevatedSurface),
            ) {
                Column(Modifier.padding(Spacing.sm).horizontalScroll(rememberScrollState())) {
                    val headers = listOf("", "Weight", "Fat%", "Waist", "Chest", "Arms", "Phase")
                    val headerColors = listOf(Color.Transparent, KaizenCoral, NutritionColor, HydrationColor, MovementColor, KaizenLavender, RecoveryColor)
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        headers.forEachIndexed { i, h ->
                            val w = if (i == 0) 80.dp else if (i == headers.lastIndex) 120.dp else 60.dp
                            Text(
                                h,
                                modifier = Modifier.width(w),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (i == 0) tokens.secondaryText else headerColors[i],
                                textAlign = if (i == 0) TextAlign.Start else TextAlign.Center,
                            )
                        }
                    }
                    HorizontalDivider(color = tokens.secondaryText.copy(alpha = 0.2f))
                    timeline.forEach { milestone ->
                        val m = milestone.jsonObject
                        val label = m["label"]?.jsonPrimitive?.contentOrNull ?: ""
                        val wt = m["weightKg"]?.jsonPrimitive?.doubleOrNull
                        val fat = m["bodyFatPct"]?.jsonPrimitive?.doubleOrNull
                        val waist = m["waistCm"]?.jsonPrimitive?.doubleOrNull
                        val chest = m["chestCm"]?.jsonPrimitive?.doubleOrNull
                        val arm = m["armCm"]?.jsonPrimitive?.doubleOrNull
                        val phase = m["phase"]?.jsonPrimitive?.contentOrNull ?: ""
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(label, modifier = Modifier.width(80.dp), fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = tokens.primaryText)
                            Text(wt?.let { "%.1f".format(it) } ?: "-", modifier = Modifier.width(60.dp), fontSize = 12.sp, color = tokens.primaryText, textAlign = TextAlign.Center)
                            Text(fat?.let { "%.1f".format(it) } ?: "-", modifier = Modifier.width(60.dp), fontSize = 12.sp, color = tokens.primaryText, textAlign = TextAlign.Center)
                            Text(waist?.let { "%.1f".format(it) } ?: "-", modifier = Modifier.width(60.dp), fontSize = 12.sp, color = tokens.primaryText, textAlign = TextAlign.Center)
                            Text(chest?.let { "%.1f".format(it) } ?: "-", modifier = Modifier.width(60.dp), fontSize = 12.sp, color = tokens.primaryText, textAlign = TextAlign.Center)
                            Text(arm?.let { "%.1f".format(it) } ?: "-", modifier = Modifier.width(60.dp), fontSize = 12.sp, color = tokens.primaryText, textAlign = TextAlign.Center)
                            Text(phase.split("—").firstOrNull()?.trim() ?: "", modifier = Modifier.width(120.dp), fontSize = 11.sp, color = KaizenLavender, textAlign = TextAlign.Center)
                        }
                        HorizontalDivider(color = tokens.secondaryText.copy(alpha = 0.1f))
                    }
                }
            }
        }

        // What people will notice
        if (reactions != null && reactions.isNotEmpty()) {
            Text("What People Will Notice", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = tokens.primaryText)
            val reactionColors = listOf(NutritionColor, HydrationColor, KaizenCoral, MovementColor, KaizenLavender)
            reactions.forEachIndexed { i, r ->
                val obj = r.jsonObject
                val month = obj["month"]?.jsonPrimitive?.contentOrNull ?: ""
                val text = obj["text"]?.jsonPrimitive?.contentOrNull ?: ""
                val color = reactionColors[i % reactionColors.size]
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = shape,
                    elevation = CardDefaults.cardElevation(4.dp),
                    colors = CardDefaults.cardColors(containerColor = tokens.elevatedSurface),
                ) {
                    Row(Modifier.padding(Spacing.md), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Box(
                            Modifier.size(36.dp).clip(CircleShape).background(color.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("M$month", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = color)
                        }
                        Text(text, style = MaterialTheme.typography.bodyMedium, color = tokens.primaryText, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        // Disclaimer
        if (disclaimer != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = shape,
                colors = CardDefaults.cardColors(containerColor = RecoveryColor.copy(alpha = 0.1f)),
            ) {
                Text(
                    "⚠️ $disclaimer",
                    modifier = Modifier.padding(Spacing.md),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.secondaryText,
                )
            }
        }

        Spacer(Modifier.height(Spacing.lg))
    }
}
