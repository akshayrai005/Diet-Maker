package com.nutriai.ui.home

import com.nutriai.ui.theme.SpectrumBrush
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalView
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nutriai.ui.badges.BadgesScreen
import com.nutriai.ui.barcode.BarcodeScreen
import com.nutriai.ui.checkin.CheckinScreen
import com.nutriai.ui.theme.BrandGreen
import com.nutriai.ui.theme.HydrationColor
import com.nutriai.ui.theme.KaizenCoral
import com.nutriai.ui.theme.KaizenLavender
import com.nutriai.ui.theme.MovementColor
import com.nutriai.ui.theme.NutritionColor
import com.nutriai.ui.theme.RecoveryColor
import com.nutriai.ui.theme.Spacing
import com.nutriai.ui.family.FamilyScreen
import com.nutriai.ui.reports.ReportsScreen
import com.nutriai.ui.body.BodyScreen
import com.nutriai.ui.settings.SettingsScreen

private val Sharp = RoundedCornerShape(14.dp)

private data class ProfileItem(val key: String, val emoji: String, val label: String, val subtitle: String, val tint: Color = BrandGreen)
private data class ProfileGroup(val title: String, val emoji: String, val items: List<ProfileItem>)

private val GROUPS = listOf(
    ProfileGroup(
        "Your Health", "❤️",
        listOf(
            ProfileItem("progress", "📈", "Progress", "Measurements & photos", NutritionColor),
            ProfileItem("body", "📸", "Body", "Body check photos", NutritionColor),
            ProfileItem("physique", "🏋️", "Body type", "Current vs. goal physique", MovementColor),
            ProfileItem("vitals", "❤️", "Vitals", "Heart rate, sleep, stress", KaizenCoral),
            ProfileItem("wearable", "⌚", "Wearable", "Smartwatch & fitness band data", HydrationColor),
            ProfileItem("history", "📜", "History", "Past logs & trends", BrandGreen),
        ),
    ),
    ProfileGroup(
        "Your Plan", "📋",
        listOf(
            ProfileItem("dayplan", "⏰", "Day Plan", "Full daily schedule: wake → sleep", KaizenCoral),
            ProfileItem("foodcheck", "🔍", "Food Check", "Search any food — eat or avoid?", NutritionColor),
            ProfileItem("plan", "📅", "Plan", "Plan tomorrow's food & workout", MovementColor),
            ProfileItem("coach", "🤖", "AI Coach Chat", "Ask anything — diet, exercise, health", KaizenLavender),
            ProfileItem("checkin", "⚖️", "Check-in", "Weekly weigh-in", BrandGreen),
            ProfileItem("grocery", "🛒", "Grocery", "Shopping list from your plan", NutritionColor),
            ProfileItem("office", "🏢", "Office", "Work-day eating & routine", RecoveryColor),
            ProfileItem("healthhub", "🏥", "Health Hub", "Comeback • Sick Day • Female Plan", KaizenLavender),
            ProfileItem("healthscience", "🧬", "Health Science Lab", "Biology-backed food science — steamed, millets, protein", RecoveryColor),
            ProfileItem("elitediet", "🏆", "Elite Athlete Diets", "Virat Kohli vs Bodybuilder — meal patterns", MovementColor),
            ProfileItem("weeklyreview", "📊", "Weekly Review", "Score, highlights & next week plan", BrandGreen),
        ),
    ),
    ProfileGroup(
        "Workout Tools", "🏋️",
        listOf(
            ProfileItem("resttimer", "⏱️", "Rest Timer", "Countdown between sets", MovementColor),
            ProfileItem("onerm", "🏋️", "1RM Calculator", "Estimate your one-rep max", KaizenCoral),
            ProfileItem("exercisehistory", "📈", "Exercise History", "Track progression per exercise", NutritionColor),
            ProfileItem("formguide", "📖", "Form Guide", "Proper form with animated demos", KaizenLavender),
            ProfileItem("videolibrary", "🎬", "Video Library", "Watch exercise demos in-app", KaizenCoral),
            ProfileItem("exercisesettings", "⚙️", "Exercise Settings", "Workout time, rest days, rest timer", BrandGreen),
        ),
    ),
    ProfileGroup(
        "Body", "💪",
        listOf(
            ProfileItem("photocompare", "📸", "Before / After", "Side-by-side progress photos", KaizenLavender),
            ProfileItem("recovery", "🔋", "Recovery Dashboard", "Sleep, muscle recovery, deficit tracking", MovementColor),
            ProfileItem("shareprogress", "📤", "Share Progress", "Share your transformation journey", KaizenCoral),
            ProfileItem("watertracker", "💧", "Water Tracker", "Track daily hydration with ring chart", HydrationColor),
            ProfileItem("transformation", "🔮", "Transformation Timeline", "12-month projection — weight, waist, chest, arms", NutritionColor),
        ),
    ),
    ProfileGroup(
        "Wellness", "🧘",
        listOf(
            ProfileItem("mind", "🧠", "Mind", "Mindfulness & wellness", RecoveryColor),
            ProfileItem("discipline", "🎯", "Discipline", "Habit tracking", NutritionColor),
            ProfileItem("badges", "🏅", "Badges", "Achievements", com.nutriai.ui.theme.AppPalette.stop(0)),
            ProfileItem("social", "👥", "Social", "Friends, challenges & leaderboard", HydrationColor),
        ),
    ),
    ProfileGroup(
        "Tools", "🔧",
        listOf(
            ProfileItem("medications", "💊", "Medications", "Reminders & log", KaizenCoral),
            ProfileItem("supplements", "🥤", "Supplements", "Trusted, evidence-based options", MovementColor),
            ProfileItem("family", "👨‍👩‍👧", "Family", "Shared household", HydrationColor),
            ProfileItem("reports", "📊", "Reports", "Download PDF", BrandGreen),
            ProfileItem("barcode", "📷", "Barcode", "Scan a product", MovementColor),
        ),
    ),
    ProfileGroup(
        "Account", "⚙️",
        listOf(
            ProfileItem("settings", "⚙️", "Settings", "", Color(0xFF627069)),
        ),
    ),
)

