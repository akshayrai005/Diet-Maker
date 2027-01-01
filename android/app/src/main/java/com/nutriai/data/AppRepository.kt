package com.nutriai.data

import com.nutriai.data.local.TokenStore
import com.nutriai.data.local.cache.CacheDao
import com.nutriai.data.local.cache.CacheEntry
import com.nutriai.data.remote.NutriApi
import com.nutriai.data.remote.dto.CalcResult
import com.nutriai.data.remote.dto.ChatReply
import com.nutriai.data.remote.dto.ChatRequest
import com.nutriai.data.remote.dto.Dashboard
import com.nutriai.data.remote.dto.FoodLogRequest
import com.nutriai.data.remote.dto.LoginRequest
import com.nutriai.data.remote.dto.PlanDto
import com.nutriai.data.remote.dto.ProfileUpsertRequest
import com.nutriai.data.remote.dto.RegisterRequest
import com.nutriai.data.remote.dto.WaterLogRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/** Which part of the day a workout hour falls in; the diet plan times the meals around it. */
fun workoutSlot(hour: Int): String = when {
    hour < 11 -> "morning"
    hour < 16 -> "afternoon"
    hour < 20 -> "evening"
    else -> "night"
}

@Singleton
class AppRepository @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val appContext: android.content.Context,
    private val api: NutriApi,
    private val tokenStore: TokenStore,
    private val cacheDao: CacheDao,
    private val json: Json,
    private val reminderPrefs: com.nutriai.notifications.ReminderPrefs,
) {
    val isLoggedIn: Flow<Boolean> = tokenStore.accessTokenFlow.map { !it.isNullOrBlank() }

    suspend fun register(email: String, password: String, first: String, last: String, phone: String? = null): Result<Unit> =
        runCatching {
            val res = api.register(RegisterRequest(email, password, first, last, phone))
            tokenStore.save(res.tokens.accessToken, res.tokens.refreshToken)
        }

    suspend fun login(email: String, password: String): Result<Unit> = runCatching {
        val res = api.login(LoginRequest(email, password))
        tokenStore.save(res.tokens.accessToken, res.tokens.refreshToken)
        runCatching { me().getOrNull()?.firstName?.let { reminderPrefs.setUserName(it) } }
    }

    /** Forgot-password step 1: verify email + DOB. Returns true if they match an account. */
    suspend fun forgotVerify(email: String, dob: String): Result<Boolean> = runCatching {
        api.forgotVerify(com.nutriai.data.remote.dto.VerifyIdentityRequest(email.trim(), dob)).verified
    }

    /** Forgot-password step 2: set a new password (server re-verifies email + DOB). */
    suspend fun resetPassword(email: String, dob: String, newPassword: String): Result<Unit> = runCatching {
        val res = api.resetPassword(com.nutriai.data.remote.dto.ResetPasswordRequest(email.trim(), dob, newPassword))
        if (!res.isSuccessful) error("We couldn't verify your details. Check your email and date of birth.")
        Unit
    }

    suspend fun logout() = tokenStore.clear()

    suspend fun saveProfile(body: ProfileUpsertRequest): Result<Unit> = runCatching {
        api.putProfile(body)
        api.computeCalc() // refresh the CalcResult snapshot (calorie + macro targets)
        // Regenerate the meal plan to match the new profile/targets so the Diet tab updates
        // automatically - no manual "Regenerate week" needed. Best-effort: a plan failure must not
        // fail the whole save. (The exercise plan already regenerates live from the profile.)
        runCatching { api.generatePlan(planRequest(2)) }
        // Drop stale cached copies so the next Diet/Home fetch shows the freshly-generated data.
        runCatching { cacheDao.delete("plan"); cacheDao.delete("dashboard") }
        Unit
    }

    /** Loads the saved profile so onboarding/settings can pre-fill instead of starting blank. */
    suspend fun getProfile(): Result<com.nutriai.data.remote.dto.ProfileDto?> {
        val r = runCatching { api.getProfile().profile }
        if (r.isSuccess && r.getOrNull() != null) runCatching { cacheDao.put(CacheEntry("profile", json.encodeToString(com.nutriai.data.remote.dto.ProfileDto.serializer(), r.getOrThrow()!!), System.currentTimeMillis())) }
        if (r.isFailure) {
            val cached = runCatching { cacheDao.get("profile")?.let { json.decodeFromString(com.nutriai.data.remote.dto.ProfileDto.serializer(), it.json) } }.getOrNull()
            if (cached != null) return Result.success(cached)
        }
        return r
    }

    /**
     * Pushes a changed eating pattern to the server so the diet generator uses it (server is the
     * source of truth). Best-effort: needs a complete profile (sensitive block); no-ops otherwise.
     * Reuses saveProfile so the plan + targets regenerate for the new pattern.
     */
    suspend fun updateEatingPattern(pattern: String): Result<Unit> = runCatching {
        val p = api.getProfile().profile ?: return@runCatching
        val s = p.sensitive ?: return@runCatching // incomplete profile - keep local only
        saveProfile(
            ProfileUpsertRequest(
                heightCm = p.heightCm,
                activityLevel = p.activityLevel,
                goal = p.goal,
                dietType = p.dietType,
                reducedMobility = p.reducedMobility,
                sensitive = s.copy(eatingPattern = pattern),
            ),
        ).getOrThrow()
    }

    /**
     * Pushes a changed body-type / physique-goal selection to the server. Real bug fixed here:
     * the standalone "Body type" screen used to save ONLY to local on-device prefs
     * (BodyTypePrefs) - it never reached the server at all, so `physiqueGoal` (which the calorie
     * engine actually reads to decide cut/lean_bulk/recomp/maintain) never changed, and neither
     * did bodyTypeCurrent/bodyTypeGoal even though they round-trip through the profile. A user
     * changing their goal here saw the exact same target as before because nothing was ever sent.
     * Reuses saveProfile so the target/macros/plan regenerate immediately, same as every other
     * profile field.
     */
    suspend fun updateBodyType(bodyTypeCurrent: String?, bodyTypeGoal: String?, physiqueGoal: String?): Result<Unit> = runCatching {
        val p = api.getProfile().profile ?: return@runCatching
        val s = p.sensitive ?: return@runCatching // incomplete profile - keep local only
        saveProfile(
            ProfileUpsertRequest(
                heightCm = p.heightCm,
                activityLevel = p.activityLevel,
                goal = p.goal,
                dietType = p.dietType,
                reducedMobility = p.reducedMobility,
                sensitive = s.copy(
                    bodyTypeCurrent = bodyTypeCurrent ?: s.bodyTypeCurrent,
                    bodyTypeGoal = bodyTypeGoal ?: s.bodyTypeGoal,
                    physiqueGoal = physiqueGoal ?: s.physiqueGoal,
                ),
            ),
        ).getOrThrow()
    }

    suspend fun latestCalc(): Result<CalcResult?> = runCatching { api.latestCalc().result }

    /** Safe-pace preview for reaching [targetWeightKg] in [weeks] (server uses stored current weight). */
    suspend fun goalFeasibility(req: com.nutriai.data.remote.dto.FeasibilityRequest): Result<com.nutriai.data.remote.dto.FeasibilityReport> =
        runCatching { api.goalFeasibility(req).report }

    suspend fun goalTimeline(targetWeightKg: Double, weeks: Int): Result<com.nutriai.data.remote.dto.GoalTimeline> =
        runCatching { api.goalTimeline(com.nutriai.data.remote.dto.GoalTimelineRequest(targetWeightKg, weeks)) }

    /** Fetches the dashboard; serves cached data instantly, then refreshes from network. */
    suspend fun dashboard(): Result<Dashboard> {
        val r = runCatching { api.dashboard().dashboard }
        return if (r.isSuccess) {
            val d = r.getOrThrow()
            runCatching { cacheDao.put(CacheEntry("dashboard", json.encodeToString(Dashboard.serializer(), d), System.currentTimeMillis())) }
            Result.success(d)
        } else {
            val cached = runCatching {
                cacheDao.get("dashboard")?.let { json.decodeFromString(Dashboard.serializer(), it.json) }
            }.getOrNull()
            if (cached != null) Result.success(cached) else r
        }
    }

    /** Returns cached dashboard immediately (null if none), without hitting the network. */
    suspend fun cachedDashboard(): Dashboard? = runCatching {
        cacheDao.get("dashboard")?.let { json.decodeFromString(Dashboard.serializer(), it.json) }
    }.getOrNull()

    /** Fetches the latest plan; on network failure falls back to the last cached copy. */
    suspend fun latestPlan(): Result<PlanDto?> {
        val r = runCatching { api.latestPlan().plan }
        return if (r.isSuccess) {
            var p = r.getOrThrow()
            // The app must only ever show current data: a plan built on an earlier day (its "Today" is no longer today) is
            // replaced by a fresh one the first time the app is opened on the new eating day (which starts at 4 am).
            if (p != null) {
                val eatingToday = java.time.LocalDateTime.now().minusHours(4).toLocalDate().toString()
                val planToday = p.days.firstOrNull { it.label?.startsWith("Today") == true }?.date
                if (planToday != null && planToday != eatingToday) {
                    generatePlan(2).getOrNull()?.let { p = it }
                }
            }
            if (p != null) {
                runCatching { cacheDao.put(CacheEntry("plan", json.encodeToString(PlanDto.serializer(), p), System.currentTimeMillis())) }
            }
            Result.success(p)
        } else {
            val cached = runCatching {
                cacheDao.get("plan")?.let { json.decodeFromString(PlanDto.serializer(), it.json) }
            }.getOrNull()
            if (cached != null) Result.success(cached) else r
        }
    }

    /** Every plan request carries the workout time from Settings, so the meals are timed around the session. */
    private suspend fun planRequest(days: Int): com.nutriai.data.remote.dto.GeneratePlanRequest {
        val slot = workoutSlot(reminderPrefs.workoutTime().first)
        val today = java.time.LocalDateTime.now().minusHours(4).toLocalDate() // the eating day rolls over at 4 am
        val training = mutableMapOf<String, String>()
        // Today counts as a training day unless the morning check-in said "Not today".
        if (!com.nutriai.ui.move.SessionStore.saidNoToday(appContext)) training[today.toString()] = slot
        training[today.plusDays(1).toString()] = slot
        return com.nutriai.data.remote.dto.GeneratePlanRequest(days, training)
    }

    /** Re-plans today and tomorrow around the new workout time and drops stale cached copies. */
    suspend fun replanForWorkoutTime() {
        generatePlan(2)
        runCatching { cacheDao.delete("plan"); cacheDao.delete("dashboard") }
    }

    suspend fun generatePlan(days: Int = 2): Result<PlanDto?> = runCatching { api.generatePlan(planRequest(days)).plan }

    suspend fun swapMeal(dayIndex: Int, slot: String): Result<PlanDto?> = runCatching {
        api.swapMeal(com.nutriai.data.remote.dto.SwapMealRequest(dayIndex, slot)).plan
    }

    suspend fun chat(message: String): Result<ChatReply> = runCatching { api.chat(ChatRequest(message)).reply }

    suspend fun adaptation(): Result<com.nutriai.data.remote.dto.Adaptation> =
        runCatching { api.adaptation().adaptation }

    suspend fun adherence(): Result<com.nutriai.data.remote.dto.AdherenceRead> =
        runCatching { api.adherence().adherence }

    suspend fun supplements(): Result<List<com.nutriai.data.remote.dto.SuggestedSupplement>> =
        runCatching { api.supplements().supplements }

    suspend fun guidance(): Result<com.nutriai.data.remote.dto.Guidance> =
        runCatching { api.guidance().guidance }

    // ---- Cycle ----
    suspend fun cycle(): Result<com.nutriai.data.remote.dto.Cycle> =
        runCatching { api.cycle().cycle }

    suspend fun logPeriod(startDate: String? = null): Result<Unit> =
        runCatching { api.logPeriod(com.nutriai.data.remote.dto.LogPeriodRequest(startDate)) }

    suspend fun endPeriod(): Result<Unit> = runCatching { api.endPeriod() }

    // ---- Wellness ----
    suspend fun wellness(): Result<com.nutriai.data.remote.dto.Wellness> =
        runCatching { api.wellness() }

    suspend fun recommendWellness(mood: Int?): Result<com.nutriai.data.remote.dto.WellnessRecommendation> =
        runCatching { api.recommendWellness(mood).recommendation }

    suspend fun wellnessSuggest(mood: Int? = null, energy: Int? = null, sleep: Double? = null): Result<com.nutriai.data.remote.dto.NowSuggestion> =
        runCatching { api.wellnessSuggest(mood, energy, sleep).suggestion }

    suspend fun logWellnessSession(refId: String): Result<com.nutriai.data.remote.dto.WellnessSessionDto> =
        runCatching { api.logWellnessSession(com.nutriai.data.remote.dto.WellnessSessionRequest(refId)).session }

    suspend fun wellnessHistory(): Result<com.nutriai.data.remote.dto.WellnessHistory> =
        runCatching { api.wellnessHistory() }

    // ---- Health rating + coach brief ----
    suspend fun rating(): Result<com.nutriai.data.remote.dto.RatingResult> =
        runCatching { api.rating().rating }

    suspend fun coachToday(): Result<com.nutriai.data.remote.dto.CoachTodayEnvelope> {
        val r = runCatching { api.coachToday() }
        if (r.isSuccess) runCatching { cacheDao.put(CacheEntry("coachToday", json.encodeToString(com.nutriai.data.remote.dto.CoachTodayEnvelope.serializer(), r.getOrThrow()), System.currentTimeMillis())) }
        if (r.isFailure) {
            val cached = runCatching { cacheDao.get("coachToday")?.let { json.decodeFromString(com.nutriai.data.remote.dto.CoachTodayEnvelope.serializer(), it.json) } }.getOrNull()
            if (cached != null) return Result.success(cached)
        }
        return r
    }

    suspend fun dailySchedule(): Result<com.nutriai.data.remote.dto.DailyScheduleResponse> {
        val r = runCatching { api.dailySchedule() }
        if (r.isSuccess) runCatching { cacheDao.put(CacheEntry("dailySchedule", json.encodeToString(com.nutriai.data.remote.dto.DailyScheduleResponse.serializer(), r.getOrThrow()), System.currentTimeMillis())) }
        if (r.isFailure) {
            val cached = runCatching { cacheDao.get("dailySchedule")?.let { json.decodeFromString(com.nutriai.data.remote.dto.DailyScheduleResponse.serializer(), it.json) } }.getOrNull()
            if (cached != null) return Result.success(cached)
        }
        return r
    }

    suspend fun comebackPlan(): Result<com.nutriai.data.remote.dto.ComebackPlan> =
        runCatching { api.comebackPlan() }

    suspend fun sickDayPlan(req: com.nutriai.data.remote.dto.SickDayRequest): Result<com.nutriai.data.remote.dto.SickDayPlan> =
        runCatching { api.sickDayPlan(req) }

    suspend fun femalePlan(cycleDay: Int? = null, equipment: String? = null): Result<com.nutriai.data.remote.dto.FemalePlanResponse> =
        runCatching { api.femalePlan(cycleDay, equipment) }

    suspend fun weeklyReview(): Result<kotlinx.serialization.json.JsonObject> =
        runCatching { api.weeklyReview() }

    suspend fun deloadCheck(): Result<kotlinx.serialization.json.JsonObject> =
        runCatching { api.deloadCheck() }

    suspend fun exerciseLogHistory(): Result<kotlinx.serialization.json.JsonObject> =
        runCatching { api.exerciseHistoryNames() }

    suspend fun exerciseLogForName(name: String): Result<List<kotlinx.serialization.json.JsonObject>> =
        runCatching { api.exerciseHistoryForName(name) }

    suspend fun recoveryReport(): Result<kotlinx.serialization.json.JsonObject> =
        runCatching { api.recoveryReport() }

    suspend fun registerFcmToken(token: String): Result<kotlinx.serialization.json.JsonObject> =
        runCatching { api.registerFcmToken(kotlinx.serialization.json.buildJsonObject { put("token", kotlinx.serialization.json.JsonPrimitive(token)) }) }

    suspend fun unregisterFcmToken(token: String): Result<kotlinx.serialization.json.JsonObject> =
        runCatching { api.unregisterFcmToken(kotlinx.serialization.json.buildJsonObject { put("token", kotlinx.serialization.json.JsonPrimitive(token)) }) }

    suspend fun testFcmPush(): Result<kotlinx.serialization.json.JsonObject> =
        runCatching { api.testFcmPush() }

    /**
     * Trigger the (cold-starting) backend and poll until it answers OK, so the splash can hold
     * until the server is actually up. Bounded (~18s) so it never blocks forever.
     */
    suspend fun warmup(): Boolean {
        val root = com.nutriai.BuildConfig.API_BASE_URL.substringBefore("/api/v1")
        // Gentle poll - the first ping triggers the cold boot; a few light retries catch when it's up.
        repeat(6) {
            val up = runCatching { api.ping("$root/health").isSuccessful }.getOrDefault(false)
            if (up) return true
            kotlinx.coroutines.delay(2500)
        }
        return false
    }

    // ---- Reminder prefs (server mirror) ----
    suspend fun reminderPrefs(): Result<com.nutriai.data.remote.dto.ReminderPrefsDto> =
        runCatching { api.reminderPrefs().prefs }

    suspend fun putReminderPrefs(prefs: com.nutriai.data.remote.dto.ReminderPrefsDto): Result<com.nutriai.data.remote.dto.ReminderPrefsDto> =
        runCatching { api.putReminderPrefs(prefs).prefs }

    // ---- History (day-by-day trends) ----
    suspend fun history(days: Int): Result<com.nutriai.data.remote.dto.DailyHistory> =
        runCatching { api.history(days) }

    // ---- Discipline habits ----
    suspend fun disciplineToday(steps: Int? = null, sleepHours: Double? = null): Result<com.nutriai.data.remote.dto.DisciplineToday> =
        runCatching { api.disciplineToday(steps, sleepHours) }

    suspend fun toggleHabit(id: String, done: Boolean): Result<com.nutriai.data.remote.dto.DisciplineToday> =
        runCatching { api.toggleHabit(id, com.nutriai.data.remote.dto.HabitToggleRequest(done)) }

    suspend fun createHabit(title: String): Result<Unit> =
        runCatching { api.createHabit(com.nutriai.data.remote.dto.HabitCreateRequest(title)); Unit }

    suspend fun deleteHabit(id: String): Result<Unit> =
        runCatching { api.deleteHabit(id); Unit }

    // ---- AI vision ----
    suspend fun assessBodyPhoto(imageBase64: String): Result<com.nutriai.data.remote.dto.BodyAssessment> =
        runCatching { api.assessBodyPhoto(com.nutriai.data.remote.dto.PhotoRequest(imageBase64)).assessment }

    suspend fun mealPhoto(imageBase64: String): Result<com.nutriai.data.remote.dto.MealPhotoResult> =
        runCatching { api.mealPhoto(com.nutriai.data.remote.dto.PhotoRequest(imageBase64)) }

    // ---- Recipes ----
    suspend fun recipe(food: String, foodId: String?): Result<com.nutriai.data.remote.dto.Recipe> =
        runCatching { api.recipe(food, foodId).recipe }

    // ---- Homemade recipe builder ----
    suspend fun createRecipe(name: String, ingredients: List<com.nutriai.data.remote.dto.RecipeIngredientInput>): Result<com.nutriai.data.remote.dto.UserRecipeDto> =
        runCatching { api.createRecipe(com.nutriai.data.remote.dto.CreateRecipeRequest(name, ingredients)).recipe }

    suspend fun userRecipes(): Result<List<com.nutriai.data.remote.dto.UserRecipeDto>> =
        runCatching { api.userRecipes().recipes }

    suspend fun deleteRecipe(id: String): Result<Unit> = runCatching { api.deleteRecipe(id) }

    suspend fun logRecipe(id: String, mealSlot: String, percent: Double? = null, grams: Double? = null): Result<Unit> =
        runCatching { api.logRecipe(id, com.nutriai.data.remote.dto.LogRecipeRequest(mealSlot, percent, grams)) }

    // ---- Chat history ----
    suspend fun chatHistory(): Result<List<com.nutriai.data.remote.dto.ChatMessageDto>> =
        runCatching { api.chatHistory().messages }

    suspend fun clearChatHistory(): Result<Unit> = runCatching { api.clearChatHistory() }

    // ---- Saved / recent foods ----
    suspend fun saveFood(body: com.nutriai.data.remote.dto.SavedFoodRequest): Result<Unit> =
        runCatching { api.saveFood(body); Unit }

    suspend fun savedFoods(): Result<List<com.nutriai.data.remote.dto.SavedFood>> =
        runCatching { api.savedFoods().foods }

    suspend fun deleteSavedFood(id: String): Result<Unit> = runCatching { api.deleteSavedFood(id) }

    suspend fun recentFoods(): Result<List<com.nutriai.data.remote.dto.RecentFood>> =
        runCatching { api.recentFoods().foods }

    suspend fun applyAdaptation(): Result<com.nutriai.data.remote.dto.AdaptApplyResponse> =
        runCatching { api.applyAdaptation() }

    suspend fun searchFoods(q: String): Result<List<com.nutriai.data.remote.dto.FoodDto>> = runCatching {
        api.foodsSearch(if (q.isBlank()) null else q).foods
    }

    /** AI-estimates and permanently saves a Food row for an ingredient the catalog/USDA lacks
     * (e.g. raw "bajra flour") - the returned food can be used immediately as a recipe ingredient. */
    suspend fun aiEstimateFood(name: String): Result<com.nutriai.data.remote.dto.FoodDto> = runCatching {
        api.aiEstimateFood(com.nutriai.data.remote.dto.AiEstimateFoodRequest(name)).food
    }

    /** Real high-protein foods from the food DB, ranked by protein - powers the High Protein tab. */
    suspend fun highProteinFoods(): Result<List<com.nutriai.data.remote.dto.FoodDto>> = runCatching {
        api.highProteinFoods().foods
    }

    /** Anything logged that isn't in the catalog is remembered in "My foods" so it can be added again later. Best-effort. */
    private suspend fun autoSaveFood(name: String, p: com.nutriai.data.remote.dto.FoodLogPer100g, barcode: String? = null) {
        runCatching {
            api.saveFood(
                com.nutriai.data.remote.dto.SavedFoodRequest(
                    name = name, kcal = p.kcal, proteinG = p.proteinG, carbG = p.carbG, fatG = p.fatG,
                    fiberG = p.fiberG, sugarG = p.sugarG, sodiumMg = p.sodiumMg, barcode = barcode,
                ),
            )
        }
    }

    suspend fun logFood(slot: String, foodId: String, grams: Double): Result<Unit> = runCatching {
        api.logFood(FoodLogRequest(mealSlot = slot, grams = grams, foodId = foodId))
    }

    /** Logs any food (local or USDA) by name + per-100g so no local DB row is required. */
    suspend fun logFoodItem(
        slot: String,
        food: com.nutriai.data.remote.dto.FoodDto,
        grams: Double,
    ): Result<Unit> = runCatching {
        api.logFood(
            FoodLogRequest(
                mealSlot = slot,
                grams = grams,
                // Link local catalog foods by id so the server can estimate vitamins & minerals.
                // USDA results have no local Food row, so leave foodId null for them.
                foodId = if (food.source != "local") null else food.id,
                foodName = food.name,
                per100g = com.nutriai.data.remote.dto.FoodLogPer100g(
                    kcal = food.kcal,
                    proteinG = food.proteinG,
                    carbG = food.carbG,
                    fatG = food.fatG,
                    fiberG = food.fiberG,
                    sugarG = food.sugarG,
                    sodiumMg = food.sodiumMg,
                ),
                entryMethod = if (food.source != "local") "barcode" else "text",
            ),
        )
        if (food.source != "local") autoSaveFood(food.name, com.nutriai.data.remote.dto.FoodLogPer100g(food.kcal, food.proteinG, food.carbG, food.fatG, food.fiberG, food.sugarG, food.sodiumMg))
    }

    /** Logs any food by name + per-100g (used by recents, saved foods and photo detection). */
    suspend fun logNamed(
        slot: String,
        name: String,
        per100g: com.nutriai.data.remote.dto.FoodLogPer100g,
        grams: Double,
        method: String = "text",
    ): Result<Unit> = runCatching {
        api.logFood(
            FoodLogRequest(mealSlot = slot, grams = grams, foodName = name, per100g = per100g, entryMethod = method),
        )
        if (method == "photo") autoSaveFood(name, per100g)
    }

    suspend fun logWater(ml: Int): Result<Unit> = runCatching { api.logWater(WaterLogRequest(ml)) }

    suspend fun todayLogs(): Result<List<com.nutriai.data.remote.dto.FoodLogEntry>> =
        runCatching { api.todayLogs().entries }

    suspend fun foodLogs(date: String?): Result<List<com.nutriai.data.remote.dto.FoodLogEntry>> =
        runCatching { api.foodLogs(date).entries }

    suspend fun deleteFoodLog(id: String): Result<Unit> = runCatching { api.deleteFoodLog(id) }

    suspend fun reportPdfBytes(): Result<ByteArray> = runCatching { api.weeklyPdf().bytes() }

    /** The AI weekly/monthly report as PDF or HTML bytes. */
    suspend fun aiReportBytes(monthly: Boolean, html: Boolean): Result<ByteArray> = runCatching {
        val range = if (monthly) "monthly" else "weekly"
        if (html) api.aiReportHtml(range).bytes() else api.aiReportPdf(range).bytes()
    }

    /** Full account data export as JSON bytes (spec Section 12: backup/restore). */
    suspend fun exportDataBytes(): Result<ByteArray> = runCatching { api.exportData().bytes() }

    /**
     * Best-effort restore from an exported JSON (spec Section 12). There is no server bulk-import, so
     * we re-log the food entries via the normal logging endpoint (they land on today's date). Returns
     * how many entries were re-logged.
     */
    suspend fun importFoodLogs(jsonBytes: ByteArray): Result<Int> = runCatching {
        val root = json.parseToJsonElement(String(jsonBytes)) as kotlinx.serialization.json.JsonObject
        val logs = root["foodLogs"] as? kotlinx.serialization.json.JsonArray
            ?: throw IllegalArgumentException("No foodLogs in this file")
        var count = 0
        for (el in logs) {
            val o = el as? kotlinx.serialization.json.JsonObject ?: continue
            fun d(k: String) = (o[k] as? kotlinx.serialization.json.JsonPrimitive)?.content?.toDoubleOrNull() ?: 0.0
            fun s(k: String) = (o[k] as? kotlinx.serialization.json.JsonPrimitive)?.content
            val name = s("foodName") ?: continue
            val grams = d("grams").takeIf { it > 0 } ?: 100.0
            val f = 100.0 / grams
            val r = logNamed(
                slot = s("mealSlot") ?: "breakfast",
                name = name,
                per100g = com.nutriai.data.remote.dto.FoodLogPer100g(
                    kcal = d("kcal") * f, proteinG = d("proteinG") * f, carbG = d("carbG") * f,
                    fatG = d("fatG") * f, fiberG = d("fiberG") * f, sugarG = d("sugarG") * f, sodiumMg = d("sodiumMg") * f,
                ),
                grams = grams,
                method = "import",
            )
            if (r.isSuccess) count++
        }
        count
    }

    // ---- Check-ins ----
    suspend fun createCheckin(body: com.nutriai.data.remote.dto.CheckinRequest): Result<Unit> =
        runCatching { api.createCheckin(body); Unit }

    suspend fun checkins(): Result<List<com.nutriai.data.remote.dto.CheckinDto>> =
        runCatching { api.checkins().checkins }

    // ---- Grocery ----
    suspend fun grocery(): Result<com.nutriai.data.remote.dto.Grocery> =
        runCatching { api.grocery().grocery }

    // ---- Reports ----
    suspend fun weeklyReport(): Result<com.nutriai.data.remote.dto.WeeklyReport> =
        runCatching { api.weeklyReport().report }

    /** Premium HTML report over a consolidated span (range = weekly|monthly, count = periods). */
    suspend fun reportHtml(range: String, count: Int): Result<String> =
        runCatching { api.reportHtml(range, count).html }

    // ---- Gamification ----
    suspend fun gamification(): Result<com.nutriai.data.remote.dto.Gamification> =
        runCatching { api.gamification().gamification }

    // ---- Health risk ----
    suspend fun risk(sleepHours: Double? = null, hydrationPct: Double? = null): Result<com.nutriai.data.remote.dto.RiskAssessment> =
        runCatching { api.risk(sleepHours, hydrationPct).risk }

    // ---- Family ----
    suspend fun family(): Result<List<com.nutriai.data.remote.dto.FamilyMemberDto>> =
        runCatching { api.family().members }

    suspend fun addFamilyMember(body: com.nutriai.data.remote.dto.FamilyMemberRequest): Result<Unit> =
        runCatching { api.addFamilyMember(body); Unit }

    suspend fun familyCalc(id: String): Result<com.nutriai.data.remote.dto.CalcResult?> =
        runCatching { api.familyCalc(id).result }

    // ---- Workout ----
    suspend fun exercisePlan(soreness: Int? = null): Result<com.nutriai.data.remote.dto.WeeklyWorkout> =
        runCatching { api.exercisePlan(soreness).plan }

    /** Plan plus the auto level-up/ease-down suggestion. */
    suspend fun exercisePlanFull(soreness: Int? = null): Result<com.nutriai.data.remote.dto.WorkoutEnvelope> =
        runCatching { api.exercisePlan(soreness) }

    // ---- Workout logging ----
    suspend fun logExercise(body: com.nutriai.data.remote.dto.ExerciseLogRequest): Result<com.nutriai.data.remote.dto.ExerciseLogDto> =
        runCatching { api.logExercise(body).entry }

    suspend fun exerciseLogs(date: String?): Result<List<com.nutriai.data.remote.dto.ExerciseLogDto>> =
        runCatching { api.exerciseLogs(date).entries }

    suspend fun lastPerformance(): Result<Map<String, com.nutriai.data.remote.dto.LastPerformance>> =
        runCatching { api.exerciseLast().last }

    /** Everything logged in the last [days] days - drives the check-in's suggestion and the region balance. */
    suspend fun recentExerciseLogs(days: Int = 30): Result<List<com.nutriai.data.remote.dto.ExerciseLogDto>> =
        runCatching { api.recentExerciseLogs(days).entries }

    suspend fun deleteExerciseLog(id: String): Result<Unit> =
        runCatching { api.deleteExerciseLog(id) }

    /** Best-effort sync of today's Health Connect step count, so real-activity detection has history to work from. */
    suspend fun syncSteps(date: String, steps: Int): Result<Unit> =
        runCatching { api.syncSteps(com.nutriai.data.remote.dto.StepsSyncRequest(date, steps)) }.map {}

    /** Estimated 1-rep-max over time, per exercise (from logged weighted sets). */
    suspend fun strengthTrend(): Result<List<com.nutriai.data.remote.dto.StrengthTrend>> =
        runCatching { api.strengthTrend().trends }
    // ---- Vitals & labs ----
    suspend fun logVital(
        type: String,
        value: Double? = null,
        systolic: Int? = null,
        diastolic: Int? = null,
        note: String? = null,
        measuredAt: String? = null,
    ): Result<com.nutriai.data.remote.dto.LogVitalResponse> = runCatching {
        api.logVital(
            com.nutriai.data.remote.dto.LogVitalRequest(
                type = type,
                value = value,
                systolic = systolic,
                diastolic = diastolic,
                note = note,
                measuredAt = measuredAt,
            ),
        )
    }

    suspend fun vitalSeries(type: String, rangeDays: Int? = null): Result<com.nutriai.data.remote.dto.VitalSeries> =
        runCatching { api.vitalSeries(type, rangeDays) }

    suspend fun vitalsSummary(): Result<com.nutriai.data.remote.dto.VitalsSummaryResponse> {
        val r = runCatching { api.vitalsSummary() }
        if (r.isSuccess) {
            runCatching { cacheDao.put(CacheEntry("vitalsSummary", json.encodeToString(com.nutriai.data.remote.dto.VitalsSummaryResponse.serializer(), r.getOrThrow()), System.currentTimeMillis())) }
            return r
        }
        val cached = runCatching { cacheDao.get("vitalsSummary")?.let { json.decodeFromString(com.nutriai.data.remote.dto.VitalsSummaryResponse.serializer(), it.json) } }.getOrNull()
        return if (cached != null) Result.success(cached) else r
    }

    // ---- Medications & supplements ----
    suspend fun medications(): Result<com.nutriai.data.remote.dto.MedicationsEnvelope> =
        runCatching { api.medications() }

    suspend fun createMedication(body: com.nutriai.data.remote.dto.MedicationRequest): Result<com.nutriai.data.remote.dto.MedicationDto> =
        runCatching { api.createMedication(body).medication }

    suspend fun updateMedication(id: String, body: com.nutriai.data.remote.dto.MedicationRequest): Result<com.nutriai.data.remote.dto.MedicationDto> =
        runCatching { api.updateMedication(id, body).medication }

    suspend fun setMedicationActive(id: String, active: Boolean): Result<Unit> = runCatching {
        val res = api.setMedicationActive(id, com.nutriai.data.remote.dto.MedicationActiveRequest(active))
        if (!res.isSuccessful) error("Couldn't update")
        Unit
    }

    suspend fun deleteMedication(id: String): Result<Unit> = runCatching {
        val res = api.deleteMedication(id)
        if (!res.isSuccessful) error("Couldn't delete")
        Unit
    }

    suspend fun logMedication(id: String): Result<Unit> = runCatching {
        val res = api.logMedication(id)
        if (!res.isSuccessful) error("Couldn't log")
        Unit
    }

    // ---- Progress / body (physique tracking) ----
    suspend fun logBodyMetric(
        body: com.nutriai.data.remote.dto.BodyMetricRequest,
    ): Result<com.nutriai.data.remote.dto.BodyMetricResponse> =
        runCatching { api.logBodyMetric(body) }

    suspend fun bodyMetrics(range: Int? = null): Result<com.nutriai.data.remote.dto.BodySeries> {
        val key = "bodyMetrics_${range ?: "all"}"
        val r = runCatching { api.bodyMetrics(range) }
        if (r.isSuccess) {
            runCatching { cacheDao.put(CacheEntry(key, json.encodeToString(com.nutriai.data.remote.dto.BodySeries.serializer(), r.getOrThrow()), System.currentTimeMillis())) }
            return r
        }
        val cached = runCatching { cacheDao.get(key)?.let { json.decodeFromString(com.nutriai.data.remote.dto.BodySeries.serializer(), it.json) } }.getOrNull()
        return if (cached != null) Result.success(cached) else r
    }

    suspend fun deleteBodyMetric(id: String): Result<Unit> =
        runCatching { api.deleteBodyMetric(id); Unit }

    suspend fun bodyProjection(): Result<com.nutriai.data.remote.dto.BodyProjection> =
        runCatching { api.bodyProjection() }

    suspend fun addBodyPhoto(localRef: String, caption: String? = null): Result<com.nutriai.data.remote.dto.BodyPhotoDto> =
        runCatching { api.addBodyPhoto(com.nutriai.data.remote.dto.BodyPhotoRequest(localRef, caption)).photo }

    suspend fun bodyPhotos(): Result<List<com.nutriai.data.remote.dto.BodyPhotoDto>> =
        runCatching { api.bodyPhotos().photos }

    suspend fun deleteBodyPhoto(id: String): Result<Unit> = runCatching {
        val res = api.deleteBodyPhoto(id)
        if (!res.isSuccessful) error("Couldn't delete")
        Unit
    }

    // ---- Mood / stress / sleep check-in ----
    suspend fun saveMoodCheckin(
        mood: Int? = null,
        stress: Int? = null,
        sleepQuality: Int? = null,
        notes: String? = null,
    ): Result<Unit> = runCatching {
        api.createMoodCheckin(
            com.nutriai.data.remote.dto.MoodCheckinRequest(
                mood = mood, stress = stress, sleepQuality = sleepQuality, notes = notes,
            ),
        )
        Unit
    }

    suspend fun moodCheckins(): Result<com.nutriai.data.remote.dto.MoodSeriesResponse> =
        runCatching { api.moodCheckins() }

    // ---- Red-flag safety net ----
    suspend fun checkRedFlags(text: String): Result<com.nutriai.data.remote.dto.RedFlagResponse> =
        runCatching { api.redFlags(com.nutriai.data.remote.dto.RedFlagRequest(text)) }

    // ---- Offline sync ----
    /**
     * Replays an action that was queued while offline.
     * Returns true if the server accepted it.
     */
    suspend fun replayOfflineAction(action: String, endpoint: String, payload: String): Boolean {
        return runCatching {
            when (action) {
                "log_food" -> {
                    val req = json.decodeFromString(FoodLogRequest.serializer(), payload)
                    api.logFood(req)
                }
                "log_water" -> {
                    val req = json.decodeFromString(WaterLogRequest.serializer(), payload)
                    api.logWater(req)
                }
                "log_exercise" -> {
                    val req = json.decodeFromString(com.nutriai.data.remote.dto.ExerciseLogRequest.serializer(), payload)
                    api.logExercise(req)
                }
                "log_body_metric" -> {
                    val req = json.decodeFromString(com.nutriai.data.remote.dto.BodyMetricRequest.serializer(), payload)
                    api.logBodyMetric(req)
                }
                "toggle_habit" -> {
                    val parts = payload.split("|")
                    api.toggleHabit(parts[0], com.nutriai.data.remote.dto.HabitToggleRequest(parts[1].toBoolean()))
                }
                "checkin" -> {
                    val req = json.decodeFromString(com.nutriai.data.remote.dto.CheckinRequest.serializer(), payload)
                    api.createCheckin(req)
                }
                else -> throw IllegalArgumentException("Unknown offline action: $action")
            }
            true
        }.getOrDefault(false)
    }

    /** Queue an action for offline sync. WorkManager will drain it when network returns. */
    suspend fun queueOfflineAction(action: String, endpoint: String, payload: String) {
        cacheDao.enqueue(
            com.nutriai.data.local.cache.SyncQueueEntry(
                action = action,
                endpoint = endpoint,
                payload = payload,
            ),
        )
    }

    suspend fun pendingSyncCount(): Int = cacheDao.pendingSyncCount()

    /** Cache-first exercise plan. */
    suspend fun exercisePlanCached(soreness: Int? = null): Result<com.nutriai.data.remote.dto.WeeklyWorkout> {
        val r = exercisePlan(soreness)
        if (r.isSuccess) {
            runCatching {
                cacheDao.put(CacheEntry("exercisePlan", json.encodeToString(com.nutriai.data.remote.dto.WeeklyWorkout.serializer(), r.getOrThrow()), System.currentTimeMillis()))
            }
            return r
        }
        val cached = runCatching {
            cacheDao.get("exercisePlan")?.let { json.decodeFromString(com.nutriai.data.remote.dto.WeeklyWorkout.serializer(), it.json) }
        }.getOrNull()
        return if (cached != null) Result.success(cached) else r
    }

    // ---- Social ----
    suspend fun socialSearch(q: String): Result<kotlinx.serialization.json.JsonObject> = runCatching { api.socialSearch(q) }
    suspend fun sendFriendRequest(receiverId: String): Result<kotlinx.serialization.json.JsonObject> = runCatching { api.sendFriendRequest(kotlinx.serialization.json.buildJsonObject { put("receiverId", kotlinx.serialization.json.JsonPrimitive(receiverId)) }) }
    suspend fun respondFriendRequest(id: String, status: String): Result<kotlinx.serialization.json.JsonObject> = runCatching { api.respondFriendRequest(id, kotlinx.serialization.json.buildJsonObject { put("status", kotlinx.serialization.json.JsonPrimitive(status)) }) }
    suspend fun friends(): Result<kotlinx.serialization.json.JsonObject> = runCatching { api.friends() }
    suspend fun friendRequests(): Result<kotlinx.serialization.json.JsonObject> = runCatching { api.friendRequests() }
    suspend fun removeFriend(id: String): Result<kotlinx.serialization.json.JsonObject> = runCatching { api.removeFriend(id) }
    suspend fun createChallenge(body: kotlinx.serialization.json.JsonObject): Result<kotlinx.serialization.json.JsonObject> = runCatching { api.createChallenge(body) }
    suspend fun challenges(): Result<kotlinx.serialization.json.JsonObject> = runCatching { api.challenges() }
    suspend fun updateChallengeProgress(id: String, value: Double): Result<kotlinx.serialization.json.JsonObject> = runCatching { api.updateChallengeProgress(id, kotlinx.serialization.json.buildJsonObject { put("value", kotlinx.serialization.json.JsonPrimitive(value)) }) }
    suspend fun leaderboard(): Result<kotlinx.serialization.json.JsonObject> = runCatching { api.leaderboard() }
    suspend fun partnerWorkout(partnerId: String): Result<kotlinx.serialization.json.JsonObject> = runCatching { api.partnerWorkout(partnerId) }

    suspend fun deleteAccount(): Result<Unit> = runCatching { api.deleteAccount() }

    suspend fun me(): Result<com.nutriai.data.remote.dto.PublicUser> = runCatching { api.me().user }

    // ---- Barcode ----
    suspend fun barcode(code: String): Result<com.nutriai.data.remote.dto.BarcodeFood> =
        runCatching { api.barcode(code).food }

    /** Logs a scanned barcode food by name + per-100g (no local DB row needed). */
    suspend fun logBarcodeFood(
        slot: String,
        food: com.nutriai.data.remote.dto.BarcodeFood,
        grams: Double,
    ): Result<Unit> = runCatching {
        api.logFood(
            FoodLogRequest(
                mealSlot = slot,
                grams = grams,
                foodName = food.name,
                per100g = com.nutriai.data.remote.dto.FoodLogPer100g(
                    kcal = food.per100g.kcal,
                    proteinG = food.per100g.proteinG,
                    carbG = food.per100g.carbG,
                    fatG = food.per100g.fatG,
                    fiberG = food.per100g.fiberG,
                    sugarG = food.per100g.sugarG,
                    sodiumMg = food.per100g.sodiumMg,
                ),
                entryMethod = "barcode",
            ),
        )
        autoSaveFood(food.name, com.nutriai.data.remote.dto.FoodLogPer100g(food.per100g.kcal, food.per100g.proteinG, food.per100g.carbG, food.per100g.fatG, food.per100g.fiberG, food.per100g.sugarG, food.per100g.sodiumMg), null)
    }

    // ── Health Science ──
    suspend fun foodCheck(foodName: String): Result<kotlinx.serialization.json.JsonObject> = runCatching {
        api.foodCheck(kotlinx.serialization.json.buildJsonObject { put("food", kotlinx.serialization.json.JsonPrimitive(foodName)) })
    }

    suspend fun healthConditions(): Result<kotlinx.serialization.json.JsonObject> = runCatching { api.healthConditions() }

    suspend fun healthCondition(id: String): Result<kotlinx.serialization.json.JsonObject> = runCatching { api.healthCondition(id) }

    suspend fun healthEnhancements(): Result<kotlinx.serialization.json.JsonObject> = runCatching { api.healthEnhancements() }

    suspend fun steamedFoods(): Result<List<kotlinx.serialization.json.JsonObject>> = runCatching { api.steamedFoods() }

    suspend fun millets(): Result<List<kotlinx.serialization.json.JsonObject>> = runCatching { api.millets() }

    suspend fun proteinSources(): Result<List<kotlinx.serialization.json.JsonObject>> = runCatching { api.proteinSources() }

    suspend fun eliteDiets(): Result<kotlinx.serialization.json.JsonObject> = runCatching { api.eliteDiets() }

    suspend fun transformation(): Result<kotlinx.serialization.json.JsonObject> = runCatching { api.transformation() }
    suspend fun growthTask(): Result<kotlinx.serialization.json.JsonObject> = runCatching { api.growthTask() }
    suspend fun growthStory(): Result<kotlinx.serialization.json.JsonObject> = runCatching { api.growthStory() }
    suspend fun growthMotivation(): Result<kotlinx.serialization.json.JsonObject> = runCatching { api.growthMotivation() }
    suspend fun growthReact(): Result<kotlinx.serialization.json.JsonObject> = runCatching { api.growthReact() }
    suspend fun growthArea(cat: String): Result<kotlinx.serialization.json.JsonObject> = runCatching { api.growthArea(cat) }
}
