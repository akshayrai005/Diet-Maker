package com.nutriai.data.remote.dto

import kotlinx.serialization.Serializable

// ---- Auth ----
@Serializable
data class RegisterRequest(
    val email: String,
    val password: String,
    val firstName: String,
    val lastName: String,
    val phone: String? = null,
)

@Serializable
data class LoginRequest(val email: String, val password: String)

@Serializable
data class VerifyIdentityRequest(val email: String, val dob: String)

@Serializable
data class VerifyIdentityResponse(val verified: Boolean = false)

@Serializable
data class ResetPasswordRequest(val email: String, val dob: String, val newPassword: String)

@Serializable
data class Tokens(val accessToken: String, val refreshToken: String, val expiresIn: Long)

@Serializable
data class PublicUser(
    val id: String,
    val email: String,
    val firstName: String,
    val lastName: String,
    val role: String,
)

@Serializable
data class AuthResponse(val user: PublicUser, val tokens: Tokens)

@Serializable
data class RefreshRequest(val refreshToken: String)

@Serializable
data class TokensResponse(val tokens: Tokens)

@Serializable
data class MeResponse(val user: PublicUser)

// ---- Profile ----
@Serializable
data class SensitiveData(
    val sex: String,
    val gender: String? = null,
    val genderSelfDescribe: String? = null,
    val occupation: String? = null,
    val budgetTier: String? = null,
    val dietStrictness: String? = null,
    val pantryTags: List<String>? = null,
    val kitchen: String? = null,
    val livingSituation: String? = null,
    val availableFoodIds: List<String>? = null,
    val fitnessLevel: String? = null,
    val intensityPreference: String? = null,
    val dob: String,
    val currentWeightKg: Double,
    val targetWeightKg: Double,
    val targetDate: String? = null,
    val waistCm: Double? = null,
    val neckCm: Double? = null,
    val hipCm: Double? = null,
    val chestCm: Double? = null,
    val armCm: Double? = null,
    // Goal measurements - what the user wants to reach, shown alongside current on Progress.
    val targetWaistCm: Double? = null,
    val targetChestCm: Double? = null,
    val targetArmCm: Double? = null,
    val conditions: List<String> = emptyList(),
    val allergies: List<String> = emptyList(),
    val desiredWeeklyLossKg: Double? = null,
    val fastDayOfWeek: Int? = null,
    val exerciseLocation: String? = null,
    val bodyGoal: String? = null,
    val workoutRestDay: Int? = null,
    val smoking: String? = null,
    val alcohol: String? = null,
    val contraception: String? = null,
    // Phase 4: family history of chronic conditions (diabetes, heart_disease, hypertension,
    // stroke, cancer, thyroid). Optional/additive - older payloads simply omit it.
    val familyHistory: List<String> = emptyList(),
    // Physique/training preferences. Optional/additive - the server ignores them when absent.
    // physiqueGoal ∈ recomp | lean_bulk | cut | maintain (null = not specified).
    // priorityMuscles ⊆ shoulders, back, chest, arms, legs, glutes, core (max 4).
    val physiqueGoal: String? = null,
    val priorityMuscles: List<String> = emptyList(),
    // Preferred training split ∈ full_body | push_pull_legs | upper_lower | body_part | fat_loss.
    // null = auto (server derives it from the goal). Optional/additive - older payloads omit it and
    // the server regenerates the Move plan from this value.
    val trainingSplit: String? = null,
    // Goal-timeline: how fast the user wants to reach targetWeightKg, in weeks (1-260).
    // Optional/additive - the server clamps to a safe pace and older payloads simply omit it.
    val targetTimeframeWeeks: Int? = null,
    // Office/lifestyle eating pattern (spec Section 6) - drives the meal-slot distribution server-side.
    val eatingPattern: String? = null,
    // Visual body-type selector (spec Section 4): current + goal physique.
    val bodyTypeCurrent: String? = null,
    val bodyTypeGoal: String? = null,
    // Gym membership (spec Section 5): join date (yyyy-MM-dd) + duration → progressive-overload phase.
    val gymJoinDate: String? = null,
    val gymMembershipMonths: Int? = null,
    // User-chosen day→focus overrides for a "body_part" trainingSplit (weekday "0".."6" → a focus
    // label from that split's rotation, or "Rest"). Optional/additive - server falls back to the
    // normal auto-rotation when absent.
    val bodyPartDayFocus: Map<String, String>? = null,
    // Extra measurements + goals for the goal-feasibility check (all optional/additive).
    val thighCm: Double? = null,
    val targetThighCm: Double? = null,
    val forearmCm: Double? = null,
    val targetForearmCm: Double? = null,
    val targetBodyFatPct: Double? = null,
)

// ---- Goal feasibility ("is this target realistic, and how long?") ----
@Serializable
data class FeasibilityRequest(
    val sex: String, val heightCm: Double, val weightKg: Double,
    val targetWeightKg: Double? = null, val waistCm: Double? = null, val targetWaistCm: Double? = null,
    val chestCm: Double? = null, val targetChestCm: Double? = null, val armCm: Double? = null, val targetArmCm: Double? = null,
    val thighCm: Double? = null, val targetThighCm: Double? = null, val forearmCm: Double? = null, val targetForearmCm: Double? = null,
    val bodyFatPct: Double? = null, val targetBodyFatPct: Double? = null, val trainingMonths: Double? = null,
)

@Serializable
data class FeasibilityItem(
    val key: String = "", val label: String = "", val unit: String = "",
    val current: Double = 0.0, val target: Double = 0.0, val verdict: String = "realistic",
    val monthsMin: Int? = null, val monthsMax: Int? = null, val suggestedTarget: Double? = null, val note: String = "",
)

@Serializable
data class FeasibilityReport(
    val items: List<FeasibilityItem> = emptyList(), val recommendedMonths: Int? = null,
    val summary: String = "", val disclaimer: String = "",
)

@Serializable
data class FeasibilityEnvelope(val report: FeasibilityReport)

// ---- Goal timeline (safe-pace preview) ----
@Serializable
data class GoalTimelineRequest(
    val targetWeightKg: Double,
    val desiredWeeks: Int,
)

/**
 * Server's safe-pace assessment for reaching [GoalTimelineRequest.targetWeightKg] in the requested
 * time. All fields are defaulted so a partial/older payload still decodes. `direction` is one of
 * "lose" | "gain" | "maintain"; when `blocked` is true the client shows only `message`.
 */
