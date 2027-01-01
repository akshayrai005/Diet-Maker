package com.nutriai.ui.move

import com.nutriai.ui.components.SpectrumButton
import com.nutriai.ui.theme.SpectrumBrush
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import com.nutriai.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.nutriai.data.AppRepository
import com.nutriai.data.remote.dto.ExerciseItem
import com.nutriai.data.remote.dto.ExerciseLogRequest
import com.nutriai.data.remote.dto.NextSession
import com.nutriai.data.remote.dto.WeeklyWorkout
import com.nutriai.data.remote.dto.WorkoutDay
import com.nutriai.ui.components.EmptyState
import com.nutriai.ui.theme.BrandAmber
import com.nutriai.ui.theme.BrandGreen
import com.nutriai.ui.theme.KaizenBlue
import com.nutriai.ui.theme.KaizenCoral
import com.nutriai.ui.theme.KaizenLavender
import com.nutriai.ui.theme.Radius
import com.nutriai.ui.theme.Spacing
import com.nutriai.ui.theme.kaizenColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

private val Sharp = RoundedCornerShape(14.dp)

/** Accent color for the Move screen — follows the user's chosen accent. */
private val MoveAccent: Color
    @Composable get() = MaterialTheme.colorScheme.primary

/** What the Library tab shows in the Move header: back arrow + body-part chips. The tab publishes it; the header draws it. */
object LibraryNav {
    var category by mutableStateOf<ExerciseCatalog.Category?>(null)   // null = nothing chosen yet (no row shown)
    var sub by mutableStateOf<String?>(null)
    var chips by mutableStateOf<List<ExerciseCatalog.Category>>(emptyList())
    var onPick: (ExerciseCatalog.Category) -> Unit = {}
    var onBack: () -> Unit = {}
}

@Composable
fun MoveScreen(modifier: Modifier = Modifier, initialSection: Int = 0) {
    var section by remember { mutableIntStateOf(initialSection.coerceIn(0, 2)) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val wantBuilder by SessionStore.builderRequest.collectAsStateWithLifecycle()
    val builderGroups by SessionStore.groupsFlow.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { SessionStore.refresh(ctx) }
    // After choosing what to train, land in the Library on that body part (its Upper / Middle / Lower cards).
    // Back steps out one level at a time: Library / Log go back to Today before leaving the Move tab.
    androidx.activity.compose.BackHandler(enabled = section != 0) { section = 0 }
    LaunchedEffect(wantBuilder) {
        if (wantBuilder && builderGroups.isNotEmpty()) {
            section = 1
            SessionStore.builderRequest.value = false
        }
    }

    Column(modifier.fillMaxSize()) {
        // Purple gradient header
        Column(
            Modifier.fillMaxWidth()
                .background(SpectrumBrush)
                .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("🏃 Move", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
            val navCat = LibraryNav.category
            if (section == 1 && navCat != null && navCat != ExerciseCatalog.Category.ALL) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.25f)).clickable { LibraryNav.onBack() }
                            .semantics { contentDescription = "Back" },
                        contentAlignment = Alignment.Center,
                    ) { Text("←", color = Color.White, fontWeight = FontWeight.ExtraBold) }
                    val chips = LibraryNav.chips.ifEmpty { listOf(navCat) }
                    val block: @Composable (ExerciseCatalog.Category, Modifier) -> Unit = { c, m ->
                        val on = c == navCat
                        Box(
                            m.height(38.dp).clip(RoundedCornerShape(10.dp))
                                .background(if (on) Color.White else Color.White.copy(alpha = 0.22f))
                                .clickable { LibraryNav.onPick(c) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "${c.emoji} ${c.label}" + if (on) (LibraryNav.sub?.takeIf { it != ALL_REGIONS }?.let { " · $it" } ?: "") else "",
                                style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1,
                                color = if (on) Color(0xFF3A2A5A) else Color.White,
                            )
                        }
                    }
                    if (chips.size <= 3) chips.forEach { c -> block(c, Modifier.weight(1f)) }
                    else LazyRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(chips) { c -> block(c, Modifier.widthIn(min = 110.dp)) } }
                }
            }
        }

        // Tab bar — same style as Nutrition
        val tabs = listOf("🏋️" to "Today", "📚" to "Library", "📊" to "Log")
        Card(
            Modifier.fillMaxWidth().padding(horizontal = Spacing.screenHorizontal),
            shape = Sharp,
            elevation = CardDefaults.cardElevation(2.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Row(Modifier.fillMaxWidth().padding(Spacing.xs), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                tabs.forEachIndexed { idx, (emoji, label) ->
                    val selected = section == idx
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (selected) Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)))
                                else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                            )
                            .clickable { section = idx }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(emoji, fontSize = 12.sp)
                            Text(
                                label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(Spacing.sm))

        when (section) {
            0 -> ExerciseTab(Modifier.fillMaxSize())
            1 -> ExerciseLibraryTab(Modifier.fillMaxSize())
            else -> MoveLogScreen(Modifier.fillMaxSize())
        }
    }
}

// ---------------------------------------------------------------------------
// ViewModel — unchanged business logic
// ---------------------------------------------------------------------------

/** One entry logged into the current mixed workout session (treadmill + bench press + ..., say). */
data class SessionEntry(val name: String, val detail: String, val kcal: Int)

data class MoveState(
    val loading: Boolean = true,
    val plan: WeeklyWorkout? = null,
    val levelSuggestion: com.nutriai.data.remote.dto.LevelSuggestion? = null,
    val movementStage: com.nutriai.data.remote.dto.MovementStageInfo? = null,
    val splitSuggestion: com.nutriai.data.remote.dto.SplitSuggestion? = null,
    val dietScaling: com.nutriai.data.remote.dto.DietScaling? = null,
    val error: String? = null,
    val toast: String? = null,
    val sessionKcal: Int = 0,
    /** Non-null while a mixed workout session is in progress; shared by every exercise logged until "Complete Workout". */
    val activeSessionId: String? = null,
    val sessionEntries: List<SessionEntry> = emptyList(),
    /** Lower-cased names of exercises actually logged today - drives "planned vs actual" adherence. */
    val todayLoggedNames: Set<String> = emptySet(),
    /** Local date (yyyy-MM-dd) the plan was last loaded for - lets [MoveViewModel.refreshIfNewDay]
     * detect a day boundary crossed while the app sat in the background, instead of silently
     * showing yesterday's "Today" plan until the process is killed and relaunched. */
    val loadedDayKey: String? = null,
)

@HiltViewModel
class MoveViewModel @Inject constructor(private val repository: AppRepository) : ViewModel() {
    private val _state = MutableStateFlow(MoveState())
    val state: StateFlow<MoveState> = _state.asStateFlow()

    init { load() }

    /** True when the saved profile says female (for the anatomy figure); false when unknown. */
    suspend fun isFemale(): Boolean = repository.getProfile().getOrNull()?.sensitive?.sex.equals("female", ignoreCase = true)

    /** Re-fetches the plan only if the local date has moved on since it was last loaded - called
     * on every screen resume so leaving the app open overnight doesn't strand "Today" on
     * yesterday. Cheap no-op the rest of the time (same day = no network call). */
    fun refreshIfNewDay() {
        val today = java.time.LocalDate.now().toString()
        if (_state.value.loadedDayKey != today) load()
    }

