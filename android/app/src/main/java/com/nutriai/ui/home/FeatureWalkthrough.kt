package com.nutriai.ui.home

import android.content.Context
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import com.nutriai.ui.components.Card
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

data class WalkthroughStep(
    val emoji: String,
    val title: String,
    val description: String,
)

private val steps = listOf(
    WalkthroughStep("🏠", "Today Tab", "Your daily dashboard — calories, protein, water, and workout status at a glance. Tap any card to log."),
    WalkthroughStep("❤️", "Vitals Tab", "Track your body measurements, sleep, steps, and health metrics synced from Health Connect."),
    WalkthroughStep("🍽️", "Diet Tab", "AI-powered meal plans, food detection via camera, barcode scanner, and quick one-tap logging."),
    WalkthroughStep("🏋️", "Move Tab", "Auto-assigned workouts with animated GIF demos, rest timer, 1RM calculator, and form guides."),
    WalkthroughStep("👤", "Profile → Your Plan", "Full daily schedule from wake-up to sleep. Exercise settings, comeback protocol, sick-day mode."),
    WalkthroughStep("📊", "Profile → Reports", "Weekly review with grades, body measurement charts, progress photos, and trend analysis."),
    WalkthroughStep("🏥", "Profile → Health Hub", "Comeback after skipping days, sick-day adjustments, and female cycle-aware training."),
    WalkthroughStep("🏆", "Profile → Social", "Friend challenges, weekly leaderboard, partner workouts, and share your progress."),
    WalkthroughStep("⚙️", "Profile → Settings", "Set workout time, rest days, default rest between sets, and notification preferences."),
    WalkthroughStep("🔔", "Notifications", "Push reminders for every meal, water, and workout — personalized from your actual daily plan."),
)

private const val PREF_KEY = "walkthrough_shown_v2"

@Composable
fun FeatureWalkthrough(onDismiss: () -> Unit = {}) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("kaizen_app", Context.MODE_PRIVATE)

    var shown by remember { mutableStateOf(prefs.getBoolean(PREF_KEY, false)) }
    var currentStep by remember { mutableIntStateOf(0) }

    if (shown) return

    Dialog(
        onDismissRequest = {
            prefs.edit().putBoolean(PREF_KEY, true).apply()
            shown = true
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.85f))
                .clickable { },
            contentAlignment = Alignment.Center,
        ) {
            Card(
                Modifier
                    .fillMaxWidth(0.88f)
                    .wrapContentHeight(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(8.dp),
            ) {
                Column(
                    Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (currentStep == 0) {
                        Text("Welcome to Kaizen! 🎯", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(4.dp))
                        Text("Your digital fitness trainer", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(16.dp))
                    }

                    val step = steps[currentStep]

                    AnimatedContent(
                        targetState = currentStep,
                        transitionSpec = {
                            (slideInHorizontally { it } + fadeIn()) togetherWith
                                    (slideOutHorizontally { -it } + fadeOut())
                        },
                        label = "walkthrough",
                    ) { idx ->
                        val s = steps[idx]
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(s.emoji, fontSize = 48.sp)
                            Spacer(Modifier.height(12.dp))
                            Text(s.title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(8.dp))
                            Text(s.description, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, lineHeight = 20.sp)
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    // Dots
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        steps.forEachIndexed { i, _ ->
                            Box(
                                Modifier
                                    .size(if (i == currentStep) 10.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (i == currentStep) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                    )
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TextButton(onClick = {
                            prefs.edit().putBoolean(PREF_KEY, true).apply()
                            shown = true
                            onDismiss()
                        }) {
                            Text("Skip")
                        }

                        Button(
                            onClick = {
                                if (currentStep < steps.lastIndex) {
                                    currentStep++
                                } else {
                                    prefs.edit().putBoolean(PREF_KEY, true).apply()
                                    shown = true
                                    onDismiss()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(if (currentStep < steps.lastIndex) "Next" else "Get Started! 💪")
                        }
                    }
                }
            }
        }
    }
}
