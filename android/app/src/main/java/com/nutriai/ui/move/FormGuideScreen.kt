package com.nutriai.ui.move

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import com.nutriai.ui.components.Card
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nutriai.ui.theme.Spacing

private val Sharp = RoundedCornerShape(14.dp)

data class FormGuideEntry(
    val name: String,
    val muscleGroup: String,
    val difficulty: String,
    val equipment: String,
    val steps: List<String>,
    val tips: List<String>,
    val commonMistakes: List<String>,
    val breathing: String,
    val tempo: String,
    val gripNote: String? = null,
    val animationType: AnimationType = AnimationType.UP_DOWN,
)

enum class AnimationType { UP_DOWN, PULL, PUSH, ROTATE, CURL }

private val GUIDES = listOf(
    FormGuideEntry("Barbell Bench Press", "Chest", "Intermediate", "Barbell + Bench",
        steps = listOf("Lie flat on bench, feet flat on floor", "Grip bar slightly wider than shoulders", "Unrack and lower bar to mid-chest (3 sec down)", "Touch chest lightly, pause 1 sec", "Press up explosively to lockout"),
        tips = listOf("Retract shoulder blades — squeeze them together like holding a pencil", "Arch back slightly for stability, NOT for ego lifting", "Drive feet into floor for leg drive"),
        commonMistakes = listOf("Flaring elbows 90° — keep 45-75° angle", "Bouncing bar off chest", "Lifting hips off bench"),
        breathing = "Inhale on the way down, exhale pressing up", tempo = "3-1-2-0",
        gripNote = "For angled wrists: use EZ bar or dumbbells to reduce wrist strain"
    ),
    FormGuideEntry("Dumbbell Bicep Curl", "Biceps", "Beginner", "Dumbbells",
        steps = listOf("Stand with dumbbells at sides, palms forward", "Curl up keeping elbows pinned to sides", "Squeeze bicep hard at top for 2 sec", "Lower slowly (3-4 sec) to full extension"),
        tips = listOf("Don't swing body — if you swing, weight is too heavy", "Supinate (turn pinky up) at top for peak contraction", "Full range of motion — go ALL the way down"),
        commonMistakes = listOf("Using momentum/swinging hips", "Not going to full extension at bottom", "Moving elbows forward during curl"),
        breathing = "Exhale curling up, inhale on the way down", tempo = "3-2-2-0",
        gripNote = "For angled wrists: use hammer curls (neutral grip) or EZ bar curls — reduces wrist stress significantly"
    ),
    FormGuideEntry("Lat Pulldown", "Back", "Beginner", "Cable Machine",
        steps = listOf("Grip bar wider than shoulders", "Sit with thighs locked under pad", "Pull bar to upper chest, leading with elbows", "Squeeze shoulder blades together at bottom", "Return slowly to full stretch at top"),
        tips = listOf("Lean back slightly (15°) — not too much", "Think about pulling elbows to your back pockets", "Full stretch at top — let lats extend completely"),
        commonMistakes = listOf("Pulling bar behind neck (shoulder injury risk)", "Using too much body momentum", "Not full range — stopping short at top"),
        breathing = "Exhale pulling down, inhale releasing up", tempo = "2-1-3-1",
        gripNote = "For angled wrists: use neutral grip attachment or V-bar for comfort"
    ),
    FormGuideEntry("Barbell Squat", "Legs", "Intermediate", "Barbell + Rack",
        steps = listOf("Bar on upper traps, feet shoulder-width, toes slightly out", "Brace core hard — take a deep breath", "Sit back and down, knees tracking over toes", "Go to parallel or below (hip crease below knee)", "Drive up through heels, squeeze glutes at top"),
        tips = listOf("Look straight ahead or slightly up", "Keep chest up throughout — don't fold forward", "Knees should push OUT, not cave in"),
        commonMistakes = listOf("Heels coming off floor (use heel wedge or plates)", "Knees caving inward", "Butt wink at bottom (reduce depth slightly)"),
        breathing = "Big breath before descent, hold during rep, exhale at top", tempo = "3-1-2-0"
    ),
    FormGuideEntry("Lateral Raise", "Shoulders", "Beginner", "Dumbbells",
        steps = listOf("Stand with light dumbbells at sides", "Raise arms to sides until parallel to floor", "Lead with elbows, not hands — pour water from a jug", "Hold 1 sec at top", "Lower slowly (3 sec)"),
        tips = listOf("Use LIGHT weight — 5-10kg is enough", "15-20 reps for shoulders — they respond to volume", "Slight forward lean to target medial delt better"),
        commonMistakes = listOf("Going too heavy and using traps", "Raising above shoulder height", "Swinging body"),
        breathing = "Exhale raising, inhale lowering", tempo = "2-1-3-0"
    ),
    FormGuideEntry("Plank", "Core/Abs", "Beginner", "Bodyweight",
        steps = listOf("Forearms on floor, elbows under shoulders", "Body in straight line from head to heels", "Squeeze glutes and brace core", "Hold for target time (30-90 sec)", "Don't let hips sag or pike up"),
        tips = listOf("Imagine pulling elbows toward toes (engages abs harder)", "Squeeze a coin between your glutes", "Breathe normally — don't hold breath"),
        commonMistakes = listOf("Hips sagging (lower back pain risk)", "Hips too high (pike position)", "Looking forward instead of down"),
        breathing = "Breathe normally throughout — shallow but steady", tempo = "Hold"
    ),
    FormGuideEntry("Deadlift", "Back/Legs", "Advanced", "Barbell",
        steps = listOf("Stand with feet hip-width, bar over mid-foot", "Bend and grip bar just outside knees", "Chest up, back flat, lats engaged", "Drive through heels, bar stays close to shins", "Lock out hips and shoulders together at top"),
        tips = listOf("Bar should scrape your shins — keep it close", "Think about pushing the floor away, not pulling bar up", "Squeeze glutes at lockout — don't hyperextend back"),
        commonMistakes = listOf("Rounding lower back (injury risk!)", "Bar drifting away from body", "Jerking the bar off floor — smooth pull"),
        breathing = "Big breath before pull, hold during rep", tempo = "1-0-3-1"
    ),
    FormGuideEntry("Face Pull", "Rear Delts", "Beginner", "Cable Machine",
        steps = listOf("Set cable at face height with rope attachment", "Pull rope to face, splitting ends to either side", "Externally rotate — hands end up beside ears", "Squeeze rear delts for 2 sec", "Return slowly"),
        tips = listOf("Essential for shoulder health — do 3-4x per week", "Light weight, high reps (15-20)", "Great for posture correction"),
        commonMistakes = listOf("Using too much weight", "Not externally rotating at end", "Standing too close to cable"),
        breathing = "Exhale pulling, inhale returning", tempo = "2-2-2-0"
    ),
    FormGuideEntry("Wrist Curl", "Forearms", "Beginner", "Dumbbell/Barbell",
        steps = listOf("Sit on bench, forearms resting on thighs", "Palms up, wrists hanging over knees", "Curl wrists up, squeezing forearms at top", "Lower slowly to full extension", "Do both palms-up AND palms-down (reverse)"),
        tips = listOf("Train forearms 3-4x/week — they recover fast", "Farmer walks are great for overall forearm size", "Dead hangs build grip AND forearm simultaneously"),
        commonMistakes = listOf("Moving forearms — only wrists should move", "Going too heavy — forearms need high reps (15-25)", "Skipping reverse curls — hits extensors"),
        breathing = "Breathe normally", tempo = "2-1-2-0",
        gripNote = "For angled wrists: use dumbbells instead of barbell — allows natural wrist angle"
    ),
    FormGuideEntry("Russian Twist", "Abs/Obliques", "Beginner", "Bodyweight/Plate",
        steps = listOf("Sit with knees bent, lean back 45°", "Feet off floor (harder) or on floor (easier)", "Rotate torso side to side, touching floor each side", "Keep core braced throughout", "15-20 reps each side"),
        tips = listOf("Start with no weight — add plate when easy", "Slow and controlled — don't use momentum", "Great for waist reduction when combined with deficit"),
        commonMistakes = listOf("Only moving arms, not rotating torso", "Going too fast", "Rounding back"),
        breathing = "Exhale on each twist", tempo = "1-0-1-0"
    ),
)