@Composable
fun MoreScreen(
    modifier: Modifier = Modifier,
    onEditProfile: () -> Unit = {},
    onLoggedOut: () -> Unit = {},
    initialPage: String? = null,
) {
    var selected by remember { mutableStateOf<String?>(initialPage) }
    val profileScrollState = rememberScrollState()

    androidx.activity.compose.BackHandler(enabled = selected != null) { selected = null }

    when (selected) {
        null -> ProfileMenu(modifier, profileScrollState) { selected = it }
        else -> Column(modifier.fillMaxSize()) {
            // Back header with gradient
            Box(
                Modifier.fillMaxWidth()
                    .background(SpectrumBrush)
                    .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.sm),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    IconButton(onClick = { selected = null }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        GROUPS.flatMap { it.items }.firstOrNull { it.key == selected }?.label ?: "Profile",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                    )
                }
            }
            when (selected) {
                "dayplan" -> com.nutriai.ui.schedule.DayPlanScreen(Modifier.fillMaxSize())
                "foodcheck" -> com.nutriai.ui.schedule.FoodCheckerScreen(Modifier.fillMaxSize())
                "healthhub" -> com.nutriai.ui.schedule.HealthHubScreen()
                "healthscience" -> com.nutriai.ui.health.HealthScienceScreen(Modifier.fillMaxSize())
                "elitediet" -> com.nutriai.ui.health.EliteDietScreen(Modifier.fillMaxSize())
                "plan" -> com.nutriai.ui.plan.PlanScreen(Modifier.fillMaxSize())
                "grocery" -> com.nutriai.ui.grocery.GroceryScreen(Modifier.fillMaxSize())
                "office" -> com.nutriai.ui.lifestyle.LifestyleScreen(Modifier.fillMaxSize())
                "mind" -> com.nutriai.ui.wellness.WellnessScreen(Modifier.fillMaxSize())
                "coach" -> com.nutriai.ui.coach.CoachScreen(Modifier.fillMaxSize())
                "discipline" -> com.nutriai.ui.discipline.DisciplineScreen(Modifier.fillMaxSize())
                "vitals" -> com.nutriai.ui.vitals.VitalsScreen(Modifier.fillMaxSize())
                "medications" -> com.nutriai.ui.medications.MedicationsScreen(Modifier.fillMaxSize())
                "supplements" -> com.nutriai.ui.supplements.SupplementsScreen(Modifier.fillMaxSize())
                "checkin" -> CheckinScreen(Modifier.fillMaxSize())
                "physique" -> com.nutriai.ui.bodytype.BodyTypeScreen(Modifier.fillMaxSize())
                "body" -> BodyScreen(Modifier.fillMaxSize())
                "progress" -> com.nutriai.ui.body.ProgressScreen(Modifier.fillMaxSize())
                "history" -> com.nutriai.ui.history.HistoryScreen(Modifier.fillMaxSize())
                "barcode" -> BarcodeScreen(Modifier.fillMaxSize())
                "reports" -> ReportsScreen(Modifier.fillMaxSize())
                "badges" -> BadgesScreen(Modifier.fillMaxSize())
                "family" -> FamilyScreen(Modifier.fillMaxSize())
                "weeklyreview" -> com.nutriai.ui.schedule.WeeklyInsightsScreen()
                "resttimer" -> com.nutriai.ui.move.RestTimerScreen()
                "onerm" -> com.nutriai.ui.move.OneRMScreen()
                "exercisehistory" -> com.nutriai.ui.move.ExerciseHistoryScreen()
                "photocompare" -> com.nutriai.ui.body.PhotoCompareScreen()
                "formguide" -> com.nutriai.ui.move.FormGuideScreen()
                "videolibrary" -> com.nutriai.ui.move.VideoLibraryScreen()
                "recovery" -> com.nutriai.ui.schedule.RecoveryScreen()
                "shareprogress" -> com.nutriai.ui.schedule.ShareProgressScreen()
                "watertracker" -> com.nutriai.ui.schedule.WaterTrackerScreen()
                "exercisesettings" -> com.nutriai.ui.schedule.ExerciseSettingsScreen()
                "social" -> com.nutriai.ui.social.SocialScreen()
                "wearable" -> com.nutriai.ui.wearable.WearableScreen()
                "transformation" -> com.nutriai.ui.body.TransformationScreen()
                "settings" -> SettingsScreen(
                    onEditProfile = onEditProfile,
                    onLoggedOut = onLoggedOut,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun ProfileMenu(modifier: Modifier = Modifier, scrollState: androidx.compose.foundation.ScrollState = rememberScrollState(), onSelect: (String) -> Unit) {
    Column(
        modifier.fillMaxSize().verticalScroll(scrollState),
    ) {
        // Profile header with gradient
        Box(
            Modifier
                .fillMaxWidth()
                .background(SpectrumBrush)
                .padding(horizontal = Spacing.screenHorizontal)
                .padding(top = Spacing.xxl, bottom = Spacing.xl),
        ) {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier.size(72.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("👤", fontSize = 32.sp)
                }
                Spacer(Modifier.height(Spacing.sm))
                Text("Your Profile", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
                Text("🌟 Health & wellness hub", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
            }
        }

        Spacer(Modifier.height(Spacing.md))

        // Groups as plain cards
        GROUPS.forEach { group ->
            Column(Modifier.padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.xs)) {
                Text(
                    "${group.emoji} ${group.title}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = Spacing.xs),
                )
                Card(
                    Modifier.fillMaxWidth(),
                    shape = Sharp,
                    elevation = CardDefaults.cardElevation(2.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(Modifier.padding(vertical = 4.dp)) {
                        group.items.forEachIndexed { index, item ->
                            ProfileMenuRow(item = item, onClick = { onSelect(item.key) })
                            if (index != group.items.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 52.dp),
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(Spacing.xl))
    }
}

@Composable
private fun ProfileMenuRow(item: ProfileItem, onClick: () -> Unit) {
    val view = LocalView.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK); onClick() }
            .padding(horizontal = Spacing.md, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(36.dp).clip(Sharp).background(item.tint.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(item.emoji, fontSize = 16.sp)
        }
        Column(Modifier.weight(1f)) {
            Text(item.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            if (item.subtitle.isNotBlank()) {
                Text(item.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
            }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f), modifier = Modifier.size(16.dp))
    }
}
