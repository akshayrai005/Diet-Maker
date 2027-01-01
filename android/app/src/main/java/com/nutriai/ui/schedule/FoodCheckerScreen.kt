package com.nutriai.ui.schedule

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nutriai.data.AppRepository
import com.nutriai.ui.theme.BrandGreen
import com.nutriai.ui.theme.KaizenCoral
import com.nutriai.ui.theme.Spacing
import com.nutriai.ui.theme.SpectrumBrush
import com.nutriai.ui.theme.BrandAmber
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject

data class FoodVerdict(
    val name: String,
    val verdict: String,
    val emoji: String,
    val reason: String,
    val alternative: String?,
    val calories: String,
    val protein: String,
    val bestTime: String?,
    val science: String? = null,
    val conditionNotes: List<ConditionNote> = emptyList(),
)

data class ConditionNote(val condition: String, val note: String, val mechanism: String)

private val FOOD_DATABASE = listOf(
    FoodVerdict("Boiled Eggs", "eat", "🥚", "High protein (6g each), cheap, easy to prep. Best muscle-building food.", null, "~70 kcal/egg", "6g/egg", "Breakfast or post-workout"),
    FoodVerdict("Oats", "eat", "🥣", "Complex carbs, high fiber, keeps you full for hours. Use plain oats, not flavored.", null, "~150 kcal/40g", "5g/40g", "Breakfast"),
    FoodVerdict("Chicken Breast", "eat", "🍗", "Best lean protein source — 31g protein per 100g. Grill or boil, don't fry.", null, "~165 kcal/100g", "31g/100g", "Lunch or dinner"),
    FoodVerdict("Paneer", "eat", "🧀", "Great vegetarian protein. Don't deep fry — grill, scramble or add to salad.", null, "~265 kcal/100g", "18g/100g", "Lunch or dinner"),
    FoodVerdict("Dal", "eat", "🫘", "Plant protein + fiber. Moong dal is lightest, rajma/chole for more protein.", null, "~120 kcal/cup", "9g/cup", "Lunch or dinner"),
    FoodVerdict("Curd / Yogurt", "eat", "🥛", "Probiotics + protein + calcium. Plain, not flavored/sweetened.", null, "~60 kcal/100g", "3.5g/100g", "Post-lunch or evening"),
    FoodVerdict("Banana", "eat", "🍌", "Quick energy, potassium for cramps. Perfect pre-workout fuel.", null, "~105 kcal/banana", "1.3g", "Pre-workout (30 min before)"),
    FoodVerdict("Almonds", "eat", "🥜", "Healthy fats + vitamin E. 8-10 soaked almonds daily is ideal.", null, "~7 kcal/almond", "0.3g/almond", "Morning or evening snack"),
    FoodVerdict("Ragi Roti", "eat", "🌾", "Millet — high calcium, iron, fiber. Much better than maida roti.", null, "~110 kcal/roti", "3g/roti", "Lunch or dinner"),
    FoodVerdict("Palak / Spinach", "eat", "🥬", "Iron + folate + fiber. Essential for blood and recovery.", null, "~23 kcal/100g", "2.9g/100g", "Lunch"),
    FoodVerdict("Fish", "eat", "🐟", "Omega-3 + lean protein. Rohu, pomfret, or salmon are best.", null, "~120 kcal/100g", "22g/100g", "Lunch or dinner"),
    FoodVerdict("Sweet Potato", "eat", "🍠", "Slow carbs + vitamin A. Boil or bake, don't fry.", null, "~86 kcal/100g", "1.6g/100g", "Post-workout or lunch"),
    FoodVerdict("Sprouts", "eat", "🌱", "Sprouted moong/chana — protein doubles after sprouting. Add lemon.", null, "~30 kcal/cup", "3g/cup", "Breakfast or evening snack"),
    FoodVerdict("Buttermilk", "eat", "🥛", "Probiotics, low calorie, aids digestion. Add cumin + salt.", null, "~40 kcal/glass", "2g/glass", "Post-lunch"),
    FoodVerdict("Broccoli", "eat", "🥦", "Anti-inflammatory, fiber, vitamin C. Steamed is best.", null, "~34 kcal/100g", "2.8g/100g", "Lunch or dinner"),
    FoodVerdict("Cucumber", "eat", "🥒", "Almost zero calories, hydrating. Great for salads.", null, "~16 kcal/100g", "0.7g/100g", "Anytime as snack"),
    FoodVerdict("Peanut Butter", "moderate", "🥜", "High calorie but good fats + protein. Max 2 tbsp/day, unsweetened only.", null, "~190 kcal/2tbsp", "7g/2tbsp", "Breakfast with roti/oats"),
    FoodVerdict("Brown Rice", "eat", "🍚", "Better than white rice — fiber + B vitamins. Control portion to 1 cup.", null, "~215 kcal/cup", "5g/cup", "Lunch"),
    FoodVerdict("Whey Protein", "eat", "💪", "Fast-absorbing protein. 1 scoop post-workout. Gets you 24-30g protein instantly.", null, "~120 kcal/scoop", "24-30g/scoop", "Post-workout (within 30 min)"),
    FoodVerdict("Soya Chunks", "eat", "🫘", "CHEAPEST protein source — 52g protein per 100g dry! Soak 30 min, boil, add to curry or salad.", null, "~345 kcal/100g dry", "52g/100g dry", "Lunch or dinner"),
    FoodVerdict("Tofu", "eat", "🧊", "Plant protein, low calorie. Grill or stir-fry with veggies.", null, "~76 kcal/100g", "8g/100g", "Lunch or dinner"),
    FoodVerdict("Rajma / Kidney Beans", "eat", "🫘", "High protein + fiber. 1 cup cooked = 15g protein.", null, "~225 kcal/cup", "15g/cup", "Lunch"),
    FoodVerdict("Chole / Chickpeas", "eat", "🫘", "19g protein per cup cooked. Roasted chana = great high-protein snack.", null, "~270 kcal/cup", "19g/cup", "Lunch or as snack (roasted)"),
    FoodVerdict("Greek Yogurt / Hung Curd", "eat", "🥛", "Double the protein of regular curd. 10g per 100g.", null, "~59 kcal/100g", "10g/100g", "Post-workout or evening"),
    FoodVerdict("Roasted Chana", "eat", "🫘", "14g protein per 100g, cheap, portable snack.", null, "~360 kcal/100g", "14g/100g", "Evening snack"),
    FoodVerdict("Moong Dal Chilla", "eat", "🫓", "High protein pancake — 15g protein per 2 chillas.", null, "~150 kcal/2 chillas", "15g/2 chillas", "Breakfast"),
    FoodVerdict("Egg Whites", "eat", "🥚", "Pure protein, zero fat. 3.6g protein per white.", null, "~17 kcal/white", "3.6g/white", "Breakfast or post-workout"),
    FoodVerdict("Green Tea", "eat", "🍵", "Antioxidants + mild fat burn boost. No sugar. 2-3 cups/day.", null, "~2 kcal/cup", "0g", "Morning or pre-workout"),
    FoodVerdict("Papaya", "eat", "🍈", "Contains papain enzyme — natural laxative, relieves constipation and bloating.", null, "~43 kcal/100g", "0.5g/100g", "Morning on empty stomach"),
    FoodVerdict("Isabgol / Psyllium Husk", "eat", "🌾", "Best natural fiber supplement. 1 tsp in warm water before bed.", null, "~20 kcal/tsp", "0g", "Before bed with warm water"),
    FoodVerdict("Ajwain / Carom Seeds", "eat", "🌿", "Best for gas relief. Chew 1 tsp after meals.", null, "~5 kcal/tsp", "0g", "After heavy meals"),
    FoodVerdict("Flaxseeds", "eat", "🌱", "High fiber + omega-3. 1 tbsp ground in oats or curd.", null, "~37 kcal/tbsp", "1.3g/tbsp", "Morning with oats or curd"),
    FoodVerdict("Chia Seeds", "eat", "🌱", "Absorbs 10x water = gel that moves bowels. 1 tbsp soaked.", null, "~58 kcal/tbsp", "2g/tbsp", "Morning soaked in water"),
    FoodVerdict("Samosa", "avoid", "🔺", "Deep fried maida + potato = worst combo. 300+ kcal of bad carbs and trans fats.", "Baked sweet potato or sprouts chaat", "~300 kcal/samosa", "3g", null),
    FoodVerdict("Gulab Jamun", "avoid", "🍬", "Pure sugar + refined flour + deep fried. One = 150 kcal of zero nutrition.", "Dates or dark chocolate (1 piece)", "~150 kcal/piece", "1g", null),
    FoodVerdict("Coca Cola / Pepsi", "avoid", "🥤", "10 tsp sugar per can. Spikes insulin, kills fat burn.", "Coconut water or nimbu pani (no sugar)", "~140 kcal/can", "0g", null),
    FoodVerdict("Maggi / Instant Noodles", "avoid", "🍜", "Maida + MSG + sodium bomb. No protein, no fiber.", "Ragi noodles or oats upma", "~400 kcal/packet", "5g", null),
    FoodVerdict("White Bread", "avoid", "🍞", "Refined maida, spikes blood sugar fast. Zero fiber.", "Multigrain roti or millet roti", "~70 kcal/slice", "2g", null),
    FoodVerdict("Pizza", "avoid", "🍕", "Maida base + cheese + processed meat. 300+ kcal per slice.", "Homemade roti pizza with paneer + veggies", "~300 kcal/slice", "10g", null),
    FoodVerdict("Chai with Sugar", "avoid", "☕", "3-4 cups/day = 200+ empty calories from sugar alone.", "Black coffee or green tea (no sugar)", "~50 kcal/cup", "0g", null),
    FoodVerdict("Biscuits / Cookies", "avoid", "🍪", "Maida + sugar + palm oil. Even 'digestive' biscuits are junk.", "Makhana (roasted fox nuts) or almonds", "~50 kcal/biscuit", "0.5g", null),
    FoodVerdict("French Fries", "avoid", "🍟", "Deep fried potato = zero nutrition, high bad fat.", "Boiled potato chaat with chutney", "~300 kcal/serving", "3g", null),
    FoodVerdict("Ice Cream", "avoid", "🍦", "Sugar + cream = insulin spike + fat storage.", "Frozen yogurt (plain) or frozen banana", "~200 kcal/scoop", "3g", null),
    FoodVerdict("Packaged Juice", "avoid", "🧃", "Not real juice — mostly sugar water.", "Whole fruit instead — fiber slows sugar absorption", "~120 kcal/glass", "0g", null),
    FoodVerdict("Biryani (Outside)", "moderate", "🍚", "Restaurant biryani uses excess oil/ghee. Home-made OK.", "Home-cooked chicken pulao with brown rice", "~400 kcal/plate", "15g", "Lunch only, once a week max"),
    FoodVerdict("White Rice", "moderate", "🍚", "High glycemic, spikes sugar fast. OK post-workout.", "Brown rice, quinoa, or millets", "~200 kcal/cup", "4g", "Post-workout only, 1 cup"),
    FoodVerdict("Ghee", "moderate", "🧈", "Good fats but very calorie dense. Max 1 tsp/meal.", null, "~45 kcal/tsp", "0g", "1 tsp with roti, no more"),
    FoodVerdict("Alcohol / Beer", "avoid", "🍺", "Kills protein synthesis for 24-48h. Adds belly fat directly.", "Coconut water or sparkling water with lime", "~150 kcal/pint", "0g", null),
    FoodVerdict("Mithai / Sweets", "avoid", "🍬", "Sugar + ghee + maida. Even 1 ladoo = 200+ kcal.", "Dates with almond butter (1-2 pieces)", "~200 kcal/piece", "2g", null),
    FoodVerdict("Chips / Namkeen", "avoid", "🥔", "Fried + salt + refined oil. Addictive and calorie dense.", "Roasted makhana or roasted chana", "~150 kcal/small pack", "2g", null),
)