@Composable
fun FormGuideScreen() {
    var selectedGuide by remember { mutableStateOf<FormGuideEntry?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Text("📖 Exercise Form Guide", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Proper form = more gains + zero injuries", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        if (selectedGuide == null) {
            val groups = GUIDES.groupBy { it.muscleGroup }
            groups.forEach { (group, exercises) ->
                Text(group, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                exercises.forEach { guide ->
                    Card(
                        shape = Sharp,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth().clickable { selectedGuide = guide },
                    ) {
                        Row(Modifier.padding(Spacing.md), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                            Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                                Text("🏋️", fontSize = 18.sp)
                            }
                            Column(Modifier.weight(1f)) {
                                Text(guide.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                Text("${guide.difficulty} · ${guide.equipment}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("→", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        } else {
            val guide = selectedGuide!!
            TextButton(onClick = { selectedGuide = null }) { Text("← Back to list") }

            // Animated stick figure
            StickFigureAnimation(guide.animationType)

            Card(shape = Sharp, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(Spacing.md)) {
                    Text(guide.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("${guide.muscleGroup} · ${guide.difficulty} · ${guide.equipment}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                    Text("⏱️ Tempo: ${guide.tempo}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }

            // Steps
            Card(shape = Sharp, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Text("📋 Steps", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    guide.steps.forEachIndexed { i, step ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.size(24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                                Text("${i + 1}", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            Text(step, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            // Breathing
            Card(shape = Sharp, colors = CardDefaults.cardColors(containerColor = Color(0xFF38BDF8).copy(alpha = 0.1f).compositeOver(MaterialTheme.colorScheme.surface))) {
                Row(Modifier.padding(Spacing.md), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🫁", fontSize = 24.sp)
                    Column {
                        Text("Breathing", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text(guide.breathing, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // Tips
            Card(shape = Sharp, colors = CardDefaults.cardColors(containerColor = Color(0xFF10B981).copy(alpha = 0.1f).compositeOver(MaterialTheme.colorScheme.surface))) {
                Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("✅ Pro Tips", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                    guide.tips.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                }
            }

            // Common mistakes
            Card(shape = Sharp, colors = CardDefaults.cardColors(containerColor = Color(0xFFEF4444).copy(alpha = 0.1f).compositeOver(MaterialTheme.colorScheme.surface))) {
                Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("❌ Common Mistakes", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color(0xFFEF4444))
                    guide.commonMistakes.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                }
            }

            // Grip adaptation note
            guide.gripNote?.let { note ->
                Card(shape = Sharp, colors = CardDefaults.cardColors(containerColor = Color(0xFFFFB547).copy(alpha = 0.15f).compositeOver(MaterialTheme.colorScheme.surface))) {
                    Row(Modifier.padding(Spacing.md), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("🤲", fontSize = 24.sp)
                        Column {
                            Text("Grip Adaptation (for your wrist angle)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color(0xFFD97706))
                            Text(note, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StickFigureAnimation(type: AnimationType) {
    val infiniteTransition = rememberInfiniteTransition(label = "exercise")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, easing = EaseInOutCubic), RepeatMode.Reverse),
        label = "motion",
    )

    val lineColor = MaterialTheme.colorScheme.primary
    val jointColor = MaterialTheme.colorScheme.tertiary

    Canvas(Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))) {
        val cx = size.width / 2
        val cy = size.height / 2
        val scale = size.height / 200f

        val headY = when (type) {
            AnimationType.UP_DOWN -> cy - 60 * scale + progress * 30 * scale
            AnimationType.CURL -> cy - 60 * scale
            else -> cy - 60 * scale + progress * 15 * scale
        }

        // Head
        drawCircle(lineColor, 14 * scale, Offset(cx, headY))
        // Body
        val bodyBottom = headY + 60 * scale
        drawLine(lineColor, Offset(cx, headY + 14 * scale), Offset(cx, bodyBottom), 3 * scale)

        // Arms
        val armAngle = when (type) {
            AnimationType.CURL -> progress * 90f
            AnimationType.PUSH -> 90f - progress * 60f
            AnimationType.PULL -> 30f + progress * 60f
            else -> 45f + progress * 30f
        }
        val armLen = 40 * scale
        val armRadians = Math.toRadians(armAngle.toDouble())
        val shoulderY = headY + 20 * scale
        drawLine(lineColor, Offset(cx, shoulderY), Offset(cx - (armLen * kotlin.math.cos(armRadians)).toFloat(), shoulderY + (armLen * kotlin.math.sin(armRadians)).toFloat()), 3 * scale)
        drawLine(lineColor, Offset(cx, shoulderY), Offset(cx + (armLen * kotlin.math.cos(armRadians)).toFloat(), shoulderY + (armLen * kotlin.math.sin(armRadians)).toFloat()), 3 * scale)

        // Legs
        val legAngle = when (type) {
            AnimationType.UP_DOWN -> 20f + progress * 40f
            else -> 30f
        }
        val legLen = 50 * scale
        val legRadians = Math.toRadians(legAngle.toDouble())
        drawLine(lineColor, Offset(cx, bodyBottom), Offset(cx - (legLen * kotlin.math.sin(legRadians)).toFloat(), bodyBottom + (legLen * kotlin.math.cos(legRadians)).toFloat()), 3 * scale)
        drawLine(lineColor, Offset(cx, bodyBottom), Offset(cx + (legLen * kotlin.math.sin(legRadians)).toFloat(), bodyBottom + (legLen * kotlin.math.cos(legRadians)).toFloat()), 3 * scale)

        // Joints
        val jointR = 4 * scale
        drawCircle(jointColor, jointR, Offset(cx, shoulderY))
        drawCircle(jointColor, jointR, Offset(cx, bodyBottom))
    }

    Text("👆 Animated form preview", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = Spacing.md))
}