@Serializable
data class GoalTimeline(
    val direction: String = "maintain",
    val totalChangeKg: Double = 0.0,
    val requestedWeeklyRateKg: Double = 0.0,
    val safeWeeklyRateKg: Double = 0.0,
    val clamped: Boolean = false,
    val realisticWeeks: Int = 0,
    val realisticMonths: Double = 0.0,
    val desiredWeeklyLossKg: Double = 0.0,
    val dailyKcalDelta: Int = 0,
    val blocked: Boolean = false,
    val message: String = "",
    val disclaimer: String = "",
)

// ---- Workout / exercise plan ----
@Serializable
data class NextSession(
    val suggestedWeightKg: Double? = null,
    val suggestedReps: Int,
    val suggestedSets: Int,
    val deload: Boolean = false,
    val rationale: String = "",
)


@Serializable
data class ExerciseItem(
    val name: String,
    val sets: Int,
    val reps: String,
    val type: String,
    val cue: String? = null,
    val muscleGroup: String? = null,
    val equipment: String? = null,
    /** Other muscles this movement works (from the exercise dataset). Optional. */
    val secondaryMuscles: List<String> = emptyList(),
    val nextSession: NextSession? = null,
    // Equipment-free / injury-friendly alternatives for this movement. Additive & defaulted -
    // older payloads simply omit it (ignoreUnknownKeys is on).
    val substitutions: List<String> = emptyList(),
    val breathingCue: String = "",
    /** Coaching guide: pattern, secondary muscles, difficulty, setup, mistakes, safety. Additive and optional. */
    val info: ExerciseInfoDto? = null,
)

@Serializable
data class ExerciseInfoDto(
    val pattern: String = "",
    val secondary: List<String> = emptyList(),
    val difficulty: String = "",
    val setup: String = "",
    val mistakes: List<String> = emptyList(),
    val safety: String = "",
    val regression: String? = null,
    val progression: String? = null,
)

@Serializable
data class WorkoutDay(
    val dayIndex: Int,
    val date: String? = null,
    val label: String? = null,
    val focus: String,
    val rest: Boolean = false,
    val exercises: List<ExerciseItem> = emptyList(),
    // Session structure blocks. All additive & defaulted so older payloads keep working:
    // warm-up and cool-down are lists; cardio (if any) is a single item.
    val warmup: List<ExerciseItem> = emptyList(),
    val core: List<ExerciseItem> = emptyList(),
    val cardio: ExerciseItem? = null,
    val cooldown: List<ExerciseItem> = emptyList(),
)

@Serializable
data class WeeklyWorkout(
    val location: String,
    val goal: String,
    val days: List<WorkoutDay> = emptyList(),
    val block: Int = 0,
    val blockLabel: String = "",
    val note: String = "",
    val disclaimer: String = "",
)

@Serializable
data class LevelSuggestion(val direction: String = "hold", val reason: String = "")

@Serializable
data class DietScaling(
    val volumeFactor: Double = 1.0,
    val intensityNote: String = "",
    val fuelStatus: String = "on_track",
    val proteinStatus: String = "adequate",
    val recommendation: String = "",
)

@Serializable
data class WorkoutEnvelope(
    val plan: WeeklyWorkout,
    val levelSuggestion: LevelSuggestion? = null,
    val movementStage: MovementStageInfo? = null,
    val splitSuggestion: SplitSuggestion? = null,
    val dietScaling: DietScaling? = null,
)

/** Why the plan is a staged diet-first/light-movement program instead of standard training. */
@Serializable
data class MovementStageInfo(
    val stage: String = "full",
    val bmi: Double = 0.0,
    val reason: String = "",
    val resumeAroundWeightKg: Double? = null,
)

/** Nudge to move from a mixed full-body session to a dedicated body-part split, once training tenure warrants it. */
@Serializable
data class SplitSuggestion(
    val suggestBodyPartSplit: Boolean = false,
    val reason: String? = null,
)

// ---- Strength trend (estimated 1-rep-max over time, per exercise) ----
@Serializable
data class StrengthPoint(
    val date: String = "",
    val est1RM: Double = 0.0,
)

@Serializable
data class StrengthTrend(
    val exerciseName: String = "",
    val points: List<StrengthPoint> = emptyList(),
    val best: Double = 0.0,
    val latest: Double = 0.0,
    val change: Double = 0.0,
)

@Serializable
data class StrengthTrendEnvelope(val trends: List<StrengthTrend> = emptyList())

// ---- Daily step sync (Health Connect -> server, powers real-activity detection) ----
@Serializable
data class StepsSyncRequest(val date: String, val steps: Int)

@Serializable
data class StepsSyncResponse(val date: String = "", val steps: Int = 0)

// ---- Workout logging (performed sets) ----
@Serializable
data class ExerciseLogRequest(
    val exerciseName: String,
    val focus: String? = null,
    val sets: Int? = null,
    val reps: Int? = null,
    val weightKg: Double? = null,
    /** Reps in reserve at the end of the set (0 = to failure); null when not reported. */
    val rir: Int? = null,
    val durationMin: Int? = null,
    val notes: String? = null,
    val performedAt: String? = null,
    /** Groups this entry with others logged in the same mixed workout session. */
    val sessionId: String? = null,
    /** Treadmill/walk-run speed in km/h - sharpens the calorie estimate. */
    val speedKmh: Double? = null,
    /** Treadmill incline as a percent grade (e.g. 8 = 8%). */
    val inclinePct: Double? = null,
    /** Distance covered in km. */
    val distanceKm: Double? = null,
)

@Serializable
data class ExerciseLogDto(
    val id: String,
    val performedAt: String,
    val exerciseName: String,
    val focus: String? = null,
    val sets: Int? = null,
    val reps: Int? = null,
    val weightKg: Double? = null,
    val durationMin: Int? = null,
    val kcal: Int? = null,
    val notes: String? = null,
    /** Groups this entry with others logged in the same mixed workout session (null for older logs). */
    val sessionId: String? = null,
    val speedKmh: Double? = null,
    val inclinePct: Double? = null,
    val distanceKm: Double? = null,
)

@Serializable
data class ExerciseLogEnvelope(val entry: ExerciseLogDto)

@Serializable
data class ExerciseLogsEnvelope(val entries: List<ExerciseLogDto> = emptyList())

@Serializable
data class LastPerformance(
    val weightKg: Double? = null,
    val reps: Int? = null,
    val sets: Int? = null,
    val performedAt: String? = null,
)