@HiltViewModel
class FoodCheckerViewModel @Inject constructor(private val repository: AppRepository) : ViewModel() {
    var scienceResult by mutableStateOf<JsonObject?>(null)
        private set
    var scienceLoading by mutableStateOf(false)
        private set

    fun checkFood(name: String) {
        viewModelScope.launch {
            scienceLoading = true
            scienceResult = null
            repository.foodCheck(name).onSuccess { scienceResult = it }.onFailure { scienceResult = null }
            scienceLoading = false
        }
    }

    fun clearScience() { scienceResult = null }
}

@Composable
fun FoodCheckerScreen(modifier: Modifier = Modifier, vm: FoodCheckerViewModel = hiltViewModel()) {
    var query by remember { mutableStateOf("") }
    val results = remember(query) {
        if (query.length < 2) emptyList()
        else FOOD_DATABASE.filter { it.name.contains(query, ignoreCase = true) }
    }

    LaunchedEffect(query) {
        if (query.length >= 3) {
            kotlinx.coroutines.delay(600)
            vm.checkFood(query)
        } else {
            vm.clearScience()
        }
    }

    Column(modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxWidth().background(SpectrumBrush).padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md),
        ) {
            Text("🔍 Food Checker", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Spacer(Modifier.height(4.dp))
            Text("Search any food — biology-based science tells you to eat or avoid", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Type a food name... (e.g. samosa, oats, paneer)") },
            modifier = Modifier.fillMaxWidth().padding(Spacing.screenHorizontal).padding(top = Spacing.md),
            shape = RoundedCornerShape(12.dp),
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary),
        )

        LazyColumn(
            Modifier.fillMaxSize().padding(horizontal = Spacing.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = Spacing.sm),
        ) {
            // Server science result card
            if (vm.scienceLoading) {
                item {
                    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))) {
                        Row(Modifier.padding(Spacing.md), verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(12.dp))
                            Text("Checking biology database...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            val sr = vm.scienceResult
            if (sr != null && sr.containsKey("science")) {
                item { ScienceResultCard(sr) }
            }

            if (query.length >= 2 && results.isEmpty() && sr == null && !vm.scienceLoading) {
                item {
                    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(Modifier.padding(Spacing.lg), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("🤔", fontSize = 32.sp)
                            Spacer(Modifier.height(8.dp))
                            Text("\"$query\" not in database yet", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text("General rule: if it's processed, fried, or has added sugar — avoid it.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            val displayList = if (query.length < 2) FOOD_DATABASE.sortedBy { it.verdict } else results
            if (query.length < 2) {
                item { Text("Browse all foods", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(vertical = Spacing.sm)) }
            }

            items(displayList) { food -> FoodVerdictCard(food) }
            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

@Composable
private fun ScienceResultCard(result: JsonObject) {
    var expanded by remember { mutableStateOf(false) }
    val food = result["food"]?.jsonPrimitive?.content ?: "Food"
    val verdict = result["verdict"]?.jsonPrimitive?.content ?: "unknown"
    val science = result["science"]?.jsonPrimitive?.content ?: ""
    val bodyEffect = result["bodyEffect"]?.jsonPrimitive?.content ?: ""
    val notes = result["conditionNotes"]?.jsonArray?.mapNotNull {
        val obj = it.jsonObject
        val cond = obj["condition"]?.jsonPrimitive?.content ?: return@mapNotNull null
        val note = obj["note"]?.jsonPrimitive?.content ?: ""
        val mech = obj["mechanism"]?.jsonPrimitive?.content ?: ""
        ConditionNote(cond, note, mech)
    } ?: emptyList()

    val (bg, accent) = when (verdict) {
        "eat" -> Color(0xFFE8F5E9) to BrandGreen
        "avoid" -> Color(0xFFFFEBEE) to KaizenCoral
        else -> Color(0xFFFFF8E1) to BrandAmber
    }

    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
        elevation = CardDefaults.cardElevation(4.dp),
    ) {
        Column(Modifier.padding(Spacing.md)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Science, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
                    Text("🧬 Biology Report: $food", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                }
                val verdictLabel = when (verdict) { "eat" -> "✅ EAT"; "avoid" -> "🚫 AVOID"; else -> "⚠️ MODERATE" }
                Text(verdictLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = accent,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(accent.copy(alpha = 0.15f)).padding(horizontal = 10.dp, vertical = 4.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(science.ifEmpty { bodyEffect }, style = MaterialTheme.typography.bodySmall, color = Color(0xFF37474F), lineHeight = 18.sp)

            if (notes.isNotEmpty() || bodyEffect.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth().clickable { expanded = !expanded },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("🔬 Detailed Biology", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = accent)
                    Spacer(Modifier.weight(1f))
                    Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null, tint = accent)
                }
                AnimatedVisibility(expanded, enter = expandVertically(), exit = shrinkVertically()) {
                    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (bodyEffect.isNotEmpty() && bodyEffect != science) {
                            Text("Body Effect:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = accent)
                            Text(bodyEffect, style = MaterialTheme.typography.bodySmall, lineHeight = 16.sp)
                        }
                        for (note in notes) {
                            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.6f).compositeOver(MaterialTheme.colorScheme.surface))) {
                                Column(Modifier.padding(8.dp)) {
                                    Text("🏥 ${note.condition}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = accent)
                                    Text(note.note, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                    if (note.mechanism.isNotEmpty()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text("⚙️ ${note.mechanism}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF546E7A), lineHeight = 15.sp, fontSize = 11.sp)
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
private fun FoodVerdictCard(food: FoodVerdict) {
    val (bg, accent, label) = when (food.verdict) {
        "eat" -> Triple(BrandGreen.copy(alpha = 0.08f), BrandGreen, "✅ EAT")
        "avoid" -> Triple(KaizenCoral.copy(alpha = 0.08f), KaizenCoral, "🚫 AVOID")
        else -> Triple(BrandAmber.copy(alpha = 0.08f), BrandAmber, "⚠️ MODERATE")
    }

    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
        elevation = CardDefaults.cardElevation(2.dp),
    ) {
        Column(Modifier.padding(Spacing.md)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(food.emoji, fontSize = 24.sp)
                    Column {
                        Text(food.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                        Text("${food.calories} · ${food.protein} protein", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = accent,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(accent.copy(alpha = 0.15f)).padding(horizontal = 10.dp, vertical = 4.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(food.reason, style = MaterialTheme.typography.bodySmall, color = Color(0xFF37474F), lineHeight = 16.sp)
            if (food.bestTime != null) {
                Spacer(Modifier.height(4.dp))
                Text("⏰ Best time: ${food.bestTime}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium, color = accent)
            }
            if (food.alternative != null) {
                Spacer(Modifier.height(4.dp))
                Text("💡 Instead: ${food.alternative}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = BrandGreen)
            }
        }
    }
}