    fun load() {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            val r = repository.exercisePlanFull()
            _state.value = if (r.isSuccess) {
                val env = r.getOrNull()
                _state.value.copy(
                    loading = false, plan = env?.plan, levelSuggestion = env?.levelSuggestion,
                    movementStage = env?.movementStage, splitSuggestion = env?.splitSuggestion,
                    dietScaling = env?.dietScaling, error = null,
                    loadedDayKey = java.time.LocalDate.now().toString(),
                )
            } else {
                _state.value.copy(loading = false, error = "Generate a plan first (Diet tab)")
            }
        }
        refreshTodayLogged()
    }

    /** Refreshes what's actually been logged today, for the planned-vs-actual adherence chip. */
    fun refreshTodayLogged() {
        viewModelScope.launch {
            val names = repository.exerciseLogs(null).getOrDefault(emptyList()).map { it.exerciseName.lowercase().trim() }.toSet()
            _state.value = _state.value.copy(todayLoggedNames = names)
        }
    }

    /** Starts a new mixed workout session (treadmill + strength + stretching, all grouped). */
    fun startWorkout() {
        _state.value = _state.value.copy(
            activeSessionId = java.util.UUID.randomUUID().toString(),
            sessionKcal = 0,
            sessionEntries = emptyList(),
        )
    }

    /** Ensures a session is active before logging, so tapping any exercise "just works". */
    private fun ensureSession(): String =
        _state.value.activeSessionId ?: java.util.UUID.randomUUID().toString().also {
            _state.value = _state.value.copy(activeSessionId = it)
        }

    /** Ends the current session; the running total stays visible until the user starts a new one. */
    fun completeWorkout() {
        val n = _state.value.sessionEntries.size
        val kcal = _state.value.sessionKcal
        _state.value = _state.value.copy(
            activeSessionId = null,
            toast = if (n > 0) "Workout complete: $n activit${if (n == 1) "y" else "ies"} · ~$kcal kcal 🔥" else "Workout complete",
        )
    }

    fun logEntry(name: String, focus: String?, weightKg: Double?, reps: Int?, sets: Int?, durationMin: Int?, performedAtDate: String? = null) {
        if (com.nutriai.ui.components.LogFeedback.busy) return
        com.nutriai.ui.components.LogFeedback.start("Saving $name...")
        viewModelScope.launch {
            val sessionId = ensureSession()
            val r = repository.logExercise(
                ExerciseLogRequest(
                    exerciseName = name, focus = focus, weightKg = weightKg, reps = reps, sets = sets,
                    durationMin = durationMin, sessionId = sessionId, performedAt = performedAtIso(performedAtDate),
                ),
            )
            com.nutriai.ui.components.LogFeedback.done(r.isSuccess, "Logged")
            if (r.isSuccess) {
                val kcal = r.getOrNull()?.kcal ?: 0
                val env = repository.exercisePlanFull().getOrNull()
                val detail = listOfNotNull(
                    weightKg?.let { "${trimKg(it)}kg" },
                    reps?.let { "${it} reps" },
                    durationMin?.let { "${it} min" },
                ).joinToString(" · ")
                _state.value = _state.value.copy(
                    plan = env?.plan ?: _state.value.plan,
                    levelSuggestion = env?.levelSuggestion ?: _state.value.levelSuggestion,
                    toast = "Logged $name - ~$kcal kcal 🔥",
                    sessionKcal = _state.value.sessionKcal + kcal,
                    sessionEntries = _state.value.sessionEntries + SessionEntry(name, detail, kcal),
                )
                refreshTodayLogged()
            } else {
                _state.value = _state.value.copy(toast = "Couldn't log - try again")
            }
        }
    }

    fun logSets(name: String, focus: String?, sets: List<LoggedSet>, performedAtDate: String? = null) {
        if (sets.isEmpty() || com.nutriai.ui.components.LogFeedback.busy) return // a second tap while saving must not save again
        com.nutriai.ui.components.LogFeedback.start("Saving $name...")
        viewModelScope.launch {
            val sessionId = ensureSession()
            var kcal = 0
            var ok = 0
            sets.forEach { s ->
                val r = repository.logExercise(
                    ExerciseLogRequest(
                        exerciseName = name,
                        focus = focus,
                        weightKg = s.weightKg,
                        reps = s.reps,
                        rir = s.rir,
                        sets = if (s.reps != null) 1 else null,
                        durationMin = s.durationMin,
                        notes = s.note,
                        sessionId = sessionId,
                        performedAt = performedAtIso(performedAtDate),
                        speedKmh = s.speedKmh,
                        inclinePct = s.inclinePct,
                        distanceKm = s.distanceKm,
                    ),
                )
                if (r.isSuccess) { ok++; kcal += r.getOrNull()?.kcal ?: 0 }
            }
            com.nutriai.ui.components.LogFeedback.done(ok > 0, "Logged") // tick immediately; the plan refresh below happens behind it
            val env = repository.exercisePlanFull().getOrNull()
            val detail = listOfNotNull(
                if (ok > 0) "$ok set${if (ok == 1) "" else "s"}" else null,
                sets.firstOrNull()?.durationMin?.let { "${it} min" },
            ).joinToString(" · ")
            _state.value = _state.value.copy(
                plan = env?.plan ?: _state.value.plan,
                levelSuggestion = env?.levelSuggestion ?: _state.value.levelSuggestion,
                toast = if (ok > 0) "Logged $name · $ok set${if (ok == 1) "" else "s"} · ~$kcal kcal 🔥" else "Couldn't log - try again",
                sessionKcal = _state.value.sessionKcal + kcal,
                sessionEntries = if (ok > 0) _state.value.sessionEntries + SessionEntry(name, detail, kcal) else _state.value.sessionEntries,
            )
            if (ok > 0) refreshTodayLogged()
        }
    }

    fun clearToast() { _state.value = _state.value.copy(toast = null) }
}

internal fun estimateMinutes(reps: String, fallback: Int): Int {
    val s = reps.lowercase()
    Regex("""(\d+)\s*[×x]\s*(\d+)\s*s""").find(s)?.let {
        val (k, sec) = it.destructured
        return maxOf(1, Math.round(k.toInt() * sec.toInt() / 60.0).toInt())
    }
    Regex("""(\d+)\s*s\b""").find(s)?.let { return maxOf(1, Math.round(it.groupValues[1].toInt() / 60.0).toInt()) }
    Regex("""(\d+)\s*-\s*(\d+)\s*min""").find(s)?.let { return it.groupValues[2].toInt() }
    Regex("""(\d+)\s*min""").find(s)?.let { return it.groupValues[1].toInt() }
    return fallback
}

// ---------------------------------------------------------------------------
// Exercise tab
// ---------------------------------------------------------------------------