@Serializable
data class LastPerformanceEnvelope(val last: Map<String, LastPerformance> = emptyMap())

@Serializable
data class ProfileUpsertRequest(
    val heightCm: Double,
    val activityLevel: String,
    val goal: String,
    val dietType: String,
    val reducedMobility: Boolean = false,
    val sensitive: SensitiveData,
)

@Serializable
data class ProfileEnvelope(val profile: ProfileDto?)

@Serializable
data class ProfileDto(
    val id: String,
    val heightCm: Double,
    val activityLevel: String,
    val goal: String,
    val dietType: String,
    val reducedMobility: Boolean,
    val sensitive: SensitiveData? = null,
)

// ---- Calc ----
@Serializable
data class Flag(val code: String, val severity: String, val message: String)

@Serializable
data class CalcResult(
    val bmi: Double,
    val bmiCategory: String,
    val bmr: Double,
    val tdee: Double,
    val idealWeightMinKg: Double,
    val idealWeightMaxKg: Double,
    val bodyFatEstimate: Double,
    val dailyKcal: Double,
    val proteinG: Double,
    val fatG: Double,
    val carbG: Double,
    val fiberG: Double,
    val waterMl: Double,
    val safeWeeklyDeltaKg: Double,
    val requiresSupervision: Boolean,
    val weightLossBlocked: Boolean,
    val flags: List<Flag> = emptyList(),
)

@Serializable
data class CalcEnvelope(val result: CalcResult?)

// ---- Dashboard ----
@Serializable
data class DashCalories(
    val consumed: Double,
    val target: Double? = null,
    val remaining: Double? = null,
    val percent: Double? = null,
)

@Serializable
data class DashMetric(val consumed: Double? = null, val consumedMl: Double? = null, val target: Double? = null, val targetMl: Double? = null, val percent: Double? = null)

@Serializable
data class WeightTrend(val latestKg: Double? = null, val firstKg: Double? = null, val deltaKg: Double? = null)

@Serializable
data class DashMacros(
    val carbG: Double = 0.0,
    val carbTargetG: Double? = null,
    val fatG: Double = 0.0,
    val fatTargetG: Double? = null,
    val fiberG: Double = 0.0,
    val sugarG: Double = 0.0,
    val sodiumMg: Double = 0.0,
)

@Serializable
data class ProjectionPoint(
    val label: String,
    val weeks: Int,
    val weightKg: Double,
    val bmi: Double,
)

@Serializable
data class Dashboard(
    val date: String,
    val calories: DashCalories,
    val protein: DashMetric,
    val water: DashMetric,
    val macros: DashMacros = DashMacros(),
    val streakDays: Int,
    val bmi: Double? = null,
    val weight: WeightTrend,
    val projection: List<ProjectionPoint> = emptyList(),
    val micronutrients: Micronutrients? = null,
    val fastingToday: Boolean = false,
    val phasePlan: PhasePlan? = null,
)

@Serializable
data class PhasePlan(
    val phase: String,
    val phaseLabel: String,
    val phaseIndex: Int,
    val phaseCount: Int,
    val weekInPhase: Int,
    val weeksInPhase: Int,
    val weeksElapsed: Int,
    val totalWeeks: Int,
    val weeksRemaining: Int,
)

@Serializable
data class MicronutrientTarget(
    val key: String,
    val label: String,
    val rda: Double,
    val intake: Double? = null,
    val pct: Int? = null,
    val low: Boolean = false,
)

/** A deficiency → food-source fix suggestion (may be empty/absent on older payloads). */
@Serializable
data class FoodFix(
    val key: String = "",
    val label: String = "",
    val foods: List<String> = emptyList(),
    val note: String = "",
)

@Serializable
data class Micronutrients(
    val available: Boolean = false,
    val note: String = "",
    val coveragePct: Int? = null,
    val targets: List<MicronutrientTarget> = emptyList(),
    val tips: List<String> = emptyList(),
    val foodFixes: List<FoodFix> = emptyList(),
)

@Serializable
data class FoodLogEntry(
    val id: String,
    val foodName: String,
    val mealSlot: String,
    val grams: Double,
    val kcal: Double,
    val proteinG: Double = 0.0,
    val carbG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
    val sugarG: Double = 0.0,
    val sodiumMg: Double = 0.0,
)

@Serializable
data class FoodLogsEnvelope(val entries: List<FoodLogEntry> = emptyList())

@Serializable
data class DashboardEnvelope(val dashboard: Dashboard)

// ---- Plan ----
@Serializable
data class MealItem(val foodId: String, val name: String, val grams: Double, val kcal: Double, val proteinG: Double, val carbG: Double = 0.0, val fatG: Double = 0.0, val fiberG: Double = 0.0, val sugarG: Double = 0.0, val sodiumMg: Double = 0.0)

@Serializable
data class Meal(
    val slot: String,
    val items: List<MealItem>,
    val kcal: Double,
    val proteinG: Double,
    val friendliness: MealFriendliness? = null,
    /** pre-workout | post-workout on a training day */
    val tag: String? = null,
    val note: String? = null,
)

@Serializable
data class MealFriendliness(
    val diabetes: Int = 0,
    val heart: Int = 0,
    val gut: Int = 0,
    val inflammation: Int = 0,
    val highlights: List<String> = emptyList(),
)

@Serializable
data class DayTotals(val kcal: Double, val proteinG: Double, val carbG: Double, val fatG: Double, val fiberG: Double, val sodiumMg: Double)

@Serializable
data class DayPlan(
    val dayIndex: Int,
    val date: String? = null,
    val label: String? = null,
    /** When the user trains that day (meals are timed around it); null on rest days. */
    val training: String? = null,
    val meals: List<Meal>,
    val totals: DayTotals,
)

@Serializable
data class GeneratePlanRequest(
    val days: Int = 2,
    /** YYYY-MM-DD -> morning | afternoon | evening | night */
    val training: Map<String, String>? = null,
)

@Serializable
data class PlanTargets(val dailyKcal: Double, val proteinG: Double, val planVersion: Int = 0)

@Serializable
data class PlanDto(val id: String? = null, val days: List<DayPlan> = emptyList(), val targets: PlanTargets? = null)

@Serializable
data class PlanEnvelope(val plan: PlanDto?)

@Serializable
data class SwapMealRequest(val dayIndex: Int, val slot: String)

