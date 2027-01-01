package com.nutriai.data.remote

import com.nutriai.data.remote.dto.AuthResponse
import com.nutriai.data.remote.dto.BarcodeEnvelope
import com.nutriai.data.remote.dto.CalcEnvelope
import com.nutriai.data.remote.dto.ChatEnvelope
import com.nutriai.data.remote.dto.ChatRequest
import com.nutriai.data.remote.dto.CheckinCreatedEnvelope
import com.nutriai.data.remote.dto.CheckinRequest
import com.nutriai.data.remote.dto.CheckinsEnvelope
import com.nutriai.data.remote.dto.DashboardEnvelope
import com.nutriai.data.remote.dto.FamilyEnvelope
import com.nutriai.data.remote.dto.FamilyMemberCreatedEnvelope
import com.nutriai.data.remote.dto.FamilyMemberRequest
import com.nutriai.data.remote.dto.FoodLogRequest
import com.nutriai.data.remote.dto.FoodsEnvelope
import com.nutriai.data.remote.dto.GamificationEnvelope
import com.nutriai.data.remote.dto.GroceryEnvelope
import com.nutriai.data.remote.dto.LoginRequest
import com.nutriai.data.remote.dto.PlanEnvelope
import com.nutriai.data.remote.dto.ProfileEnvelope
import com.nutriai.data.remote.dto.ProfileUpsertRequest
import com.nutriai.data.remote.dto.RegisterRequest
import com.nutriai.data.remote.dto.ReportEnvelope
import com.nutriai.data.remote.dto.WaterLogRequest
import kotlinx.serialization.json.JsonObject
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface NutriApi {
    /** Wakes the (cold-starting) backend. Any HTTP response means the server is up. */
    @GET
    suspend fun ping(@retrofit2.http.Url url: String): retrofit2.Response<okhttp3.ResponseBody>

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @POST("auth/forgot-password/verify")
    suspend fun forgotVerify(@Body body: com.nutriai.data.remote.dto.VerifyIdentityRequest): com.nutriai.data.remote.dto.VerifyIdentityResponse

    @POST("auth/reset-password")
    suspend fun resetPassword(@Body body: com.nutriai.data.remote.dto.ResetPasswordRequest): retrofit2.Response<Unit>

    @GET("profile")
    suspend fun getProfile(): ProfileEnvelope

    @PUT("profile")
    suspend fun putProfile(@Body body: ProfileUpsertRequest): ProfileEnvelope

    @POST("goal-feasibility")
    suspend fun goalFeasibility(
        @Body body: com.nutriai.data.remote.dto.FeasibilityRequest,
    ): com.nutriai.data.remote.dto.FeasibilityEnvelope

    @POST("goal-timeline")
    suspend fun goalTimeline(
        @Body body: com.nutriai.data.remote.dto.GoalTimelineRequest,
    ): com.nutriai.data.remote.dto.GoalTimeline

    @POST("calc")
    suspend fun computeCalc(): CalcEnvelope

    @GET("calc/latest")
    suspend fun latestCalc(): CalcEnvelope

    @GET("dashboard")
    suspend fun dashboard(): DashboardEnvelope

    @POST("plan")
    suspend fun generatePlan(@Body body: com.nutriai.data.remote.dto.GeneratePlanRequest): PlanEnvelope

    @GET("plan/latest")
    suspend fun latestPlan(): PlanEnvelope

    @POST("plan/swap")
    suspend fun swapMeal(@Body body: com.nutriai.data.remote.dto.SwapMealRequest): PlanEnvelope

    @POST("chat")
    suspend fun chat(@Body body: ChatRequest): ChatEnvelope

    @GET("adapt")
    suspend fun adaptation(): com.nutriai.data.remote.dto.AdaptEnvelope

    @GET("adherence")
    suspend fun adherence(): com.nutriai.data.remote.dto.AdherenceReadEnvelope

    @GET("supplements")
    suspend fun supplements(): com.nutriai.data.remote.dto.SupplementsEnvelope

    @GET("guidance")
    suspend fun guidance(): com.nutriai.data.remote.dto.GuidanceEnvelope

    @GET("cycle")
    suspend fun cycle(): com.nutriai.data.remote.dto.CycleEnvelope

    @POST("cycle/period")
    suspend fun logPeriod(@Body body: com.nutriai.data.remote.dto.LogPeriodRequest)

    @POST("cycle/end")
    suspend fun endPeriod(): Unit

    @GET("wellness")
    suspend fun wellness(): com.nutriai.data.remote.dto.Wellness

    @GET("wellness/recommend")
    suspend fun recommendWellness(@Query("mood") mood: Int?): com.nutriai.data.remote.dto.WellnessRecommendationEnvelope

    @POST("wellness/session")
    suspend fun logWellnessSession(@Body body: com.nutriai.data.remote.dto.WellnessSessionRequest): com.nutriai.data.remote.dto.WellnessSessionEnvelope

    @GET("wellness/history")
    suspend fun wellnessHistory(): com.nutriai.data.remote.dto.WellnessHistory

    @GET("wellness/suggest")
    suspend fun wellnessSuggest(
        @Query("mood") mood: Int?,
        @Query("energy") energy: Int?,
        @Query("sleep") sleep: Double?,
    ): com.nutriai.data.remote.dto.NowSuggestionEnvelope

    @GET("rating")
    suspend fun rating(): com.nutriai.data.remote.dto.RatingEnvelope

    @GET("coach/today")
    suspend fun coachToday(): com.nutriai.data.remote.dto.CoachTodayEnvelope

    @GET("coach/schedule")
    suspend fun dailySchedule(): com.nutriai.data.remote.dto.DailyScheduleResponse

    @GET("coach/comeback")
    suspend fun comebackPlan(): com.nutriai.data.remote.dto.ComebackPlan

    @retrofit2.http.POST("coach/sick-day")
    suspend fun sickDayPlan(@retrofit2.http.Body body: com.nutriai.data.remote.dto.SickDayRequest): com.nutriai.data.remote.dto.SickDayPlan

    @GET("coach/female-plan")
    suspend fun femalePlan(@retrofit2.http.Query("cycleDay") cycleDay: Int? = null, @retrofit2.http.Query("equipment") equipment: String? = null): com.nutriai.data.remote.dto.FemalePlanResponse

    @GET("coach/weekly-review")
    suspend fun weeklyReview(): JsonObject

    @GET("coach/deload-check")
    suspend fun deloadCheck(): JsonObject

    @GET("coach/exercise-history/names")
    suspend fun exerciseHistoryNames(): JsonObject

    @GET("coach/exercise-history/{name}")
    suspend fun exerciseHistoryForName(@retrofit2.http.Path("name") name: String): List<JsonObject>

    @GET("coach/recovery")
    suspend fun recoveryReport(): JsonObject

    @POST("fcm/register")
    suspend fun registerFcmToken(@Body body: JsonObject): JsonObject

    @retrofit2.http.HTTP(method = "DELETE", path = "fcm/unregister", hasBody = true)
    suspend fun unregisterFcmToken(@Body body: JsonObject): JsonObject

    @POST("fcm/test")
    suspend fun testFcmPush(): JsonObject

    // ---- Social ----
    @GET("social/search")
    suspend fun socialSearch(@Query("q") q: String): JsonObject

    @POST("social/friend-request")
    suspend fun sendFriendRequest(@Body body: JsonObject): JsonObject

    @PUT("social/friend-request/{id}")
    suspend fun respondFriendRequest(@Path("id") id: String, @Body body: JsonObject): JsonObject

    @GET("social/friends")
    suspend fun friends(): JsonObject

    @GET("social/requests")
    suspend fun friendRequests(): JsonObject

    @retrofit2.http.DELETE("social/friend/{id}")
    suspend fun removeFriend(@Path("id") id: String): JsonObject

    @POST("social/challenge")
    suspend fun createChallenge(@Body body: JsonObject): JsonObject

    @GET("social/challenges")
    suspend fun challenges(): JsonObject

    @PUT("social/challenge/{id}/progress")
    suspend fun updateChallengeProgress(@Path("id") id: String, @Body body: JsonObject): JsonObject

    @GET("social/leaderboard")
    suspend fun leaderboard(): JsonObject

    @GET("social/partner-workout/{partnerId}")
    suspend fun partnerWorkout(@Path("partnerId") partnerId: String): JsonObject

    @GET("reminders/prefs")
    suspend fun reminderPrefs(): com.nutriai.data.remote.dto.ReminderPrefsEnvelope

    @retrofit2.http.PUT("reminders/prefs")
    suspend fun putReminderPrefs(@Body body: com.nutriai.data.remote.dto.ReminderPrefsDto): com.nutriai.data.remote.dto.ReminderPrefsEnvelope

    @GET("history")
    suspend fun history(@retrofit2.http.Query("days") days: Int): com.nutriai.data.remote.dto.DailyHistory

    @GET("discipline/today")
    suspend fun disciplineToday(
        @retrofit2.http.Query("steps") steps: Int? = null,
        @retrofit2.http.Query("sleepHours") sleepHours: Double? = null,
    ): com.nutriai.data.remote.dto.DisciplineToday

    @POST("habits/{id}/toggle")
    suspend fun toggleHabit(
        @retrofit2.http.Path("id") id: String,
        @Body body: com.nutriai.data.remote.dto.HabitToggleRequest,
    ): com.nutriai.data.remote.dto.DisciplineToday

    @POST("habits")
    suspend fun createHabit(@Body body: com.nutriai.data.remote.dto.HabitCreateRequest): com.nutriai.data.remote.dto.HabitCreateEnvelope

    @retrofit2.http.DELETE("habits/{id}")
    suspend fun deleteHabit(@retrofit2.http.Path("id") id: String): retrofit2.Response<Unit>

    // ---- AI vision ----
    @POST("body/assess-photo")
    suspend fun assessBodyPhoto(@Body body: com.nutriai.data.remote.dto.PhotoRequest): com.nutriai.data.remote.dto.BodyAssessEnvelope

    @POST("foods/photo")
    suspend fun mealPhoto(@Body body: com.nutriai.data.remote.dto.PhotoRequest): com.nutriai.data.remote.dto.MealPhotoResult

    // ---- Recipes ----
    @GET("recipe")
    suspend fun recipe(@Query("food") food: String, @Query("foodId") foodId: String?): com.nutriai.data.remote.dto.RecipeEnvelope

    // ---- Homemade recipe builder ----
    @POST("recipes")
    suspend fun createRecipe(@Body body: com.nutriai.data.remote.dto.CreateRecipeRequest): com.nutriai.data.remote.dto.UserRecipeEnvelope

    @GET("recipes")
    suspend fun userRecipes(): com.nutriai.data.remote.dto.UserRecipesEnvelope

    @retrofit2.http.DELETE("recipes/{id}")
    suspend fun deleteRecipe(@Path("id") id: String)

    @POST("recipes/{id}/log")
    suspend fun logRecipe(@Path("id") id: String, @Body body: com.nutriai.data.remote.dto.LogRecipeRequest)

    // ---- Chat history ----
    @GET("chat/history")
    suspend fun chatHistory(): com.nutriai.data.remote.dto.ChatHistoryEnvelope

    @retrofit2.http.DELETE("chat/history")
    suspend fun clearChatHistory()

    // ---- Saved / recent foods ----
    @POST("foods/saved")
    suspend fun saveFood(@Body body: com.nutriai.data.remote.dto.SavedFoodRequest): com.nutriai.data.remote.dto.SavedFoodEnvelope

    @GET("foods/saved")
    suspend fun savedFoods(): com.nutriai.data.remote.dto.SavedFoodsEnvelope

    @retrofit2.http.DELETE("foods/saved/{id}")
    suspend fun deleteSavedFood(@Path("id") id: String)

    @GET("foods/recent")
    suspend fun recentFoods(): com.nutriai.data.remote.dto.RecentFoodsEnvelope

    @POST("adapt/apply")
    suspend fun applyAdaptation(): com.nutriai.data.remote.dto.AdaptApplyResponse

    @GET("foods")
    suspend fun foods(@Query("q") q: String?): FoodsEnvelope

    @GET("foods/search")
    suspend fun foodsSearch(@Query("q") q: String?): FoodsEnvelope

    @POST("foods/ai-estimate")
    suspend fun aiEstimateFood(@Body body: com.nutriai.data.remote.dto.AiEstimateFoodRequest): com.nutriai.data.remote.dto.FoodEnvelope

    @GET("foods/high-protein")
    suspend fun highProteinFoods(): FoodsEnvelope

    @POST("logs/food")
    suspend fun logFood(@Body body: FoodLogRequest)

    @GET("logs/food")
    suspend fun todayLogs(): com.nutriai.data.remote.dto.FoodLogsEnvelope

    @GET("logs/food")
    suspend fun foodLogs(@Query("date") date: String?): com.nutriai.data.remote.dto.FoodLogsEnvelope

    @retrofit2.http.DELETE("logs/food/{id}")
    suspend fun deleteFoodLog(@Path("id") id: String)

    @POST("logs/water")
    suspend fun logWater(@Body body: WaterLogRequest)

    @retrofit2.http.Streaming
    @GET("reports/weekly.pdf")
    suspend fun weeklyPdf(): okhttp3.ResponseBody

    /** The AI report (eat / drink / exercise + coach read-out) for a week or a month, as a PDF. */
    @retrofit2.http.Streaming
    @GET("reports/report.pdf")
    suspend fun aiReportPdf(@Query("range") range: String): okhttp3.ResponseBody

    @retrofit2.http.Streaming
    @GET("reports/report.html")
    suspend fun aiReportHtml(@Query("range") range: String): okhttp3.ResponseBody

    /** GDPR-style full data export (profile, food/water logs, plans, check-ins) as JSON. */
    @retrofit2.http.Streaming
    @GET("me/export")
    suspend fun exportData(): okhttp3.ResponseBody

    // ---- Check-ins ----
    @POST("checkins")
    suspend fun createCheckin(@Body body: CheckinRequest): CheckinCreatedEnvelope

    @GET("checkins")
    suspend fun checkins(): CheckinsEnvelope

    // ---- Grocery ----
    @GET("grocery")
    suspend fun grocery(): GroceryEnvelope

    // ---- Reports ----
    @GET("reports/weekly.json")
    suspend fun weeklyReport(): ReportEnvelope

    @GET("report/view")
    suspend fun reportHtml(
        @retrofit2.http.Query("range") range: String,
        @retrofit2.http.Query("count") count: Int,
    ): com.nutriai.data.remote.dto.ReportHtmlResponse

    // ---- Gamification ----
    @GET("gamification")
    suspend fun gamification(): GamificationEnvelope

    // ---- Health risk ----
    @GET("risk")
    suspend fun risk(
        @retrofit2.http.Query("sleepHours") sleepHours: Double? = null,
        @retrofit2.http.Query("hydrationPct") hydrationPct: Double? = null,
    ): com.nutriai.data.remote.dto.RiskEnvelope

    // ---- Family ----
    @GET("family")
    suspend fun family(): FamilyEnvelope

    @POST("family")
    suspend fun addFamilyMember(@Body body: FamilyMemberRequest): FamilyMemberCreatedEnvelope

    @GET("family/{id}/calc")
    suspend fun familyCalc(@Path("id") id: String): CalcEnvelope

    // ---- Barcode ----
    @GET("barcode/{code}")
    suspend fun barcode(@Path("code") code: String): BarcodeEnvelope

    // ---- Workout ----
    @GET("exercise-plan")
    suspend fun exercisePlan(@Query("soreness") soreness: Int? = null): com.nutriai.data.remote.dto.WorkoutEnvelope

    @POST("exercise-logs")
    suspend fun logExercise(@Body body: com.nutriai.data.remote.dto.ExerciseLogRequest): com.nutriai.data.remote.dto.ExerciseLogEnvelope

    @GET("exercise-logs")
    suspend fun exerciseLogs(@Query("date") date: String?): com.nutriai.data.remote.dto.ExerciseLogsEnvelope

    @GET("exercise-logs/recent")
    suspend fun recentExerciseLogs(@Query("days") days: Int): com.nutriai.data.remote.dto.ExerciseLogsEnvelope

    @GET("exercise-logs/last")
    suspend fun exerciseLast(): com.nutriai.data.remote.dto.LastPerformanceEnvelope

    @retrofit2.http.DELETE("exercise-logs/{id}")
    suspend fun deleteExerciseLog(@Path("id") id: String)

    @POST("activity/steps")
    suspend fun syncSteps(@Body body: com.nutriai.data.remote.dto.StepsSyncRequest): com.nutriai.data.remote.dto.StepsSyncResponse

    @GET("exercise/strength-trend")
    suspend fun strengthTrend(): com.nutriai.data.remote.dto.StrengthTrendEnvelope

    // ---- Vitals & labs ----
    @POST("vitals")
    suspend fun logVital(@Body body: com.nutriai.data.remote.dto.LogVitalRequest): com.nutriai.data.remote.dto.LogVitalResponse

    @GET("vitals")
    suspend fun vitalSeries(
        @Query("type") type: String,
        @Query("range") range: Int? = null,
    ): com.nutriai.data.remote.dto.VitalSeries

    @GET("vitals/summary")
    suspend fun vitalsSummary(): com.nutriai.data.remote.dto.VitalsSummaryResponse

    // ---- Medications & supplements ----
    @GET("medications")
    suspend fun medications(): com.nutriai.data.remote.dto.MedicationsEnvelope

    @POST("medications")
    suspend fun createMedication(@Body body: com.nutriai.data.remote.dto.MedicationRequest): com.nutriai.data.remote.dto.MedicationEnvelope

    @PUT("medications/{id}")
    suspend fun updateMedication(
        @Path("id") id: String,
        @Body body: com.nutriai.data.remote.dto.MedicationRequest,
    ): com.nutriai.data.remote.dto.MedicationEnvelope

    @retrofit2.http.PATCH("medications/{id}/active")
    suspend fun setMedicationActive(
        @Path("id") id: String,
        @Body body: com.nutriai.data.remote.dto.MedicationActiveRequest,
    ): retrofit2.Response<Unit>

    @retrofit2.http.DELETE("medications/{id}")
    suspend fun deleteMedication(@Path("id") id: String): retrofit2.Response<Unit>

    @POST("medications/{id}/log")
    suspend fun logMedication(@Path("id") id: String): retrofit2.Response<Unit>

    // ---- Progress / body (physique tracking) ----
    @POST("body/metrics")
    suspend fun logBodyMetric(
        @Body body: com.nutriai.data.remote.dto.BodyMetricRequest,
    ): com.nutriai.data.remote.dto.BodyMetricResponse

    @GET("body/metrics")
    suspend fun bodyMetrics(
        @Query("range") range: Int? = null,
    ): com.nutriai.data.remote.dto.BodySeries

    @retrofit2.http.DELETE("body/metrics/{id}")
    suspend fun deleteBodyMetric(@Path("id") id: String): retrofit2.Response<Unit>

    @GET("body/projection")
    suspend fun bodyProjection(): com.nutriai.data.remote.dto.BodyProjection

    @POST("body/photos")
    suspend fun addBodyPhoto(
        @Body body: com.nutriai.data.remote.dto.BodyPhotoRequest,
    ): com.nutriai.data.remote.dto.BodyPhotoEnvelope

    @GET("body/photos")
    suspend fun bodyPhotos(): com.nutriai.data.remote.dto.BodyPhotosEnvelope

    @retrofit2.http.DELETE("body/photos/{id}")
    suspend fun deleteBodyPhoto(@Path("id") id: String): retrofit2.Response<Unit>

    // ---- Mood / stress / sleep check-in ----
    @POST("checkins/mood")
    suspend fun createMoodCheckin(@Body body: com.nutriai.data.remote.dto.MoodCheckinRequest): com.nutriai.data.remote.dto.MoodCheckinEnvelope

    @GET("checkins/mood")
    suspend fun moodCheckins(): com.nutriai.data.remote.dto.MoodSeriesResponse

    // ---- Red-flag safety net ----
    @POST("safety/red-flags")
    suspend fun redFlags(@Body body: com.nutriai.data.remote.dto.RedFlagRequest): com.nutriai.data.remote.dto.RedFlagResponse

    // ---- Health Science ----
    @GET("coach/health-science")
    suspend fun healthConditions(): JsonObject

    @GET("coach/health-science/{conditionId}")
    suspend fun healthCondition(@Path("conditionId") conditionId: String): JsonObject

    @POST("coach/food-check")
    suspend fun foodCheck(@Body body: JsonObject): JsonObject

    @GET("coach/health-enhancements")
    suspend fun healthEnhancements(): JsonObject

    @GET("coach/steamed-foods")
    suspend fun steamedFoods(): List<JsonObject>

    @GET("coach/millets")
    suspend fun millets(): List<JsonObject>

    @GET("coach/protein-sources")
    suspend fun proteinSources(): List<JsonObject>

    @GET("coach/elite-diets")
    suspend fun eliteDiets(): JsonObject

    // ---- Personality (daily task) ----
    @GET("growth/task")
    suspend fun growthTask(): JsonObject

    @GET("growth/story")
    suspend fun growthStory(): JsonObject

    @GET("growth/motivation")
    suspend fun growthMotivation(): JsonObject

    @GET("growth/react")
    suspend fun growthReact(): JsonObject

    @GET("growth/area/{cat}")
    suspend fun growthArea(@Path("cat") cat: String): JsonObject

    // ---- Transformation ----
    @GET("body/transformation")
    suspend fun transformation(): JsonObject

    // ---- Account ----
    @GET("auth/me")
    suspend fun me(): com.nutriai.data.remote.dto.MeResponse

    @retrofit2.http.DELETE("me")
    suspend fun deleteAccount()
}