@Composable
private fun ExerciseTab(modifier: Modifier = Modifier, viewModel: MoveViewModel = hiltViewModel(), planVm: com.nutriai.ui.plan.PlanViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Catches the case where the app sat open/backgrounded across midnight - without this,
    // "Today" silently keeps showing whatever day it was when the ViewModel first loaded, since
    // a still-alive process never re-triggers init{}. Cheap: no-op unless the date actually moved.
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        viewModel.refreshIfNewDay()
        viewModel.refreshTodayLogged() // ticks reflect deletes made on the Log tab too
        onPauseOrDispose {}
    }
    val plan = state.plan
    // Prefix match, not equality: a period day relabels to "Today · Period" (still today).
    val today = plan?.days?.firstOrNull { it.label?.startsWith("Today") == true } ?: plan?.days?.firstOrNull { !it.rest }
    var selectedIdx by remember(plan) { mutableStateOf<Int?>(null) }
    val shownDay = selectedIdx?.let { i -> plan?.days?.getOrNull(i) } ?: today
    // Tomorrow is auto-assigned from the same server plan; the trainer's own picks still win when there are any.
    val tomorrowDay = plan?.days?.firstOrNull { it.label?.startsWith("Tomorrow") == true }

    var logTarget by remember { mutableStateOf<ExerciseItem?>(null) }
    var swapTarget by remember { mutableStateOf<ExerciseItem?>(null) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val todayPicks by SessionStore.picksFlow.collectAsStateWithLifecycle()
    val tomorrowPicks by SessionStore.tomorrowFlow.collectAsStateWithLifecycle()
    val sessionGroups by SessionStore.groupsFlow.collectAsStateWithLifecycle()
    var showTomorrow by remember { mutableStateOf(false) }
    // What the page is showing: today's session (log it) or tomorrow's plan (add / remove only).
    val sessionPicks = if (showTomorrow) tomorrowPicks else todayPicks
    val sessionDay = if (showTomorrow) tomorrowDay else shownDay
    var showPicker by remember { mutableStateOf(false) }
    val focusVm: FocusViewModel = hiltViewModel()
    val focusReport by focusVm.report.collectAsStateWithLifecycle()
    if (showPicker) {
        GroupPickerDialog(
            report = focusReport, initial = sessionGroups.toSet(), title = "🎯 What are you training?",
            onDismiss = { showPicker = false },
            onConfirm = { g ->
                SessionStore.saveGroups(ctx, g)
                SessionStore.libraryCat.value = g.firstOrNull()?.cats?.firstOrNull()
                SessionStore.builderRequest.value = true
                showPicker = false
            },
        )
    }

    logTarget?.let { ex ->
        LogExerciseDialog(
            exercise = ex,
            onDismiss = { logTarget = null },
            onConfirm = { sets ->
                // Logs against the day actually selected in the week strip (e.g. tapping back to
                // Thursday to record a workout done that day), not always "right now" - previously
                // every log silently got today's real timestamp regardless of which day was shown,
                // corrupting history for anyone training on a different day than the plan expected.
                viewModel.logSets(ex.name, shownDay?.focus, sets, performedAtDate = shownDay?.date)
                logTarget = null
            },
            onPlanTomorrow = { name ->
                planVm.addExerciseToDate(java.time.LocalDate.now().plusDays(1).toString(), name, ex.muscleGroup)
            },
        )
    }

    swapTarget?.let { ex ->
        SwapExerciseDialog(exercise = ex, onDismiss = { swapTarget = null })
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize().padding(horizontal = Spacing.screenHorizontal),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        contentPadding = PaddingValues(vertical = Spacing.md),
    ) {
        // Toast
        state.toast?.let { msg ->
            item(span = { GridItemSpan(2) }) {
                Card(
                    Modifier.fillMaxWidth(),
                    shape = Sharp,
                    colors = CardDefaults.cardColors(containerColor = BrandGreen.copy(alpha = 0.1f).compositeOver(MaterialTheme.colorScheme.surface)),
                ) {
                    Text(msg, Modifier.padding(Spacing.sm), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = BrandGreen)
                }
                LaunchedEffect(msg) { kotlinx.coroutines.delay(2500); viewModel.clearToast() }
            }
        }

        // Diet-exercise link: show how your food intake is shaping today's workout.
        state.dietScaling?.takeIf { it.fuelStatus != "on_track" || it.proteinStatus == "low" }?.let { ds ->
            item(span = { GridItemSpan(2) }) {
                val (bg, icon) = when (ds.fuelStatus) {
                    "underfueled" -> Pair(KaizenCoral.copy(alpha = 0.1f), "⚠️")
                    "low" -> Pair(com.nutriai.ui.theme.BrandAmber.copy(alpha = 0.1f), "🔋")
                    "surplus" -> Pair(BrandGreen.copy(alpha = 0.1f), "💪")
                    else -> Pair(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f), "📊")
                }
                Card(
                    Modifier.fillMaxWidth(), shape = Sharp,
                    colors = CardDefaults.cardColors(containerColor = bg),
                ) {
                    Column(Modifier.padding(Spacing.md)) {
                        Text("$icon Diet → Training Link", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.height(4.dp))
                        Text(ds.recommendation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (ds.volumeFactor != 1.0) {
                            Spacer(Modifier.height(4.dp))
                            val pct = ((ds.volumeFactor - 1.0) * 100).toInt()
                            val label = if (pct > 0) "Volume +$pct%" else "Volume $pct%"
                            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                                color = if (pct > 0) BrandGreen else KaizenCoral)
                        }
                    }
                }
            }
        }

        // Mixed workout session — one session can hold treadmill + strength + stretching, etc.
        if (state.activeSessionId != null || state.sessionEntries.isNotEmpty()) {
            item(span = { GridItemSpan(2) }) {
                Card(
                    Modifier.fillMaxWidth(),
                    shape = Sharp,
                    elevation = CardDefaults.cardElevation(2.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(Modifier.padding(Spacing.md)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                Text("🔥", fontSize = 20.sp)
                                Column {
                                    Text(
                                        if (state.activeSessionId != null) "Workout in progress" else "Last workout",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text("~${state.sessionKcal} kcal · ${state.sessionEntries.size} activit${if (state.sessionEntries.size == 1) "y" else "ies"}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = KaizenCoral)
                                }
                            }
                            if (state.activeSessionId != null) {
                                SpectrumButton(
                                    onClick = { viewModel.completeWorkout() },
                                    shape = Sharp,
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                ) { Text("Complete", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
                            }
                        }
                        if (state.sessionEntries.isNotEmpty()) {
                            Spacer(Modifier.height(Spacing.sm))
                            state.sessionEntries.forEachIndexed { i, e ->
                                if (i > 0) HorizontalDivider(Modifier.padding(vertical = 2.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
                                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text("${i + 1}. ${e.name}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                        if (e.detail.isNotBlank()) {
                                            Text(e.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                                        }
                                    }
                                    Text("${e.kcal} kcal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Today | Tomorrow: the trainer can plan tomorrow's exercises here (or with "+ Tomorrow" in the Library).
        item(span = { GridItemSpan(2) }) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                listOf("Today" to false, "Tomorrow" to true).forEach { (label, isTomorrow) ->
                    val on = showTomorrow == isTomorrow
                    val count = when {
                        isTomorrow -> if (tomorrowPicks.isNotEmpty()) tomorrowPicks.size else tomorrowDay?.let {
                            it.warmup.orEmpty().size + it.exercises.orEmpty().size + it.core.orEmpty().size +
                                (if (it.cardio != null) 1 else 0) + it.cooldown.orEmpty().size
                        } ?: 0
                        todayPicks.isNotEmpty() -> todayPicks.size
                        else -> shownDay?.let {
                            it.warmup.orEmpty().size + it.exercises.orEmpty().size + it.core.orEmpty().size +
                                (if (it.cardio != null) 1 else 0) + it.cooldown.orEmpty().size
                        } ?: 0
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (on) SpectrumBrush else androidx.compose.ui.graphics.SolidColor(Color.White))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                            .clickable { showTomorrow = isTomorrow }
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(label, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleSmall, color = if (on) Color.White else Color(0xFF1B1F23))
                        Text("$count exercise${if (count == 1) "" else "s"}", style = MaterialTheme.typography.labelSmall, color = if (on) Color.White.copy(alpha = 0.9f) else Color(0xFF6B7280))
                    }
                }
            }
        }
        item(span = { GridItemSpan(2) }) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (showTomorrow) "📅 Tomorrow's plan" else "🎯 Your session today", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (sessionPicks.isNotEmpty()) {
                        Text(
                            "Clear",
                            Modifier.clip(RoundedCornerShape(50)).border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50)).clickable { SessionStore.clearPicks(ctx, tomorrow = showTomorrow) }.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        "＋ Add",
                        Modifier.clip(RoundedCornerShape(50)).background(SpectrumBrush).clickable { showPicker = true }.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color.White,
                    )
                }
            }
        }
        // Auto-fill from server plan when user hasn't manually picked exercises yet.
        val manualPicked = sessionPicks.mapNotNull { n -> ExerciseCatalog.entries.firstOrNull { it.item.name == n }?.item }
        val warmupExercises = if (manualPicked.isEmpty()) sessionDay?.warmup.orEmpty() else emptyList()
        val cooldownExercises = if (manualPicked.isEmpty()) sessionDay?.cooldown.orEmpty() else emptyList()
        val cardioExercise = if (manualPicked.isEmpty()) sessionDay?.cardio else null
        val autoPlan = if (manualPicked.isEmpty()) {
            val todayExercises = sessionDay?.exercises.orEmpty()
            val coreExercises = sessionDay?.core.orEmpty()
            val allExercises = todayExercises + coreExercises + listOfNotNull(cardioExercise)
            allExercises.ifEmpty { null }
        } else null
        val isAutoFilled = autoPlan != null
        val picked = if (isAutoFilled) autoPlan!! else manualPicked

        // Auto-fill banner
        if (isAutoFilled && picked.isNotEmpty()) {
            item(span = { GridItemSpan(2) }) {
                Card(
                    Modifier.fillMaxWidth(), shape = Sharp,
                    colors = CardDefaults.cardColors(containerColor = KaizenBlue.copy(alpha = 0.08f).compositeOver(MaterialTheme.colorScheme.surface)),
                    elevation = CardDefaults.cardElevation(3.dp),
                ) {
                    Row(Modifier.padding(Spacing.sm), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("🤖", fontSize = 18.sp)
                        Column(Modifier.weight(1f)) {
                            Text("AI-assigned · ${sessionDay?.focus ?: if (showTomorrow) "Tomorrow" else "Today"}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
                            Text(if (showTomorrow) "Planned for tomorrow. Add your own with ＋ Add and these make way for them." else "Tap any exercise to log it, or 🔄 to swap", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // ---- WARM-UP SECTION ----
        if (warmupExercises.isNotEmpty()) {
            item(span = { GridItemSpan(2) }) {
                Card(
                    Modifier.fillMaxWidth(), shape = Sharp,
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
                    elevation = CardDefaults.cardElevation(3.dp),
                ) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text("🔥 Warm-Up (${warmupExercises.size} exercises)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = Color(0xFFE65100))
                        Text("Light movements to prepare your muscles", style = MaterialTheme.typography.labelSmall, color = Color(0xFFBF360C))
                    }
                }
            }
            items(warmupExercises.size) { i ->
                ExerciseGridCard(ex = warmupExercises[i], onClick = { if (!showTomorrow) logTarget = warmupExercises[i] }, done = warmupExercises[i].name.lowercase().trim() in state.todayLoggedNames)
            }
        }

        // ---- MAIN WORKOUT SECTION ----
        if (isAutoFilled && picked.isNotEmpty()) {
            item(span = { GridItemSpan(2) }) {
                Card(
                    Modifier.fillMaxWidth(), shape = Sharp,
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8EAF6)),
                    elevation = CardDefaults.cardElevation(3.dp),
                ) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text("💪 Main Workout (${picked.size} exercises)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = Color(0xFF283593))
                        Text("Heavy compound & isolation lifts", style = MaterialTheme.typography.labelSmall, color = Color(0xFF3949AB))
                    }
                }
            }
        }

        val slotCount = if (isAutoFilled) picked.size else maxOf(4, picked.size)
        items(slotCount) { i ->
            val ex = picked.getOrNull(i)
            if (ex != null) {
                if (showTomorrow && isAutoFilled) {
                    // Auto-assigned tomorrow: view only. Logging is for today's session.
                    ExerciseGridCard(ex = ex, onClick = {})
                } else if (showTomorrow) {
                    ExerciseGridCard(ex = ex, onClick = { logTarget = ex }, onRemove = { SessionStore.removePick(ctx, ex.name, tomorrow = true) }, onSwap = { swapTarget = ex })
                } else {
                    ExerciseGridCard(ex = ex, onClick = { logTarget = ex }, done = ex.name.lowercase().trim() in state.todayLoggedNames, onSwap = { swapTarget = ex })
                }
            } else {
                Box(
                    Modifier.fillMaxWidth().height(262.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .clickable { showPicker = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("＋", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                        Text("Add exercise", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        // ---- COOL-DOWN SECTION ----
        if (cooldownExercises.isNotEmpty()) {
            item(span = { GridItemSpan(2) }) {
                Card(
                    Modifier.fillMaxWidth(), shape = Sharp,
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE0F7FA)),
                    elevation = CardDefaults.cardElevation(3.dp),
                ) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text("🧊 Cool-Down (${cooldownExercises.size} exercises)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = Color(0xFF00695C))
                        Text("Stretches to aid recovery", style = MaterialTheme.typography.labelSmall, color = Color(0xFF00897B))
                    }
                }
            }
            items(cooldownExercises.size) { i ->
                ExerciseGridCard(ex = cooldownExercises[i], onClick = { if (!showTomorrow) logTarget = cooldownExercises[i] }, done = cooldownExercises[i].name.lowercase().trim() in state.todayLoggedNames)
            }
        }
    }
}

@Composable
private fun SwapExerciseDialog(exercise: ExerciseItem, onDismiss: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val subs = exercise.substitutions.ifEmpty {
        ExerciseCatalog.search("", muscleGroupToCategory(exercise.muscleGroup), ExerciseCatalog.EquipmentFilter.ANY)
            .filter { it.name != exercise.name }.take(3).map { it.name }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(16.dp),
        title = { Text("🔄 Can't do ${exercise.name}?", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Pick an alternative — same muscle group, same impact", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                subs.forEach { sub ->
                    val catalogEntry = ExerciseCatalog.entries.firstOrNull { it.item.name.equals(sub, ignoreCase = true) }
                    Row(
                        Modifier.fillMaxWidth()
                            .clip(Sharp)
                            .background(KaizenLavender.copy(alpha = 0.08f))
                            .clickable {
                                SessionStore.removePick(ctx, exercise.name, tomorrow = false)
                                SessionStore.addPicks(ctx, listOf(sub), tomorrow = false)
                                onDismiss()
                            }
                            .padding(Spacing.sm)
                            .semantics { contentDescription = "Replace with: $sub" },
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ExerciseDemo(name = sub, muscleGroup = exercise.muscleGroup, sizeDp = 30)
                        Column(Modifier.weight(1f)) {
                            Text(sub, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            val mg = catalogEntry?.item?.muscleGroup ?: exercise.muscleGroup ?: ""
                            Text("${mg.replaceFirstChar { it.uppercase() }} · ${exercise.sets}×${exercise.reps}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("＋", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
                    }
                }
                if (subs.isEmpty()) {
                    Text("No alternatives found for this muscle group", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

private fun muscleGroupToCategory(mg: String?): ExerciseCatalog.Category {
    if (mg == null) return ExerciseCatalog.Category.ALL
    return when (mg.lowercase()) {
        "chest" -> ExerciseCatalog.Category.CHEST
        "back", "lats" -> ExerciseCatalog.Category.BACK
        "shoulders", "delts" -> ExerciseCatalog.Category.SHOULDERS
        "arms", "biceps", "triceps" -> ExerciseCatalog.Category.ARMS
        "legs", "quads", "hamstrings", "glutes", "calves" -> ExerciseCatalog.Category.LEGS
        "core", "abs" -> ExerciseCatalog.Category.CORE
        else -> ExerciseCatalog.Category.ALL
    }
}

@Composable
private fun ExerciseLibraryTab(modifier: Modifier = Modifier, viewModel: MoveViewModel = hiltViewModel(), planVm: com.nutriai.ui.plan.PlanViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ExerciseCatalog.Category.ALL) }
    var equipment by remember { mutableStateOf(ExerciseCatalog.EquipmentFilter.ANY) }
    // Which small tool is open under the top row: "search", "equip" or none.
    var tool by remember { mutableStateOf<String?>(null) }
    // Region inside the chosen body part (Chest -> Upper / Middle / Lower ...); reset whenever the body part changes.
    var sub by remember(category) { mutableStateOf<String?>(null) }
    var logTarget by remember { mutableStateOf<ExerciseItem?>(null) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val requestedCat by SessionStore.libraryCat.collectAsStateWithLifecycle()
    val sessionGroups by SessionStore.groupsFlow.collectAsStateWithLifecycle()
    val sessionPicks by SessionStore.picksFlow.collectAsStateWithLifecycle()
    val tomorrowPicks by SessionStore.tomorrowFlow.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { SessionStore.refresh(ctx) }
    LaunchedEffect(requestedCat) {
        requestedCat?.let { category = it; sub = null; query = ""; SessionStore.libraryCat.value = null }
    }
    // Publish this tab's position to the Move header (which draws the back arrow + body-part chips) and take its taps.
    val chosenForHeader = remember(sessionGroups) { sessionGroups.flatMap { it.cats } }
    SideEffect {
        LibraryNav.category = category
        LibraryNav.sub = sub
        LibraryNav.chips = (chosenForHeader + category).filter { it != ExerciseCatalog.Category.ALL }.distinct()
        LibraryNav.onPick = { c -> category = c; sub = null; query = "" }
        LibraryNav.onBack = {
            if (SubParts.forCategory(category).isNotEmpty() && sub != null) { sub = null; query = "" } else { category = ExerciseCatalog.Category.ALL; query = "" }
        }
    }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { LibraryNav.category = null } }
    // Female users get the female anatomy figure in the muscle picker.
    var female by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) { female = viewModel.isFemale() }
    val results = remember(query, category, equipment, sub) {
        ExerciseCatalog.search(query, category, equipment).let { list -> if (sub == null || sub == ALL_REGIONS) list else list.filter { SubParts.classify(category, it.name) == sub } }
    }
    // Back inside the Library: search text -> region -> body part -> the muscle picker (only then does Back leave the Library).
    androidx.activity.compose.BackHandler(enabled = query.isNotEmpty() || sub != null || category != ExerciseCatalog.Category.ALL) {
        when {
            query.isNotEmpty() -> query = ""
            sub != null -> sub = null
            else -> category = ExerciseCatalog.Category.ALL
        }
    }
    val typed = query.trim()
    val hasExactName = results.any { it.name.equals(typed, ignoreCase = true) }

    logTarget?.let { ex ->
        LogExerciseDialog(
            exercise = ex,
            onDismiss = { logTarget = null },
            onConfirm = { sets ->
                viewModel.logSets(ex.name, null, sets)
                logTarget = null
            },
            onPlanTomorrow = { name ->
                planVm.addExerciseToDate(java.time.LocalDate.now().plusDays(1).toString(), name, ex.muscleGroup)
            },
        )
    }

    Column(modifier.fillMaxSize().padding(horizontal = Spacing.screenHorizontal), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        // (The back arrow and body-part chips live in the Move header at the top of the page.)
        if (category == ExerciseCatalog.Category.ALL) {
            // Search everything from the first screen: type a name, get exercises you can log straight away.
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("🔍 Search any exercise to log...", style = MaterialTheme.typography.bodySmall) },
                trailingIcon = { if (query.isNotEmpty()) Text("✕", modifier = Modifier.clickable { query = "" }.padding(12.dp), style = MaterialTheme.typography.titleSmall) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = Sharp,
                textStyle = MaterialTheme.typography.bodyMedium,
            )
            if (query.isBlank()) {
                // Step 1: the body pictures. Nothing loads until a muscle is chosen.
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    MuscleAtlas(selected = category, onSelect = { category = it; query = "" }, female = female)
                }
                return@Column
            }
        }
        val regionCount = remember(category) { SubParts.forCategory(category).size }
        if (regionCount > 0 && sub == null && query.isBlank()) {
            // Step 2: pick a region of the body part (cards, like the muscle picker).
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                SubPartTiles(category = category, onPick = { sub = it })
            }
            return@Column
        }
        // Step 3: the chosen part, with search, equipment and its exercises.
        if (category != ExerciseCatalog.Category.ALL) {
            // One row, two small tabs: tap Search to type, tap Equipment to filter. Only the chosen one opens (in the list below).
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("🔍 Search" to "search", "🎒 Equipment" to "equip").forEach { (label, key) ->
                    val open = tool == key || (key == "search" && query.isNotBlank())
                    val tag = if (key == "equip" && equipment != ExerciseCatalog.EquipmentFilter.ANY) " · ${equipment.label}" else ""
                    Box(
                        Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(10.dp))
                            .then(if (open) Modifier.background(SpectrumBrush) else Modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)))
                            .clickable { tool = if (tool == key) null else key },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(label + tag, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1,
                            color = if (open) Color.White else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        } else {
            // Searching from the first screen: a header card too, so the way back is always the same.
            LibraryHeader(title = "🔍 Results for \"${query.trim()}\"", onBack = { query = "" })
        }
        // a new list (other part, region or search text) always starts at the top
        val gridState = remember(category, sub, query) { androidx.compose.foundation.lazy.grid.LazyGridState() }
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            modifier = Modifier.fillMaxSize(),
        ) {
            // Search and equipment scroll away with the list, so the exercises get the whole screen.
            if (category != ExerciseCatalog.Category.ALL && (tool == "search" || query.isNotBlank())) {
                item(span = { GridItemSpan(2) }) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("🔍 Search in ${category.label.lowercase()}...", style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = Sharp,
                        textStyle = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            if (tool == "equip") item(span = { GridItemSpan(2) }) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("🎒 Equipment today", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ExerciseCatalog.equipmentFilters) { eq ->
                            FilterChip(
                                selected = equipment == eq,
                                onClick = { equipment = eq },
                                label = { Text("${eq.emoji} ${eq.label}", style = MaterialTheme.typography.labelSmall, fontWeight = if (equipment == eq) FontWeight.Bold else FontWeight.Normal) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrandAmber,
                                    selectedLabelColor = Color.White,
                                    containerColor = BrandAmber.copy(alpha = 0.08f),
                                    labelColor = BrandAmber,
                                ),
                            )
                        }
                    }
                }
            }
            if (typed.isNotEmpty() && !hasExactName) {
                item {
                    ExerciseGridCard(
                        ex = ExerciseCatalog.custom(typed),
                        labelOverride = "➕ Log \"$typed\"",
                        onClick = { logTarget = ExerciseCatalog.custom(typed) },
                    )
                }
            }
            gridItems(results) { ex ->
                ExerciseGridCard(
                    ex = ex,
                    onClick = { logTarget = ex },
                    inSession = ex.name in sessionPicks,
                    onToggleSession = { if (ex.name in sessionPicks) SessionStore.removePick(ctx, ex.name) else SessionStore.addPicks(ctx, listOf(ex.name)) },
                    inTomorrow = ex.name in tomorrowPicks,
                    onToggleTomorrow = { if (ex.name in tomorrowPicks) SessionStore.removePick(ctx, ex.name, tomorrow = true) else SessionStore.addPicks(ctx, listOf(ex.name), tomorrow = true) },
                )
            }
            if (results.isEmpty() && typed.isNotEmpty()) {
                item(span = { GridItemSpan(2) }) {
                    EmptyState(title = "No match - tap above to log it anyway", emoji = "🤷")
                }
            }
        }
    }
}

/**
 * Renders a list of exercises as 2-column grid cards. When the count is odd, the LAST card spans
 * both columns instead of leaving an empty cell beside it - a lone trailing card in a half-width
 * slot with blank space next to it reads as a layout bug.
 */
private fun androidx.compose.foundation.lazy.grid.LazyGridScope.exerciseCards(
    list: List<ExerciseItem>,
    onLog: (ExerciseItem) -> Unit,
    onSwap: ((ExerciseItem) -> Unit)? = null,
    doneNames: Set<String> = emptySet(),
) {
    items(
        count = list.size,
        span = { i -> if (i == list.size - 1 && list.size % 2 == 1) GridItemSpan(2) else GridItemSpan(1) },
    ) { i ->
        val ex = list[i]
        ExerciseGridCard(
            ex = ex,
            onClick = { onLog(ex) },
            onSwap = if (onSwap != null && ex.substitutions.isNotEmpty()) ({ onSwap(ex) }) else null,
            done = ex.name.lowercase().trim() in doneNames,
        )
    }
}

@Composable
private fun ExerciseGridCard(
    ex: ExerciseItem,
    onClick: () -> Unit,
    labelOverride: String? = null,
    onSwap: (() -> Unit)? = null,
    done: Boolean = false,
    inSession: Boolean = false,
    onToggleSession: (() -> Unit)? = null,
    inTomorrow: Boolean = false,
    onToggleTomorrow: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
) {
    var showInfo by remember { mutableStateOf(false) }
    val mainMuscle = remember(ex.name, ex.muscleGroup) {
        ex.muscleGroup?.takeIf { it.isNotBlank() } ?: muscleGroupOf(ex.name).let { if (it == MuscleGroup.GENERIC) "Full body" else it.label() }
    }
    val alsoMuscles = remember(ex.name, ex.muscleGroup, ex.secondaryMuscles) {
        ex.secondaryMuscles.ifEmpty { ExerciseMetaDb.forName(ex.name)?.secondary.orEmpty().ifEmpty { ExerciseGuide.secondaryFor(ex.name, ex.muscleGroup) } }
    }
    if (showInfo && ex.info != null) ExerciseInfoDialog(ex) { showInfo = false }
    Card(
        Modifier.fillMaxWidth().height(262.dp).clickable(onClick = onClick),
        // Same look as the muscle picker tiles: white card, rounded, a clear outline.
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(if (done) 2.dp else 1.dp, if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Box(Modifier.fillMaxSize()) {
            // Done tick (theme colour) once the exercise has been logged today.
            if (done) {
                Box(
                    Modifier.align(Alignment.TopStart).padding(6.dp).size(22.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) { Icon(androidx.compose.material.icons.Icons.Filled.Check, contentDescription = "Logged", tint = Color.White, modifier = Modifier.size(15.dp)) }
            }
            Column(
                Modifier.fillMaxSize().padding(Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ExerciseDemo(name = ex.name, muscleGroup = ex.muscleGroup, sizeDp = 100, modifier = Modifier.align(Alignment.CenterHorizontally))
                Text(labelOverride ?: ex.name, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, minLines = 2, maxLines = 2, modifier = Modifier.padding(end = 20.dp))
                Text(mainMuscle.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                // Always one line (blank when none) so every card is the same height.
                Text(if (alsoMuscles.isNotEmpty()) "Also: " + alsoMuscles.take(3).joinToString(", ") { it.replace('-', ' ') } else " ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, maxLines = 1)
                ProgressionChip(ex.nextSession)
                Spacer(Modifier.weight(1f))
                // Buttons in a tidy grid: every button is 30 dp tall with the same corners.
                //   row 1:  [ + Log (wide) ] [ i ] [ swap ]        row 2:  [ + Today ] [ + Tomorrow ]  (equal halves)
                val btnH = 30.dp
                val btnShape = RoundedCornerShape(8.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    if (onRemove != null) {
                        Box(
                            Modifier.weight(1f).height(btnH).clip(btnShape).border(1.dp, MaterialTheme.colorScheme.outline, btnShape).clickable(onClick = onRemove),
                            contentAlignment = Alignment.Center,
                        ) { Text("✕ Remove", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
                    } else {
                        Box(
                            Modifier.weight(1f).height(btnH).clip(btnShape).background(SpectrumBrush).clickable(onClick = onClick),
                            contentAlignment = Alignment.Center,
                        ) { Text("+ Log", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color.White) }
                    }
                    if (ex.info != null) {
                        Box(
                            Modifier.size(btnH).clip(btnShape).border(1.dp, MaterialTheme.colorScheme.outline, btnShape).clickable { showInfo = true }
                                .semantics { contentDescription = "Form guide for ${ex.name}" },
                            contentAlignment = Alignment.Center,
                        ) { Text("ℹ️", style = MaterialTheme.typography.labelMedium) }
                    }
                    if (onSwap != null) {
                        Box(
                            Modifier.size(btnH).clip(btnShape).border(1.dp, MaterialTheme.colorScheme.outline, btnShape).clickable(onClick = onSwap)
                                .semantics { contentDescription = "Swap ${ex.name} for an alternative" },
                            contentAlignment = Alignment.Center,
                        ) { Text("🔄", style = MaterialTheme.typography.labelMedium) }
                    }
                }
                if (onToggleSession != null || onToggleTomorrow != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        if (onToggleSession != null) {
                            Box(
                                Modifier.weight(1f).height(btnH).clip(btnShape)
                                    .then(if (inSession) Modifier.background(MaterialTheme.colorScheme.primary) else Modifier.border(1.dp, MaterialTheme.colorScheme.primary, btnShape))
                                    .clickable(onClick = onToggleSession),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    if (inSession) "✓ Today" else "+ Today",
                                    style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1,
                                    color = if (inSession) Color.White else MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        if (onToggleTomorrow != null) {
                            Box(
                                Modifier.weight(1f).height(btnH).clip(btnShape)
                                    .then(if (inTomorrow) Modifier.background(SpectrumBrush) else Modifier.border(1.dp, MaterialTheme.colorScheme.primary, btnShape))
                                    .clickable(onClick = onToggleTomorrow),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    if (inTomorrow) "✓ Tomorrow" else "+ Tomorrow",
                                    style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1,
                                    color = if (inTomorrow) Color.White else MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseInfoDialog(ex: ExerciseItem, onDismiss: () -> Unit) {
    val info = ex.info ?: return
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(16.dp),
        title = { Text(ex.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    listOfNotNull(
                        info.pattern.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() },
                        info.difficulty.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() },
                        info.secondary.takeIf { it.isNotEmpty() }?.let { "Also works: " + it.joinToString(", ") },
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ex.cue?.takeIf { it.isNotBlank() }?.let { GuideSection("Key cue", it) }
                GuideSection("Setup", info.setup)
                if (info.mistakes.isNotEmpty()) GuideSection("Common mistakes", info.mistakes.joinToString("\n") { "• $it" })
                GuideSection("Safety", info.safety)
                info.regression?.let { GuideSection("Too hard? Try", it) }
                info.progression?.let { GuideSection("Ready for more?", it) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun GuideSection(title: String, body: String) {
    if (body.isBlank()) return
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Text(body, style = MaterialTheme.typography.bodySmall)
    }
}

/**
 * Surfaces the server's progressive-overload recommendation (already computed in
 * [com.nutriai.data.remote.dto.NextSession], previously only used to silently prefill the log
 * dialog's defaults) directly on the card, so the user actually sees "try 62.5kg × 9" or "deload
 * week" before tapping in - this is the concrete progression signal, not just another exercise.
 * Renders nothing when there's no logged history yet for this exercise.
 */
@Composable
private fun ProgressionChip(nextSession: NextSession?) {
    if (nextSession == null) return
    val label = when {
        nextSession.deload -> "🔄 Deload: ease off this week"
        nextSession.suggestedWeightKg != null -> "🎯 Try ${trimKg(nextSession.suggestedWeightKg)}kg × ${nextSession.suggestedReps}"
        else -> "🎯 Try ${nextSession.suggestedReps} reps × ${nextSession.suggestedSets}"
    }
    val color = if (nextSession.deload) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
    Text(
        label,
        style = MaterialTheme.typography.labelSmall,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        color = color,
        maxLines = 1,
        modifier = Modifier.semantics { contentDescription = nextSession.rationale.ifBlank { label } },
    )
}

private fun isTimed(ex: ExerciseItem): Boolean =
    Regex("""min|\d+\s*s\b""", RegexOption.IGNORE_CASE).containsMatchIn(ex.reps)

/** Strength-style movements that merely contain a cardio word ("Walking Lunge", "Jump Squat", "Row"). */
private val STRENGTH_WORDS = Regex("""lunge|squat|press|curl|raise|deadlift|extension|fly|pulldown|pull-up|pullup|push-up|pushup|dip|shrug|crunch|kickback|thrust|bridge""", RegexOption.IGNORE_CASE)
private val CARDIO_ACTIVITY = Regex("""\b(walk|walking|run|running|jog|jogging|hike|hiking|cycle|cycling|bike|biking|spin|treadmill|elliptical|stepmill|stair ?climber|swim|swimming|skipping|jump rope|rowing machine|cross trainer)\b""", RegexOption.IGNORE_CASE)
private val STRETCH_ACTIVITY = Regex("""\b(stretch|stretching|yoga|pose|mobility|foam roll)\b""", RegexOption.IGNORE_CASE)

/**
 * A logged/typed exercise is judged by its NAME, not just its reps text: "walk" must be minutes (never
 * 3 sets x reps x kg), and a stretch is a hold in seconds. Exercises that already carry a time-based
 * reps value are left exactly as they are.
 */
private fun normalizeTimed(ex: ExerciseItem): ExerciseItem {
    if (isTimed(ex) || STRENGTH_WORDS.containsMatchIn(ex.name)) return ex
    return when {
        CARDIO_ACTIVITY.containsMatchIn(ex.name) -> ex.copy(sets = 1, reps = "20 min", type = "cardio")
        STRETCH_ACTIVITY.containsMatchIn(ex.name) -> ex.copy(sets = 2, reps = "45 s", type = "flexibility")
        else -> ex
    }
}

private fun isWeighted(ex: ExerciseItem): Boolean =
    !isTimed(ex) && ex.type == "strength" && ex.equipment != "bodyweight"

/** Treadmill/walk/run/cycle - exercises where speed+incline+distance sharpen the calorie estimate. */
private fun isSpeedBased(ex: ExerciseItem): Boolean =
    Regex("""treadmill|walk|run|jog|hike|cycl|bike|spin""", RegexOption.IGNORE_CASE).containsMatchIn(ex.name)

private fun isTreadmill(ex: ExerciseItem): Boolean =
    Regex("""treadmill""", RegexOption.IGNORE_CASE).containsMatchIn(ex.name)

data class LoggedSet(
    val weightKg: Double? = null,
    val reps: Int? = null,
    /** Reps in reserve (0 = failure); null = not reported. */
    val rir: Int? = null,
    val durationMin: Int? = null,
    val note: String? = null,
    val speedKmh: Double? = null,
    val inclinePct: Double? = null,
    val distanceKm: Double? = null,
)

private class SetRow(amount: String, weight: String) {
    var amount by mutableStateOf(amount)
    var weight by mutableStateOf(weight)
}

@Composable
private fun LogExerciseDialog(exercise: ExerciseItem, onDismiss: () -> Unit, onConfirm: (List<LoggedSet>) -> Unit, onPlanTomorrow: ((String) -> Unit)? = null) {
    val ex = normalizeTimed(exercise)
    val timed = isTimed(ex)
    val weighted = isWeighted(ex)
    val ns = ex.nextSession
    val defaultReps = (ns?.suggestedReps ?: firstInt(ex.reps))?.toString() ?: ""
    val defaultWeight = ns?.suggestedWeightKg?.let { trimKg(it) } ?: ""
    val singleBlock = timed && ex.sets <= 1
    val defaultCount = if (singleBlock) 1 else (ns?.suggestedSets ?: ex.sets).coerceIn(1, 10)
    val speedBased = singleBlock && isSpeedBased(ex)

    var addToPlan by remember { mutableStateOf(false) }
    var rir by remember { mutableStateOf<Int?>(null) }
    var speedKmh by remember(ex.name) { mutableStateOf("") }
    var inclinePct by remember(ex.name) { mutableStateOf("") }
    var distanceKm by remember(ex.name) { mutableStateOf("") }

    val rows = remember(ex.name) {
        mutableStateListOf<SetRow>().also { list ->
            val amount = if (timed && !singleBlock) "45" else if (timed) estimateMinutes(ex.reps, 2).toString() else defaultReps
            repeat(defaultCount) { list.add(SetRow(amount, defaultWeight)) }
        }
    }

    val save: () -> Unit = {
            val out = rows.mapNotNull { r ->
                val n = r.amount.toIntOrNull()?.takeIf { it > 0 } ?: return@mapNotNull null
                when {
                    singleBlock -> LoggedSet(
                        durationMin = n,
                        note = "$n min",
                        speedKmh = if (speedBased) speedKmh.toDoubleOrNull() else null,
                        inclinePct = if (speedBased) inclinePct.toDoubleOrNull() else null,
                        distanceKm = if (speedBased) distanceKm.toDoubleOrNull() else null,
                    )
                    timed -> LoggedSet(durationMin = maxOf(1, Math.round(n / 60.0).toInt()), note = "${n}s")
                    else -> LoggedSet(weightKg = r.weight.toDoubleOrNull(), reps = n, rir = if (weighted) rir else null)
                }
            }
            if (out.isNotEmpty()) {
                onConfirm(out)
                if (addToPlan) onPlanTomorrow?.invoke(ex.name)
            }
    }
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)),
        ) {
            Text(
                "🏋️ Log · ${ex.name}",
                Modifier.fillMaxWidth().background(com.nutriai.ui.theme.SpectrumBrush).padding(horizontal = 16.dp, vertical = 14.dp),
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Box(Modifier.padding(14.dp).weight(1f, fill = false).verticalScroll(rememberScrollState())) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                when {
                    singleBlock -> "⏱️ How long did you go?"
                    timed -> "⏱️ Seconds held per set"
                    else -> "💪 Reps per set - edit any that differed"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            rows.forEachIndexed { i, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(22.dp).clip(CircleShape).background(MoveAccent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (singleBlock) "•" else "${i + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 10.sp,
                        )
                    }
                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface, focusedContainerColor = MaterialTheme.colorScheme.surface,
                    )
                    OutlinedTextField(
                        value = row.amount,
                        onValueChange = { v -> row.amount = v.filter { c -> c.isDigit() } },
                        label = { Text(if (singleBlock) "Min" else if (timed) "Sec" else "Reps", style = MaterialTheme.typography.labelSmall) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        shape = Sharp,
                        colors = fieldColors,
                    )
                    if (weighted) {
                        OutlinedTextField(
                            value = row.weight,
                            onValueChange = { v -> row.weight = v.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("kg", style = MaterialTheme.typography.labelSmall) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            shape = Sharp,
                            colors = fieldColors,
                        )
                    }
                    if (rows.size > 1) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Remove set ${i + 1}",
                            tint = KaizenCoral,
                            modifier = Modifier.clickable { rows.removeAt(i) }.padding(4.dp).size(16.dp),
                        )
                    }
                }
            }
            if (!singleBlock) {
                TextButton(onClick = { rows.add(SetRow(rows.lastOrNull()?.amount ?: "", rows.lastOrNull()?.weight ?: "")) }) {
                    Text("+ Add set", color = MoveAccent, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                }
            }

            // Speed/incline/distance - only for treadmill/walk/run/cycle, sharpens the calorie
            // estimate instead of treating every pace the same (dynamic logging per ex type).
            if (speedBased) {
                val fieldColors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface, focusedContainerColor = MaterialTheme.colorScheme.surface,
                )
                Text("🏃 Speed & terrain (optional, sharpens kcal estimate)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = speedKmh,
                        onValueChange = { v -> speedKmh = v.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("km/h", style = MaterialTheme.typography.labelSmall) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        shape = Sharp,
                        colors = fieldColors,
                    )
                    if (isTreadmill(ex)) {
                        OutlinedTextField(
                            value = inclinePct,
                            onValueChange = { v -> inclinePct = v.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Incline (%)", style = MaterialTheme.typography.labelSmall) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            shape = Sharp,
                            colors = fieldColors,
                        )
                    }
                    OutlinedTextField(
                        value = distanceKm,
                        onValueChange = { v -> distanceKm = v.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Distance (km)", style = MaterialTheme.typography.labelSmall) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        shape = Sharp,
                        colors = fieldColors,
                    )
                }
            }

            // How hard was it? Reps in reserve lets the app decide whether to add weight or hold it.
            if (weighted && !timed && !singleBlock) {
                var rirOpen by remember { mutableStateOf(false) }
                val rirOptions = listOf<Pair<Int?, String>>(null to "Not sure", 0 to "Failure (0 left)", 1 to "1 rep left", 2 to "2 reps left", 3 to "3+ reps left")
                Box {
                    OutlinedButton(onClick = { rirOpen = true }, shape = Sharp, modifier = Modifier.fillMaxWidth()) {
                        Text("Effort: " + (rirOptions.first { it.first == rir }.second), style = MaterialTheme.typography.labelMedium)
                    }
                    DropdownMenu(expanded = rirOpen, onDismissRequest = { rirOpen = false }) {
                        rirOptions.forEach { (value, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                trailingIcon = { if (rir == value) Text("✓", fontWeight = FontWeight.Bold) },
                                onClick = { rir = value; rirOpen = false },
                            )
                        }
                    }
                }
            }

            if (!timed) RestTimer(compact = true)

            // Plan tomorrow option
            if (onPlanTomorrow != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { addToPlan = !addToPlan },
                ) {
                    Checkbox(checked = addToPlan, onCheckedChange = { addToPlan = it })
                    Text("📅 Also add to tomorrow's plan", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

            }
            Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(44.dp), shape = RoundedCornerShape(12.dp)) { Text("Cancel", fontWeight = FontWeight.Bold) }
                Box(
                    Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(12.dp)).background(com.nutriai.ui.theme.SpectrumBrush).clickable { save() },
                    contentAlignment = Alignment.Center,
                ) { Text("✅ Save", fontWeight = FontWeight.Bold, color = Color.White) }
            }
        }
    }
}

/**
 * The timestamp to log against. Today (or no date) -> null so the server stamps the real time (which keeps the 4 am eating day right);
 * another day -> local noon of that day as a full UTC instant, which is the only form the server accepts.
 */
private fun performedAtIso(date: String?): String? {
    if (date.isNullOrBlank()) return null
    val day = runCatching { java.time.LocalDate.parse(date) }.getOrNull() ?: return null
    val eatingToday = java.time.LocalDateTime.now().minusHours(4).toLocalDate()
    if (day == eatingToday || day == java.time.LocalDate.now()) return null
    return day.atTime(12, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toString()
}

private fun trimKg(v: Double): String = if (v == v.toLong().toDouble()) v.toLong().toString() else v.toString()

private fun firstInt(reps: String): Int? = Regex("\\d+").find(reps)?.value?.toIntOrNull()

@Composable
/** Muscle-group emoji for a workout day's focus text (e.g. "Chest", "Back & Biceps", "Legs & Abs"). */
private fun focusEmoji(focus: String): String {
    val f = focus.lowercase()
    return when {
        "chest" in f -> "💥"
        "back" in f -> "🔙"
        "shoulder" in f -> "🎯"
        "bicep" in f || "tricep" in f || "arm" in f -> "💪"
        "leg" in f || "quad" in f || "hamstring" in f || "calf" in f -> "🦵"
        "glute" in f -> "🍑"
        "core" in f || "ab" in f -> "🧱"
        "cardio" in f || "hiit" in f || "condition" in f -> "🏃"
        "mobility" in f || "stretch" in f || "yoga" in f -> "🧘"
        "full" in f || "push" in f || "pull" in f -> "🔥"
        else -> "🏋️"
    }
}

private val WeekdayAbbrev = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

@Composable
private fun WeekStrip(days: List<WorkoutDay>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        days.take(7).forEachIndexed { i, d ->
            val rest = d.rest
            val selected = i == selectedIndex
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(Sharp)
                    .background(
                        when {
                            selected -> MoveAccent
                            rest -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            else -> MoveAccent.copy(alpha = 0.1f)
                        },
                    )
                    .clickable { onSelect(i) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    if (rest) "💤" else focusEmoji(d.focus),
                    fontSize = 13.sp,
                )
                Text(
                    WeekdayAbbrev.getOrElse(i) { "D${d.dayIndex + 1}" },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    fontSize = 10.sp,
                )
            }
        }
    }
}