// ---- Adaptive coaching ----
@Serializable
data class Adaptation(
    val status: String,
    val message: String,
    val suggestedKcalDelta: Int = 0,
    val avgLoggedKcal: Double? = null,
    val weeklyWeightChangeKg: Double? = null,
)

@Serializable
data class AdaptEnvelope(val adaptation: Adaptation)

@Serializable
data class AdaptApplyResponse(val applied: Boolean = false, val kcalDelta: Int = 0)

// ---- Adherence intelligence (multi-dimensional weekly read; distinct from the older Adherence
// score/components/topActions type used by the rating engine below) ----
@Serializable
data class DimensionScore(val pct: Int? = null, val level: String = "none")

@Serializable
data class AdherenceRead(
    val calories: DimensionScore = DimensionScore(),
    val protein: DimensionScore = DimensionScore(),
    val training: DimensionScore = DimensionScore(),
    val steps: DimensionScore = DimensionScore(),
    val weighIns: DimensionScore = DimensionScore(),
    val overall: String = "none",
    val message: String = "",
    val holdSteady: Boolean = false,
)

@Serializable
data class AdherenceReadEnvelope(val adherence: AdherenceRead)

// ---- Supplement suggestions ----
@Serializable
data class SuggestedSupplement(
    val id: String,
    val name: String,
    val category: String,
    val whyTrusted: String,
    val typicalDosage: String,
    /** Set only when this is specifically relevant right now (e.g. a real logged protein gap). */
    val reason: String? = null,
)

@Serializable
data class SupplementsEnvelope(val supplements: List<SuggestedSupplement> = emptyList())

// ---- Personalized guidance (conditions / sex / lifestyle) ----
@Serializable
data class Guidance(
    val summary: String = "",
    val dietTips: List<String> = emptyList(),
    val exerciseTips: List<String> = emptyList(),
)

@Serializable
data class GuidanceEnvelope(val guidance: Guidance)

// ---- Menstrual cycle ----
@Serializable
data class CyclePhaseGuidance(
    val summary: String = "",
    val dietTips: List<String> = emptyList(),
    val exerciseTips: List<String> = emptyList(),
    val yogaTips: List<String> = emptyList(),
    val cravingTips: List<String> = emptyList(),
    val pmsTips: List<String> = emptyList(),
)

@Serializable
data class CycleFinding(val issue: String, val possibleCauses: String, val severity: String = "watch")

@Serializable
data class CycleHealthAdvice(
    val diet: List<String> = emptyList(),
    val sleep: List<String> = emptyList(),
    val lifestyle: List<String> = emptyList(),
    val exercise: List<String> = emptyList(),
)

@Serializable
data class CycleHealth(
    val status: String = "",
    val headline: String = "",
    val findings: List<CycleFinding> = emptyList(),
    val advice: CycleHealthAdvice = CycleHealthAdvice(),
    val seeDoctor: Boolean = false,
    val redFlags: List<String> = emptyList(),
    val disclaimer: String = "",
)

@Serializable
data class Cycle(
    val applicable: Boolean = false,
    val needsSetup: Boolean = false,
    val lastPeriodStart: String? = null,
    val cycleDay: Int? = null,
    val cycleLengthDays: Int? = null,
    val periodLengthDays: Int? = null,
    val periodOngoing: Boolean = false,
    val phase: String? = null,
    val phaseLabel: String? = null,
    val nextPeriodInDays: Int? = null,
    val shouldPromptPeriod: Boolean = false,
    val guidance: CyclePhaseGuidance? = null,
    val health: CycleHealth? = null,
)

@Serializable
data class CycleEnvelope(val cycle: Cycle)

@Serializable
data class LogPeriodRequest(val startDate: String? = null, val endDate: String? = null)

// ---- Wellness (yoga + meditation) ----
@Serializable
data class YogaPose(val name: String, val hold: String, val cue: String)

@Serializable
data class YogaFlow(
    val id: String,
    val name: String,
    val focus: String,
    val durationMin: Int,
    val level: String = "all",
    val poses: List<YogaPose> = emptyList(),
)

@Serializable
data class BreathPattern(
    val inhaleSec: Int = 0,
    val hold1Sec: Int = 0,
    val exhaleSec: Int = 0,
    val hold2Sec: Int = 0,
)

@Serializable
data class Meditation(
    val id: String,
    val name: String,
    val goal: String,
    val durationMin: Int,
    val steps: List<String> = emptyList(),
    val pattern: BreathPattern? = null,
)

@Serializable
data class Wellness(
    val yoga: List<YogaFlow> = emptyList(),
    val meditation: List<Meditation> = emptyList(),
)

@Serializable
data class WellnessRecommendation(
    val yoga: YogaFlow? = null,
    val meditation: Meditation? = null,
    val reason: String = "",
)

@Serializable
data class WellnessRecommendationEnvelope(val recommendation: WellnessRecommendation)

@Serializable
data class NowSuggestion(val yoga: YogaFlow? = null, val meditation: Meditation? = null, val reason: String = "")

@Serializable
data class NowSuggestionEnvelope(val suggestion: NowSuggestion = NowSuggestion())

// ---- Health rating + coach brief ----
@Serializable
data class RatingPillar(
    val key: String,
    val label: String,
    val weight: Double = 0.0,
    val score: Double = 0.0,
)

@Serializable
data class BiggestLever(val pillar: String = "", val message: String = "")

@Serializable
data class RatingResult(
    val overall: Int = 0,
    val grade: String = "",
    /** False for a brand-new user with nothing logged - show encouragement, not a 0/F ring. */
    val hasData: Boolean = true,
    val pillars: List<RatingPillar> = emptyList(),
    val biggestLever: BiggestLever = BiggestLever(),
)

@Serializable
data class RatingEnvelope(val rating: RatingResult = RatingResult())

@Serializable
data class CoachBrief(
    val greeting: String = "",
    val ratingSummary: String = "",
    val dietFocus: String = "",
    val moveOrRest: String = "",
    val mindNudge: String = "",
    val disciplineActions: List<String> = emptyList(),
    val streak: String = "",
    val prediction: String = "",
    val disclaimer: String = "",
)

@Serializable
data class CoachTodayEnvelope(val brief: CoachBrief = CoachBrief(), val rating: RatingResult = RatingResult())

// ---- Reminder preferences (server mirror) ----
@Serializable
data class ReminderPrefsDto(
    val mealsEnabled: Boolean = true,
    val waterEnabled: Boolean = true,
    val workoutEnabled: Boolean = false,
    val weighInEnabled: Boolean = true,
    val walkEnabled: Boolean = false,
    val workoutTime: String? = null,
    val waterIntervalMin: Int = 60,
)

@Serializable
data class ReminderPrefsEnvelope(val prefs: ReminderPrefsDto = ReminderPrefsDto())

// ---- Discipline habits ----
@Serializable
data class AdherenceComponent(
    val key: String = "",
    val label: String = "",
    val points: Double = 0.0,
    val maxPoints: Double = 0.0,
    val detail: String = "",
)

@Serializable
data class Adherence(
    val score: Int = 0,
    val components: List<AdherenceComponent> = emptyList(),
    val topActions: List<String> = emptyList(),
)

@Serializable
data class HabitView(
    val id: String,
    val key: String = "",
    val title: String = "",
    val icon: String? = null,
    val doneToday: Boolean = false,
    val streakDays: Int = 0,
    val autoTracked: Boolean = false,
    val autoDone: Boolean = false,
    val current: Double? = null,
    val target: Double? = null,
    val unit: String? = null,
)

@Serializable
data class DisciplineToday(
    val adherence: Adherence = Adherence(),
    val habits: List<HabitView> = emptyList(),
    val review: String = "",
    val nudges: List<String> = emptyList(),
)

// ---- History (day-by-day trends) ----
@Serializable
data class HistoryDay(
    val date: String,
    val kcal: Int = 0,
    val proteinG: Int = 0,
    val waterMl: Int = 0,
    val workout: Boolean = false,
)

@Serializable
data class HistoryWeight(val date: String, val weightKg: Double)

@Serializable
data class DailyHistory(
    val windowDays: Int = 30,
    val days: List<HistoryDay> = emptyList(),
    val weight: List<HistoryWeight> = emptyList(),
)

@Serializable
data class HabitToggleRequest(val done: Boolean, val date: String? = null)

@Serializable
data class HabitCreateRequest(val title: String, val icon: String? = null)

@Serializable
data class HabitCreateEnvelope(val habit: HabitView)

// ---- Wellness session logging ----
@Serializable
data class WellnessSessionRequest(val refId: String)

@Serializable
data class WellnessSessionDto(
    val id: String,
    val type: String,
    val refName: String,
    val durationMin: Int,
    val kcal: Int = 0,
    val completedAt: String,
)

@Serializable
data class WellnessSessionEnvelope(val session: WellnessSessionDto)

@Serializable
data class WellnessHistory(
    val streakDays: Int = 0,
    val weekCount: Int = 0,
    val totalSessions: Int = 0,
    val totalMinutes: Int = 0,
    val totalKcal: Int = 0,
    val sessions: List<WellnessSessionDto> = emptyList(),
)

// ---- AI vision: body assessment + meal photo ----
@Serializable
data class PhotoRequest(val imageBase64: String, val mimeType: String = "image/jpeg")

@Serializable
data class BodyAssessment(
    val available: Boolean = false,
    val refused: Boolean = false,
    val reason: String? = null,
    val bodyFatLow: Double? = null,
    val bodyFatHigh: Double? = null,
    val category: String? = null,
    val notes: String? = null,
    val confidence: String? = null,
    val formulaEstimatePct: Double? = null,
    val source: String? = null, // "ai" (photo) or "formula" (from your stats)
    val disclaimer: String = "",
)

@Serializable
data class BodyAssessEnvelope(val assessment: BodyAssessment)

@Serializable
data class VisionFoodItem(val name: String, val grams: Double, val per100g: FoodLogPer100g)

@Serializable
data class MealPhotoResult(
    val available: Boolean = false,
    val items: List<VisionFoodItem> = emptyList(),
    val note: String = "",
)

// ---- Recipes ----
@Serializable
data class Recipe(
    val title: String = "",
    val timeMin: Int? = null,
    val servings: Int? = null,
    val ingredients: List<String> = emptyList(),
    val steps: List<String> = emptyList(),
    val source: String = "",
    val note: String? = null,
)

@Serializable
data class RecipeEnvelope(val recipe: Recipe)

// ---- Chat history ----
@Serializable
data class ChatMessageDto(val id: String, val role: String, val content: String, val createdAt: String)

@Serializable
data class ChatHistoryEnvelope(val messages: List<ChatMessageDto> = emptyList())

// ---- Saved / recent foods ----
@Serializable
data class SavedFoodRequest(
    val name: String,
    val kcal: Double,
    val proteinG: Double = 0.0,
    val carbG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
    val sugarG: Double = 0.0,
    val sodiumMg: Double = 0.0,
    val barcode: String? = null,
)

@Serializable
data class SavedFood(
    val id: String,
    val name: String,
    val kcal: Double,
    val proteinG: Double = 0.0,
    val carbG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
    val sugarG: Double = 0.0,
    val sodiumMg: Double = 0.0,
)

// ---- Homemade recipe builder ----
@Serializable
data class RecipeIngredientDto(val foodId: String, val name: String = "", val grams: Double)

@Serializable
data class CreateRecipeRequest(val name: String, val ingredients: List<RecipeIngredientInput>)

@Serializable
data class RecipeIngredientInput(val foodId: String, val grams: Double)

@Serializable
data class UserRecipeDto(
    val id: String,
    val name: String,
    val ingredients: List<RecipeIngredientDto> = emptyList(),
    val totalGrams: Double,
    val kcal: Double,
    val proteinG: Double,
    val carbG: Double,
    val fatG: Double,
    val fiberG: Double,
    val sugarG: Double = 0.0,
    val sodiumMg: Double = 0.0,
)

@Serializable
data class UserRecipeEnvelope(val recipe: UserRecipeDto)

@Serializable
data class UserRecipesEnvelope(val recipes: List<UserRecipeDto> = emptyList())

@Serializable
data class LogRecipeRequest(val mealSlot: String, val percent: Double? = null, val grams: Double? = null)

@Serializable
data class SavedFoodsEnvelope(val foods: List<SavedFood> = emptyList())

@Serializable
data class SavedFoodEnvelope(val food: SavedFood)

@Serializable
data class RecentFood(val name: String, val per100g: FoodLogPer100g)

@Serializable
data class RecentFoodsEnvelope(val foods: List<RecentFood> = emptyList())

// ---- Chat ----
@Serializable
data class ChatRequest(val message: String)

@Serializable
data class ChatReply(val intent: String, val reply: String, val sources: List<String> = emptyList())

@Serializable
data class ChatEnvelope(val reply: ChatReply)

// ---- Food logging ----
@Serializable
data class FoodLogPer100g(
    val kcal: Double,
    val proteinG: Double = 0.0,
    val carbG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
    val sugarG: Double = 0.0,
    val sodiumMg: Double = 0.0,
)

@Serializable
data class FoodLogRequest(
    val mealSlot: String,
    val grams: Double,
    val foodId: String? = null,
    val foodName: String? = null,
    val per100g: FoodLogPer100g? = null,
    val entryMethod: String = "text",
)

@Serializable
data class WaterLogRequest(val amountMl: Int)

@Serializable
data class FoodDto(
    val id: String,
    val name: String,
    /** vegan | vegetarian | egg | nonveg (defaults to vegetarian for sources that don't send it, e.g. USDA). */
    val category: String = "vegetarian",
    val kcal: Double,
    val proteinG: Double = 0.0,
    val carbG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
    val sugarG: Double = 0.0,
    val sodiumMg: Double = 0.0,
    val typicalServingG: Double = 100.0,
    val source: String = "local",
    /** Smart portion unit (spec Section 8): count/katori/bowl/glass/scoop/slice/cup/grams. */
    val portionUnit: String = "grams",
    /** Grams in one base unit of [portionUnit] (e.g. 1 egg = 50 g). */
    val unitGrams: Double = 100.0,
    /** Preparation state the values above are measured in: raw/cooked/dry/prepared/as_is. */
    val state: String = "as_is",
    /** id of this food's raw/cooked counterpart, when one is seeded. */
    val stateOfId: String? = null,
    /** Protein grams per 100 kcal - a fairer "protein density" ranking than raw protein grams. */
    val proteinPer100Kcal: Double? = null,
)

@Serializable
data class FoodsEnvelope(val foods: List<FoodDto> = emptyList())

@Serializable
data class FoodEnvelope(val food: FoodDto)

@Serializable
data class AiEstimateFoodRequest(val name: String)

// ---- Weekly check-ins ----
@Serializable
data class CheckinRequest(
    val weightKg: Double,
    val waistCm: Double? = null,
    val chestCm: Double? = null,
    val hipCm: Double? = null,
    val energy: Int? = null,
    val sleepHours: Double? = null,
    val mood: Int? = null,
    val pain: Int? = null,
    val notes: String? = null,
)

@Serializable
data class Measurements(val weightKg: Double, val waistCm: Double? = null)

@Serializable
data class CheckinDto(
    val id: String,
    val date: String,
    val measurements: Measurements? = null,
    val energy: Int? = null,
    val sleepHours: Double? = null,
    val mood: Int? = null,
    val pain: Int? = null,
    val notes: String? = null,
)

@Serializable
data class CheckinsEnvelope(val checkins: List<CheckinDto> = emptyList())

@Serializable
data class CheckinCreated(val id: String, val date: String)

@Serializable
data class CheckinCreatedEnvelope(val checkin: CheckinCreated)

// ---- Grocery ----
@Serializable
data class GroceryLine(val name: String, val meals: Int = 1, val perServing: Int = 0, val qty: Int = 0, val unit: String = "g", val kcal: Int = 0)

@Serializable
data class GroceryCategory(val category: String, val items: List<GroceryLine> = emptyList())

@Serializable
data class Grocery(
    val categories: List<GroceryCategory> = emptyList(),
    val totalItems: Int = 0,
    val weeklyKcal: Int = 0,
    val targetWeeklyKcal: Int? = null,
)

@Serializable
data class GroceryEnvelope(val grocery: Grocery)

// ---- Health risk ----
@Serializable
data class RiskFinding(
    val id: String = "",
    val label: String = "",
    val level: String = "low", // low | moderate | high
    val why: String = "",
    val recommendation: String = "",
    val nextAction: String = "",
)

@Serializable
data class RiskAssessment(
    val findings: List<RiskFinding> = emptyList(),
    val overallScore: Int = 0,
    val disclaimer: String = "",
)

@Serializable
data class RiskEnvelope(val risk: RiskAssessment)

// ---- Reports ----
@Serializable
data class ReportDay(val date: String, val kcal: Double, val proteinG: Double)

@Serializable
data class ReportTargets(val dailyKcal: Double, val proteinG: Double, val waterMl: Double)

@Serializable
data class WeeklyReport(
    val name: String,
    val generatedAt: String,
    val targets: ReportTargets? = null,
    val bmi: Double? = null,
    val latestWeightKg: Double? = null,
    val weightDeltaKg: Double? = null,
    val days: List<ReportDay> = emptyList(),
    val avgKcal: Double? = null,
    val adherencePct: Double? = null,
    val disclaimer: String,
)

@Serializable
data class ReportEnvelope(val report: WeeklyReport)

@Serializable
data class ReportHtmlResponse(val html: String = "")

// ---- Gamification ----
@Serializable
data class Badge(val code: String, val title: String, val description: String, val earned: Boolean)

@Serializable
data class Gamification(val earnedCount: Int, val total: Int, val badges: List<Badge> = emptyList())

@Serializable
data class GamificationEnvelope(val gamification: Gamification)

// ---- Family ----
@Serializable
data class FamilyMemberRequest(
    val firstName: String,
    val relation: String? = null,
    val heightCm: Double,
    val activityLevel: String,
    val goal: String,
    val dietType: String,
    val sensitive: SensitiveData,
)

@Serializable
data class FamilyMemberDto(
    val id: String,
    val firstName: String,
    val relation: String? = null,
    val heightCm: Double? = null,
    val activityLevel: String? = null,
    val goal: String? = null,
    val dietType: String? = null,
)

@Serializable
data class FamilyEnvelope(val members: List<FamilyMemberDto> = emptyList())

@Serializable
data class FamilyMemberCreated(val id: String, val firstName: String, val relation: String? = null)

@Serializable
data class FamilyMemberCreatedEnvelope(val member: FamilyMemberCreated)

// ---- Barcode ----
@Serializable
data class BarcodePer100g(
    val kcal: Double,
    val proteinG: Double = 0.0,
    val carbG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
    val sugarG: Double = 0.0,
    val sodiumMg: Double = 0.0,
)

@Serializable
data class BarcodeFood(val code: String, val name: String, val per100g: BarcodePer100g)

@Serializable
data class BarcodeEnvelope(val food: BarcodeFood)

// ---- Vitals & labs ----
// A single logged reading. `value` and (`systolic`,`diastolic`) are mutually exclusive per type,
// so all three are nullable - blood pressure uses systolic/diastolic, everything else uses value.
@Serializable
data class VitalPoint(
    val id: String = "",
    val measuredAt: String = "",
    val value: Double? = null,
    val systolic: Int? = null,
    val diastolic: Int? = null,
    val note: String? = null,
)

/** Educational classification for a reading (band + severity + message + guideline citation). */
@Serializable
data class VitalClassification(
    val band: String = "",
    val severity: String = "", // normal | watch | elevated | high | urgent
    val message: String = "",
    val guideline: String = "",
)

@Serializable
data class VitalTrend(
    val direction: String = "insufficient", // rising | falling | stable | insufficient
    val change: Double = 0.0,
    val summary: String = "",
)

/** Classification fields plus the point they describe (server's `latest` on a series). */
@Serializable
data class VitalLatest(
    val band: String = "",
    val severity: String = "",
    val message: String = "",
    val guideline: String = "",
    val point: VitalPoint = VitalPoint(),
)

@Serializable
data class VitalSeries(
    val type: String = "",
    val label: String = "",
    val unit: String = "",
    val points: List<VitalPoint> = emptyList(),
    val trend: VitalTrend = VitalTrend(),
    val latest: VitalLatest? = null,
    val disclaimer: String = "",
)

@Serializable
data class VitalSummaryItem(
    val type: String = "",
    val label: String = "",
    val unit: String = "",
    val latest: VitalPoint = VitalPoint(),
    val classification: VitalClassification? = null,
)

@Serializable
data class VitalsSummaryResponse(
    val items: List<VitalSummaryItem> = emptyList(),
    val disclaimer: String = "",
)

@Serializable
data class LogVitalRequest(
    val type: String,
    val value: Double? = null,
    val systolic: Int? = null,
    val diastolic: Int? = null,
    val note: String? = null,
    val measuredAt: String? = null,
)

@Serializable
data class LogVitalResponse(
    val point: VitalPoint = VitalPoint(),
    val classification: VitalClassification? = null,
)

// ---- Medications & supplements ----
@Serializable
data class MedicationDto(
    val id: String = "",
    val type: String = "med", // "med" | "supplement"
    val active: Boolean = true,
    val name: String = "",
    val dose: String? = null,
    val times: List<String> = emptyList(), // "HH:mm"
    val notes: String? = null,
    val takenToday: Int = 0,
    val createdAt: String = "",
)

@Serializable
data class MedicationsEnvelope(
    val medications: List<MedicationDto> = emptyList(),
    val disclaimer: String = "",
)

@Serializable
data class MedicationEnvelope(val medication: MedicationDto = MedicationDto())

@Serializable
data class MedicationRequest(
    val type: String,
    val name: String,
    val dose: String? = null,
    val times: List<String>? = null,
    val notes: String? = null,
    val active: Boolean? = null,
)

@Serializable
data class MedicationActiveRequest(val active: Boolean)

// ---- Mood / stress / sleep check-in (Mind pillar) ----
@Serializable
data class MoodCheckinRequest(
    val date: String? = null,
    val mood: Int? = null,
    val stress: Int? = null,
    val sleepQuality: Int? = null,
    val notes: String? = null,
)

@Serializable
data class MoodPoint(
    val date: String = "",
    val mood: Int? = null,
    val stress: Int? = null,
    val sleepQuality: Int? = null,
)

@Serializable
data class MoodCheckinEnvelope(val checkin: MoodPoint = MoodPoint())

@Serializable
data class MoodInsightDto(
    val entryCount: Int = 0,
    val avgMood: Double? = null,
    val avgStress: Double? = null,
    val avgSleepQuality: Double? = null,
    val direction: String = "",
    val message: String = "",
    val professionalNudge: Boolean = false,
    val disclaimer: String = "",
)

@Serializable
data class MoodSeriesResponse(
    val series: List<MoodPoint> = emptyList(),
    val insight: MoodInsightDto = MoodInsightDto(),
)

// ---- Red-flag safety net (free-text symptom triage) ----
@Serializable
data class RedFlagRequest(val text: String)

@Serializable
data class RedFlagMatch(val id: String = "", val label: String = "")

@Serializable
data class RedFlagResponse(
    val urgent: Boolean = false,
    val matched: List<RedFlagMatch> = emptyList(),
    val message: String = "",
)

// ---- Progress / body (physique tracking) ----
// A single logged set of body measurements. Every measurement is optional (nullable) - the user
// may log only what they measured that day. `bodyFatPct` is hidden for minors on the client.
@Serializable
data class BodyPoint(
    val id: String = "",
    val measuredAt: String = "",
    val weightKg: Double? = null,
    val waistCm: Double? = null,
    val hipCm: Double? = null,
    val chestCm: Double? = null,
    val armCm: Double? = null,
    val thighCm: Double? = null,
    val neckCm: Double? = null,
    val forearmCm: Double? = null,
    val calfCm: Double? = null,
    val shoulderCm: Double? = null,
    val bodyFatPct: Double? = null,
)

/** First→last change for one measurement across the loaded range. */
@Serializable
data class BodyTrend(
    val key: String = "",
    val first: Double = 0.0,
    val last: Double = 0.0,
    val delta: Double = 0.0,
)

/** Waist-to-hip ratio with an educational band + note (never framed as an "ideal"). */
@Serializable
data class Whr(
    val ratio: Double = 0.0,
    val risk: String = "",
    val band: String = "",
    val note: String = "",
)

/** Latest body-fat percentage with its descriptive band. */
@Serializable
data class BodyFat(
    val pct: Double = 0.0,
    val band: String = "",
)

@Serializable
data class BodySeries(
    val points: List<BodyPoint> = emptyList(),
    val trends: List<BodyTrend> = emptyList(),
    val latestBodyFat: BodyFat? = null,
    val whr: Whr? = null,
    val isMinor: Boolean = false,
    val disclaimer: String = "",
)

/** Response of POST body/metrics: the saved point plus a freshly derived waist-to-hip ratio. */
@Serializable
data class BodyMetricResponse(
    val point: BodyPoint = BodyPoint(),
    val whr: Whr? = null,
)

// ---- Body measurement projection ("where could I be in 3/6/12 months") ----
@Serializable
data class ProjectionMilestone(val months: Int, val lowCm: Double, val highCm: Double)

@Serializable
data class MeasurementProjection(
    val key: String,
    val currentCm: Double,
    /** "trend" = extrapolated from the user's own logged history; "estimate" = heuristic fallback. */
    val source: String,
    val milestones: List<ProjectionMilestone> = emptyList(),
)

@Serializable
data class BodyProjection(
    val available: Boolean = false,
    val reason: String? = null,
    val goal: String? = null,
    val weeklyWeightDeltaKg: Double? = null,
    val measurements: List<MeasurementProjection> = emptyList(),
    val disclaimer: String = "",
)

/** Progress-photo metadata. The image bytes live ON DEVICE only (referenced by `localRef`). */
@Serializable
data class BodyPhotoDto(
    val id: String = "",
    val takenAt: String = "",
    val localRef: String = "",
    val caption: String? = null,
)

@Serializable
data class BodyPhotoEnvelope(val photo: BodyPhotoDto = BodyPhotoDto())

@Serializable
data class BodyPhotosEnvelope(val photos: List<BodyPhotoDto> = emptyList())

@Serializable
data class BodyMetricRequest(
    val measuredAt: String? = null,
    val weightKg: Double? = null,
    val waistCm: Double? = null,
    val hipCm: Double? = null,
    val chestCm: Double? = null,
    val shoulderCm: Double? = null,
    val armCm: Double? = null,
    val forearmCm: Double? = null,
    val thighCm: Double? = null,
    val calfCm: Double? = null,
    val neckCm: Double? = null,
    val bodyFatPct: Double? = null,
)

@Serializable
data class BodyPhotoRequest(
    val localRef: String,
    val caption: String? = null,
)

// ---- Daily Schedule ----
@Serializable
data class ScheduleBlock(
    val time: String = "",
    val endTime: String = "",
    val type: String = "",
    val title: String = "",
    val detail: String = "",
    val emoji: String = "",
    val mealSlot: String? = null,
    val exercises: List<ExerciseItem>? = null,
)

@Serializable
data class ScheduleSummary(
    val totalMeals: Int = 0,
    val totalWaterReminders: Int = 0,
    val trainingMinutes: Int = 0,
    val sleepHours: Int = 8,
)

@Serializable
data class DailyScheduleData(
    val date: String = "",
    val wakeTime: String = "",
    val sleepTime: String = "",
    val blocks: List<ScheduleBlock> = emptyList(),
    val summary: ScheduleSummary = ScheduleSummary(),
)

@Serializable
@Serializable
data class PersonalMacros(
    val dailyKcal: Double = 0.0,
    val proteinG: Double = 0.0,
    val fatG: Double = 0.0,
    val carbG: Double = 0.0,
    val fiberG: Double = 0.0,
    val waterMl: Double = 2500.0,
    val tdee: Double = 0.0,
    val bmr: Double = 0.0,
    val bodyFatPct: Double = 0.0,
)

@Serializable
data class PhysiqueData(
    val currentWeightKg: Double = 0.0,
    val targetWeightKg: Double = 0.0,
    val waistCm: Double? = null,
    val targetWaistCm: Double? = null,
    val heightCm: Double = 0.0,
)

@Serializable
data class DailyScheduleResponse(
    val schedule: DailyScheduleData = DailyScheduleData(),
    val greeting: String = "",
    val message: String = "",
    val firstName: String = "",
    val macros: PersonalMacros = PersonalMacros(),
    val physique: PhysiqueData = PhysiqueData(),
)

// ---- Comeback Protocol ----
@Serializable
data class ComebackDay(val dayNumber: Int = 0, val volumePct: Int = 100, val intensityPct: Int = 100, val focus: String = "", val notes: String = "")

@Serializable
data class ComebackPlan(
    val daysOff: Int = 0,
    val phase: String = "full",
    val volumeMultiplier: Double = 1.0,
    val intensityMultiplier: Double = 1.0,
    val rampDays: Int = 0,
    val dailyPlan: List<ComebackDay> = emptyList(),
    val nutritionAdjustments: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val motivationalNote: String = "",
)

// ---- Sick Day Mode ----
@Serializable
data class SickMeal(val time: String = "", val meal: String = "", val why: String = "")

@Serializable
data class SickNutrition(
    val calorieAdjustment: String = "",
    val proteinTarget: String = "",
    val hydrationTarget: String = "",
    val eatMore: List<String> = emptyList(),
    val avoid: List<String> = emptyList(),
    val supplements: List<String> = emptyList(),
    val meals: List<SickMeal> = emptyList(),
)

@Serializable
data class ReturnProtocol(val waitDays: Int = 0, val rampDays: Int = 0, val steps: List<String> = emptyList())

@Serializable
data class SickDayPlan(
    val canTrain: Boolean = false,
    val trainingAdvice: String = "",
    val volumeMultiplier: Double = 0.0,
    val intensityMultiplier: Double = 0.0,
    val maxDurationMin: Int = 0,
    val exerciseRestrictions: List<String> = emptyList(),
    val allowedExercises: List<String> = emptyList(),
    val nutritionPlan: SickNutrition = SickNutrition(),
    val recoveryTips: List<String> = emptyList(),
    val whenToSeeDoctor: List<String> = emptyList(),
    val returnProtocol: ReturnProtocol = ReturnProtocol(),
)

@Serializable
data class SickDayRequest(val symptomLocation: String, val daysSick: Int = 1, val hasFever: Boolean = false)

// ---- Female Protocol ----
@Serializable
data class FemaleExercise(val name: String = "", val sets: Int = 0, val reps: String = "", val cue: String = "", val equipment: String = "", val targetMuscle: String = "", val modification: String? = null)

@Serializable
data class FemaleWorkoutDay(val focus: String = "", val exercises: List<FemaleExercise> = emptyList(), val duration: String = "", val cycleNote: String? = null, val warmup: List<String> = emptyList(), val cooldown: List<String> = emptyList())

@Serializable
data class FemaleMeal(val time: String = "", val slot: String = "", val meal: String = "", val kcal: Int = 0, val proteinG: Int = 0)

@Serializable
data class FemaleDietPlan(val dailyKcal: Int = 0, val proteinG: Int = 0, val carbG: Int = 0, val fatG: Int = 0, val meals: List<FemaleMeal> = emptyList(), val tips: List<String> = emptyList(), val avoid: List<String> = emptyList())

@Serializable
data class FemalePlanResponse(val workout: List<FemaleWorkoutDay> = emptyList(), val diet: FemaleDietPlan = FemaleDietPlan(), val firstName: String = "")
