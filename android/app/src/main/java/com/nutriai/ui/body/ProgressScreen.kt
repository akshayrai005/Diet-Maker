package com.nutriai.ui.body

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.nutriai.data.AppRepository
import com.nutriai.data.remote.dto.BodyMetricRequest
import com.nutriai.data.remote.dto.BodyPhotoDto
import com.nutriai.data.remote.dto.BodyPoint
import com.nutriai.data.remote.dto.BodySeries
import com.nutriai.data.remote.dto.Whr
import com.nutriai.ui.theme.BrandGreen
import com.nutriai.ui.theme.BrandGreenDeep
import com.nutriai.ui.theme.KaizenCoral
import com.nutriai.ui.theme.KaizenLavender
import com.nutriai.ui.theme.KaizenBlue
import com.nutriai.ui.theme.BrandAmber
import com.nutriai.ui.theme.Spacing
import com.nutriai.util.ImageUtil
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import javax.inject.Inject

// ---------------------------------------------------------------------------
// Progress & body - physique tracking. Log body measurements, watch per-metric
// trends, and keep a private progress-photo timeline whose images NEVER leave
// the phone (only a filename is recorded on the server). Body-neutral, encouraging
// copy - no "ideal" targets. Body-fat is hidden entirely for minors.
// ---------------------------------------------------------------------------

private val Sharp = RoundedCornerShape(14.dp)

private const val DEFAULT_DISCLAIMER =
    "For your own tracking only - not a medical or fitness assessment, and never a measure of your worth."

private const val CONSENT_LINE =
    "Photos stay private on your phone and are never uploaded."

/** The measurements we let people log & chart. Body-fat is handled separately (minor-gated). */
data class BodyMetricMeta(val key: String, val label: String, val unit: String)

private val BODY_METRICS = listOf(
    BodyMetricMeta("weightKg", "Weight", "kg"),
    BodyMetricMeta("waistCm", "Waist", "cm"),
    BodyMetricMeta("hipCm", "Hip", "cm"),
    BodyMetricMeta("chestCm", "Chest", "cm"),
    BodyMetricMeta("shoulderCm", "Shoulder", "cm"),
    BodyMetricMeta("armCm", "Arm (bicep)", "cm"),
    BodyMetricMeta("forearmCm", "Forearm", "cm"),
    BodyMetricMeta("thighCm", "Thigh", "cm"),
    BodyMetricMeta("calfCm", "Calf", "cm"),
    BodyMetricMeta("neckCm", "Neck", "cm"),
)

/** Reads the value for a given metric key off a point (null if not measured that day). */
private fun BodyPoint.valueFor(key: String): Double? = when (key) {
    "weightKg" -> weightKg
    "waistCm" -> waistCm
    "hipCm" -> hipCm
    "chestCm" -> chestCm
    "armCm" -> armCm
    "thighCm" -> thighCm
    "calfCm" -> calfCm
    "neckCm" -> neckCm
    "forearmCm" -> forearmCm
    "shoulderCm" -> shoulderCm
    "bodyFatPct" -> bodyFatPct
    else -> null
}

private fun labelFor(key: String): String =
    BODY_METRICS.firstOrNull { it.key == key }?.label ?: if (key == "bodyFatPct") "Body fat" else key

private fun unitFor(key: String): String =
    BODY_METRICS.firstOrNull { it.key == key }?.unit ?: if (key == "bodyFatPct") "%" else ""

private fun emojiFor(key: String): String = when (key) {
    "weightKg" -> "⚖️"
    "waistCm" -> "📏"
    "hipCm" -> "🦴"
    "chestCm" -> "💪"
    "shoulderCm" -> "🔱"
    "armCm" -> "💪"
    "forearmCm" -> "🤜"
    "thighCm" -> "🦵"
    "calfCm" -> "🦶"
    "neckCm" -> "📐"
    "bodyFatPct" -> "📊"
    else -> "📋"
}

private fun colorFor(key: String): Color = when (key) {
    "weightKg" -> Color(0xFF60A5FA)
    "waistCm" -> Color(0xFFFF7B6B)
    "hipCm" -> Color(0xFFA78BFA)
    "chestCm" -> Color(0xFF00C896)
    "shoulderCm" -> Color(0xFF10B981)
    "armCm" -> Color(0xFFFFB547)
    "forearmCm" -> Color(0xFFD97706)
    "thighCm" -> Color(0xFF38BDF8)
    "calfCm" -> Color(0xFF0EA5E9)
    "neckCm" -> Color(0xFFA78BFA)
    "bodyFatPct" -> Color(0xFFFF7B6B)
    else -> Color(0xFF60A5FA)
}

/** Trims a trailing .0 so 72.0 reads as "72" but 81.4 stays "81.4". */
private fun formatNum(v: Double): String =
    if (v == v.toLong().toDouble()) v.toLong().toString() else ((Math.round(v * 10.0)) / 10.0).toString()

// ---------------------------------------------------------------------------
// State + ViewModel
// ---------------------------------------------------------------------------

data class ProgressUiState(
    val loading: Boolean = true,
    val series: BodySeries? = null,
    val error: String? = null,
    val submitting: Boolean = false,
    val savedPoint: BodyPoint? = null,
    val savedWhr: Whr? = null,
    val photos: List<BodyPhotoDto> = emptyList(),
    val photosLoading: Boolean = false,
    val consentGiven: Boolean = false,
    val savingPhoto: Boolean = false,
    val pendingPhotoRef: String? = null,
    val toast: String? = null,
    val projection: com.nutriai.data.remote.dto.BodyProjection? = null,
    val targetWaistCm: Double? = null,
    val targetChestCm: Double? = null,
    val targetArmCm: Double? = null,
    val targetForearmCm: Double? = null,
    val targetThighCm: Double? = null,
)

@HiltViewModel
class ProgressViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: AppRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(ProgressUiState())
    val state: StateFlow<ProgressUiState> = _state.asStateFlow()

    private val prefs = context.getSharedPreferences("progress_prefs", Context.MODE_PRIVATE)

    init {
        _state.value = _state.value.copy(consentGiven = prefs.getBoolean("photo_consent", false))
        loadSeries()
        loadPhotos()
        loadProjection()
        loadTargets()
    }

    private fun loadTargets() {
        viewModelScope.launch {
            val sensitive = repository.getProfile().getOrNull()?.sensitive
            _state.value = _state.value.copy(
                targetWaistCm = sensitive?.targetWaistCm,
                targetChestCm = sensitive?.targetChestCm,
                targetArmCm = sensitive?.targetArmCm,
                targetForearmCm = sensitive?.targetForearmCm,
                targetThighCm = sensitive?.targetThighCm,
            )
        }
    }

    fun loadSeries() {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            // Never spin forever: a request that hangs surfaces as an error with a retry instead.
            val r = kotlinx.coroutines.withTimeoutOrNull(20_000) { repository.bodyMetrics(range = 365) }
                ?: Result.failure(java.util.concurrent.TimeoutException("timeout"))
            _state.value = if (r.isSuccess) {
                _state.value.copy(loading = false, series = r.getOrThrow(), error = null)
            } else {
                _state.value.copy(loading = false, error = "Couldn't load your progress.")
            }
        }
    }

    private fun loadProjection() {
        viewModelScope.launch {
            _state.value = _state.value.copy(projection = repository.bodyProjection().getOrNull())
        }
    }

    private fun loadPhotos() {
        _state.value = _state.value.copy(photosLoading = true)
        viewModelScope.launch {
            val r = kotlinx.coroutines.withTimeoutOrNull(20_000) { repository.bodyPhotos() }
            _state.value = _state.value.copy(photosLoading = false, photos = r?.getOrNull() ?: emptyList())
        }
    }

    fun saveMetric(req: BodyMetricRequest) {
        _state.value = _state.value.copy(submitting = true)
        viewModelScope.launch {
            val r = repository.logBodyMetric(req)
            if (r.isSuccess) {
                val resp = r.getOrThrow()
                _state.value = _state.value.copy(
                    submitting = false,
                    savedPoint = resp.point,
                    savedWhr = resp.whr,
                    toast = "Measurements saved",
                )
                loadSeries()
                loadProjection()
            } else {
                _state.value = _state.value.copy(submitting = false, toast = "Couldn't save - try again")
            }
        }
    }

    fun giveConsent() {
        prefs.edit().putBoolean("photo_consent", true).apply()
        _state.value = _state.value.copy(consentGiven = true)
    }

    /** Copies a picked/captured image into private storage, then asks for an optional caption. */
    fun onImagePicked(uri: Uri) {
        _state.value = _state.value.copy(savingPhoto = true)
        viewModelScope.launch {
            val ref = withContext(Dispatchers.IO) { ImageUtil.saveProgressPhoto(context, uri) }
            _state.value = if (ref != null) {
                _state.value.copy(savingPhoto = false, pendingPhotoRef = ref)
            } else {
                _state.value.copy(savingPhoto = false, toast = "Couldn't save that photo")
            }
        }
    }

    fun confirmPhoto(caption: String?) {
        val ref = _state.value.pendingPhotoRef ?: return
        _state.value = _state.value.copy(pendingPhotoRef = null)
        viewModelScope.launch {
            val r = repository.addBodyPhoto(ref, caption?.ifBlank { null })
            if (r.isSuccess) {
                _state.value = _state.value.copy(toast = "Photo added")
                loadPhotos()
            } else {
                // Metadata failed - don't leave an orphan file on disk.
                withContext(Dispatchers.IO) { ImageUtil.deleteProgressPhoto(context, ref) }
                _state.value = _state.value.copy(toast = "Couldn't add photo - try again")
            }
        }
    }

    fun cancelPendingPhoto() {
        val ref = _state.value.pendingPhotoRef ?: return
        _state.value = _state.value.copy(pendingPhotoRef = null)
        viewModelScope.launch { withContext(Dispatchers.IO) { ImageUtil.deleteProgressPhoto(context, ref) } }
    }

    fun deletePhoto(photo: BodyPhotoDto) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { ImageUtil.deleteProgressPhoto(context, photo.localRef) }
            val r = repository.deleteBodyPhoto(photo.id)
            _state.value = _state.value.copy(toast = if (r.isSuccess) "Photo removed" else "Removed on this device")
            loadPhotos()
        }
    }

    /** Remove a measurement record (e.g. a test entry logged without measuring). */
    fun deleteMetric(point: BodyPoint) {
        viewModelScope.launch {
            val r = repository.deleteBodyMetric(point.id)
            _state.value = _state.value.copy(toast = if (r.isSuccess) "Measurement deleted" else "Couldn't delete - try again")
            loadSeries()
        }
    }

    fun clearToast() { _state.value = _state.value.copy(toast = null) }
}

// ---------------------------------------------------------------------------
// Screen
// ---------------------------------------------------------------------------

@Composable
fun ProgressScreen(modifier: Modifier = Modifier, viewModel: ProgressViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val series = state.series
    val isMinor = series?.isMinor == true

    var showLog by remember { mutableStateOf(false) }
    var selectedMetric by remember { mutableStateOf("weightKg") }
    var compareMode by remember { mutableStateOf(false) }
    var compareSelection by remember { mutableStateOf<List<String>>(emptyList()) }
    var pendingDelete by remember { mutableStateOf<BodyPhotoDto?>(null) }

    // Image pickers - gallery + camera. Captured/picked bytes are copied to private storage.
    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.onImagePicked(uri)
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = cameraUri
        if (ok && uri != null) viewModel.onImagePicked(uri)
    }
    val cameraPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val (uri, _) = ImageUtil.newCameraOutput(context, System.currentTimeMillis())
            cameraUri = uri
            cameraLauncher.launch(uri)
        }
    }
    fun takePhoto() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            val (uri, _) = ImageUtil.newCameraOutput(context, System.currentTimeMillis())
            cameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            cameraPermLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (showLog) {
        LogMeasurementsDialog(
            isMinor = isMinor,
            submitting = state.submitting,
            onDismiss = { showLog = false },
            onSave = { req ->
                viewModel.saveMetric(req)
                showLog = false
            },
        )
    }

    state.pendingPhotoRef?.let {
        CaptionDialog(
            onDismiss = { viewModel.cancelPendingPhoto() },
            onConfirm = { caption -> viewModel.confirmPhoto(caption) },
        )
    }

    pendingDelete?.let { photo ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Remove this photo?") },
            text = { Text("It's deleted from this phone and from your timeline. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deletePhoto(photo)
                    compareSelection = compareSelection - photo.localRef
                    pendingDelete = null
                }) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } },
        )
    }

    // Metrics that actually have data, for the chart selector (hide body-fat for minors).
    val chartableKeys = remember(series, isMinor) {
        val keys = BODY_METRICS.map { it.key } + if (isMinor) emptyList() else listOf("bodyFatPct")
        keys.filter { key -> series?.points?.any { it.valueFor(key) != null } == true }
    }
    if (chartableKeys.isNotEmpty() && selectedMetric !in chartableKeys) {
        selectedMetric = chartableKeys.first()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = Spacing.screenHorizontal),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
        contentPadding = PaddingValues(vertical = Spacing.lg),
    ) {
        // Disclaimer - shown prominently near the top.
        item {
            Card(
                shape = Sharp,
                elevation = CardDefaults.cardElevation(2.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Text(
                    "💙 ${series?.disclaimer?.ifBlank { DEFAULT_DISCLAIMER } ?: DEFAULT_DISCLAIMER}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(Spacing.md),
                )
            }
        }

        state.toast?.let { msg ->
            item {
                com.nutriai.ui.components.StatusIndicator(text = msg, status = com.nutriai.ui.components.Status.Positive)
                LaunchedEffect(msg) { kotlinx.coroutines.delay(2500); viewModel.clearToast() }
            }
        }

        // Log measurements action - the primary CTA on this screen.
        item {
            com.nutriai.ui.components.PrimaryButton(
                text = "📏 Log measurements",
                onClick = { showLog = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics { contentDescription = "Log body measurements" },
            )
        }

        if (state.loading) {
            item { Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
        }

        state.error?.let { err ->
            item {
                Card(
                    shape = Sharp,
                    elevation = CardDefaults.cardElevation(2.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(Modifier.padding(Spacing.md)) {
                        Text("⚠️ Error", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(Spacing.xs))
                        Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // Just-saved confirmation.
        state.savedPoint?.let { pt ->
            item { SavedPointCard(point = pt, whr = state.savedWhr, isMinor = isMinor) }
        }

        // ---- Current vs target measurements (from onboarding goals) ----
        val hasTargets = state.targetWaistCm != null || state.targetChestCm != null || state.targetArmCm != null || state.targetForearmCm != null || state.targetThighCm != null
        if (hasTargets) {
            val latest = series?.points?.lastOrNull()
            item {
                TargetProgressCard(
                    latest = latest,
                    targetWaistCm = state.targetWaistCm,
                    targetChestCm = state.targetChestCm,
                    targetArmCm = state.targetArmCm,
                    targetForearmCm = state.targetForearmCm,
                    targetThighCm = state.targetThighCm,
                )
            }
        }

        if (series != null) {
            // Body-fat (hidden for minors) and waist-to-hip ratio, grouped.
            val bf = if (!isMinor) series.latestBodyFat else null
            if (bf != null || series.whr != null) {
                item {
                    Card(
                        shape = Sharp,
                        elevation = CardDefaults.cardElevation(2.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(Modifier.padding(Spacing.md)) {
                            Text("📊 Body Composition", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(Spacing.sm))
                            BodyCompositionRow(pct = bf?.pct, band = bf?.band, whr = series.whr)
                        }
                    }
                }
            }
            series.whr?.note?.takeIf { it.isNotBlank() }?.let { note ->
                item { Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }

            // Per-metric trend chart with a selector.
            if (chartableKeys.isNotEmpty()) {
                item {
                    MetricChartCard(
                        series = series,
                        chartableKeys = chartableKeys,
                        selectedKey = selectedMetric,
                        onSelect = { selectedMetric = it },
                    )
                }
            }

            // Trend summaries for every measurement with a first->last change.
            val trends = series.trends.filter { !(isMinor && it.key == "bodyFatPct") }
            if (trends.isNotEmpty()) {
                item { Text("📈 Changes over time", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
                items(trends.size) { i -> TrendRow(trends[i]) }
            }

            // ---- "Where could I be in 3/6/12 months" projection ----
            state.projection?.takeIf { it.available && it.measurements.isNotEmpty() }?.let { proj ->
                item { Text("🔮 Where you could be", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
                item { ProjectionCard(proj) }
            }

            // ---- Measurement log: delete a wrong / test entry ----
            if (series.points.isNotEmpty()) {
                item { Text("📋 Measurement log", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
                val recent = series.points.reversed() // newest first
                items(recent.size) { i ->
                    MeasurementLogRow(point = recent[i], onDelete = { viewModel.deleteMetric(recent[i]) })
                }
            }
        }

        // ---- Progress-photo timeline ----
        item { Text("📸 Progress photos", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
        item {
            Text(
                "Photos only compare well under the same conditions: same pose (front, side, back), same distance and camera height, same lighting, same time of day (e.g. mornings, before eating). Body-fat figures from photos are rough estimates, not measurements.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (!state.consentGiven) {
            item {
                ConsentCard(
                    savingPhoto = state.savingPhoto,
                    onAgree = { viewModel.giveConsent() },
                )
            }
        } else {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    com.nutriai.ui.components.PrimaryButton(
                        text = "📷 Take photo",
                        onClick = { takePhoto() },
                        enabled = !state.savingPhoto,
                        modifier = Modifier.weight(1f),
                    )
                    com.nutriai.ui.components.SecondaryButton(
                        text = "🖼️ Choose",
                        onClick = { galleryLauncher.launch("image/*") },
                        enabled = !state.savingPhoto,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            item {
                Text(
                    "🔒 $CONSENT_LINE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (state.photos.size >= 2) {
                item {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            if (compareMode) "🔀 Pick two photos to compare" else "🔀 Compare progress",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(
                            onClick = {
                                compareMode = !compareMode
                                compareSelection = emptyList()
                            },
                            modifier = Modifier.heightIn(min = 48.dp).semantics {
                                contentDescription = if (compareMode) "Exit compare mode" else "Compare two photos side by side"
                            },
                        ) { Text(if (compareMode) "Done" else "Compare") }
                    }
                }
            }

            // Side-by-side compare card once two are picked.
            if (compareMode && compareSelection.size == 2) {
                item {
                    CompareCard(
                        context = context,
                        photos = state.photos,
                        refs = compareSelection,
                    )
                }
            }

            if (state.photosLoading && state.photos.isEmpty()) {
                item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            }

            if (!state.photosLoading && state.photos.isEmpty()) {
                item {
                    Card(
                        shape = Sharp,
                        elevation = CardDefaults.cardElevation(2.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Text(
                            "📷 No photos yet. Add one to start a private, on-device timeline.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(Spacing.md),
                        )
                    }
                }
            }

            items(state.photos.size) { i ->
                val photo = state.photos[i]
                PhotoRow(
                    context = context,
                    photo = photo,
                    compareMode = compareMode,
                    selected = photo.localRef in compareSelection,
                    onToggleSelect = {
                        compareSelection = when {
                            photo.localRef in compareSelection -> compareSelection - photo.localRef
                            compareSelection.size >= 2 -> listOf(compareSelection[1], photo.localRef)
                            else -> compareSelection + photo.localRef
                        }
                    },
                    onDelete = { pendingDelete = photo },
                )
            }
        }
    }
}

@Composable
private fun SavedPointCard(point: BodyPoint, whr: Whr?, isMinor: Boolean) {
    val parts = buildList {
        point.weightKg?.let { add("⚖️ Weight ${formatNum(it)} kg") }
        point.waistCm?.let { add("📏 Waist ${formatNum(it)} cm") }
        point.hipCm?.let { add("🦴 Hip ${formatNum(it)} cm") }
        point.chestCm?.let { add("💪 Chest ${formatNum(it)} cm") }
        point.shoulderCm?.let { add("🔱 Shoulder ${formatNum(it)} cm") }
        point.armCm?.let { add("💪 Arm ${formatNum(it)} cm") }
        point.forearmCm?.let { add("🤜 Forearm ${formatNum(it)} cm") }
        point.thighCm?.let { add("🦵 Thigh ${formatNum(it)} cm") }
        point.calfCm?.let { add("🦶 Calf ${formatNum(it)} cm") }
        point.neckCm?.let { add("📐 Neck ${formatNum(it)} cm") }
        if (!isMinor) point.bodyFatPct?.let { add("📊 Body fat ${formatNum(it)}%") }
    }
    Card(
        shape = Sharp,
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(Spacing.md)) {
            Text("✅ Saved", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(Spacing.xs))
            if (parts.isNotEmpty()) {
                Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            }
            if (whr != null && whr.ratio > 0.0) {
                Text(
                    "📐 Waist-to-hip ratio ${formatNum(whr.ratio)}${whr.band.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** One row of the current-vs-target card: shows how close the latest measurement is to the goal. */
@Composable
private fun TargetRow(emoji: String, label: String, currentCm: Double?, targetCm: Double) {
    val remaining = currentCm?.let { it - targetCm }
    Row(
        Modifier.fillMaxWidth().semantics {
            contentDescription = if (currentCm != null) {
                "$label now ${formatNum(currentCm)} cm, target ${formatNum(targetCm)} cm"
            } else {
                "$label target ${formatNum(targetCm)} cm, not measured yet"
            }
        },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(emoji, style = MaterialTheme.typography.titleMedium)
            Column {
                Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    if (currentCm != null) "${formatNum(currentCm)} cm → ${formatNum(targetCm)} cm" else "Target ${formatNum(targetCm)} cm - not measured yet",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (remaining != null) {
            val reached = kotlin.math.abs(remaining) < 0.5
            Text(
                if (reached) "🎯 Reached" else "${if (remaining > 0) "-" else "+"}${formatNum(kotlin.math.abs(remaining))} cm to go",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (reached) BrandGreen else MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/** Latest measurement vs the target the user set in onboarding. */
@Composable
private fun TargetProgressCard(
    latest: BodyPoint?,
    targetWaistCm: Double?,
    targetChestCm: Double?,
    targetArmCm: Double?,
    targetForearmCm: Double? = null,
    targetThighCm: Double? = null,
) {
    Card(
        shape = Sharp,
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text("🎯 Progress to goal shape", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            targetWaistCm?.let { TargetRow("📏", "Waist", latest?.waistCm, it) }
            targetChestCm?.let { TargetRow("💪", "Chest", latest?.chestCm, it) }
            targetArmCm?.let { TargetRow("💪", "Arm", latest?.armCm, it) }
            targetForearmCm?.let { TargetRow("🤜", "Forearm", latest?.forearmCm, it) }
            targetThighCm?.let { TargetRow("🦵", "Thigh", latest?.thighCm, it) }

            val shoulder = latest?.shoulderCm
            val waist = latest?.waistCm
            if (shoulder != null && waist != null && waist > 0) {
                val ratio = shoulder / waist
                val ideal = 1.618
                val grade = when {
                    ratio >= 1.6 -> "🏆 Elite V-taper"
                    ratio >= 1.45 -> "💪 Athletic"
                    ratio >= 1.3 -> "👍 Good"
                    else -> "🔨 Building"
                }
                Spacer(Modifier.height(4.dp))
                Text("🔱 Shoulder-to-Waist Ratio", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${String.format("%.2f", ratio)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("→ ideal 1.618", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(grade, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/** Body-fat and waist-to-hip ratio, grouped in one row. */
@Composable
private fun BodyCompositionRow(pct: Double?, band: String?, whr: Whr?) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        if (pct != null) {
            Column(
                Modifier.semantics { contentDescription = "Latest body fat ${formatNum(pct)} percent${band?.takeIf { it.isNotBlank() }?.let { ", $it" } ?: ""}" },
            ) {
                Text("📊 Body fat", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${formatNum(pct)}%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    band?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        if (whr != null) {
            Column(
                Modifier.semantics { contentDescription = "Waist to hip ratio ${formatNum(whr.ratio)}${whr.band.takeIf { it.isNotBlank() }?.let { ", $it" } ?: ""}" },
            ) {
                Text("📐 Waist-to-hip", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(formatNum(whr.ratio), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    whr.band.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricChartCard(
    series: BodySeries,
    chartableKeys: List<String>,
    selectedKey: String,
    onSelect: (String) -> Unit,
) {
    val values = series.points.mapNotNull { it.valueFor(selectedKey) }
    val unit = unitFor(selectedKey)

    Card(
        shape = Sharp,
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(Spacing.md)) {
            Text("📈 Trends", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(Spacing.sm))

            // Metric selector - horizontally scrollable chips.
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                chartableKeys.forEach { key ->
                    FilterChip(
                        selected = key == selectedKey,
                        onClick = { onSelect(key) },
                        label = { Text("${emojiFor(key)} ${labelFor(key)}") },
                        modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "Chart ${labelFor(key)}" },
                    )
                }
            }

            Spacer(Modifier.height(Spacing.sm))

            if (values.size >= 2) {
                val lineColor = colorFor(selectedKey)
                BodyLineChart(values = values, lineColor = lineColor, metricLabel = labelFor(selectedKey))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${formatNum(values.min())} $unit".trim(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${formatNum(values.max())} $unit".trim(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                Text(
                    "Log ${labelFor(selectedKey).lowercase()} at least twice to see a trend line.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Simple Compose Canvas line chart. */
@Composable
private fun BodyLineChart(values: List<Double>, lineColor: Color, metricLabel: String) {
    val minV = values.min()
    val maxV = values.max()
    val range = (maxV - minV).let { if (it == 0.0) 1.0 else it }
    val fill = lineColor.copy(alpha = 0.15f)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .padding(vertical = 4.dp)
            .semantics { contentDescription = "$metricLabel trend chart, ${values.size} readings" },
    ) {
        val n = values.size
        if (n < 2) return@Canvas
        val padX = 6.dp.toPx()
        val padY = 10.dp.toPx()
        val plotW = size.width - padX * 2
        val plotH = size.height - padY * 2
        val dx = plotW / (n - 1)
        fun px(i: Int) = padX + dx * i
        fun py(v: Double) = padY + (plotH * (1f - ((v - minV) / range).toFloat()))

        val line = Path()
        val area = Path()
        values.forEachIndexed { i, v ->
            val x = px(i)
            val y = py(v)
            if (i == 0) {
                line.moveTo(x, y)
                area.moveTo(x, size.height - padY)
                area.lineTo(x, y)
            } else {
                line.lineTo(x, y)
                area.lineTo(x, y)
            }
        }
        area.lineTo(px(n - 1), size.height - padY)
        area.close()

        drawPath(area, color = fill)
        drawPath(line, color = lineColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        values.forEachIndexed { i, v ->
            drawCircle(color = lineColor, radius = 4.dp.toPx(), center = Offset(px(i), py(v)))
        }
    }
}

@Composable
private fun TrendRow(trend: com.nutriai.data.remote.dto.BodyTrend) {
    val unit = unitFor(trend.key)
    val delta = trend.delta
    val arrow = when {
        delta > 0 -> "🔺"
        delta < 0 -> "🔻"
        else -> "➡️"
    }
    val deltaText = "$arrow ${formatNum(kotlin.math.abs(delta))} $unit".trim()
    Card(
        shape = Sharp,
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(Spacing.md).semantics {
                contentDescription = "${labelFor(trend.key)} changed from ${formatNum(trend.first)} to ${formatNum(trend.last)} $unit"
            },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(emojiFor(trend.key), style = MaterialTheme.typography.titleMedium)
                Column(Modifier.weight(1f)) {
                    Text(labelFor(trend.key), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${formatNum(trend.first)} → ${formatNum(trend.last)} $unit".trim(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(deltaText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colorFor(trend.key))
        }
    }
}

/**
 * "Where could I be in 3/6/12 months" - always shown as a RANGE, never a single confident number,
 * and labelled by source: "your trend" (from the user's own logged history) vs "estimate" (a
 * conservative heuristic ballpark when there isn't enough logged history yet).
 */
@Composable
private fun ProjectionCard(proj: com.nutriai.data.remote.dto.BodyProjection) {
    Card(
        shape = Sharp,
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("⚠️", style = MaterialTheme.typography.labelMedium)
                Text(
                    "Estimate, not a guarantee",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            proj.measurements.forEach { m ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(emojiFor(m.key), style = MaterialTheme.typography.titleMedium)
                        Text(labelFor(m.key), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text(
                            if (m.source == "trend") "your trend" else "estimate",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        "Now: ${formatNum(m.currentCm)} cm",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        m.milestones.forEach { ms ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${ms.months}mo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "${formatNum(ms.lowCm)}–${formatNum(ms.highCm)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colorFor(m.key),
                                )
                            }
                        }
                    }
                }
                if (m != proj.measurements.last()) HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
            }
            Text(
                proj.disclaimer,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
        }
    }
}

@Composable
private fun MeasurementLogRow(point: BodyPoint, onDelete: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    val date = point.measuredAt.take(10)
    val parts = listOfNotNull(
        point.weightKg?.let { "⚖️ ${formatNum(it)} kg" },
        point.waistCm?.let { "📏 waist ${formatNum(it)}" },
        point.bodyFatPct?.let { "📊 BF ${formatNum(it)}%" },
    )
    Card(
        shape = Sharp,
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(Spacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("📅 $date", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                if (parts.isNotEmpty()) {
                    Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (confirm) {
                TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                TextButton(onClick = { confirm = false }) { Text("Cancel") }
            } else {
                Text(
                    "✕",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { confirm = true }
                        .semantics { contentDescription = "Delete measurement from $date" }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Progress-photo timeline pieces
// ---------------------------------------------------------------------------

@Composable
private fun ConsentCard(savingPhoto: Boolean, onAgree: () -> Unit) {
    Card(
        shape = Sharp,
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(Spacing.md)) {
            Text("🔒 Private progress photos", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(Spacing.xs))
            Text(
                CONSENT_LINE,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Spacing.sm))
            com.nutriai.ui.components.PrimaryButton(
                text = "👍 Got it",
                onClick = onAgree,
                enabled = !savingPhoto,
                modifier = Modifier.semantics { contentDescription = "I understand - enable private progress photos" },
            )
        }
    }
}

@Composable
private fun CompareCard(context: Context, photos: List<BodyPhotoDto>, refs: List<String>) {
    val picked = refs.mapNotNull { r -> photos.firstOrNull { it.localRef == r } }
    if (picked.size < 2) return
    Card(
        shape = Sharp,
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(Spacing.md)) {
            Text("🔀 Before & After", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(Spacing.sm))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                picked.forEach { photo ->
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LocalPhoto(
                            context = context,
                            localRef = photo.localRef,
                            desc = "Progress photo from ${photo.takenAt.take(10)}",
                            modifier = Modifier.fillMaxWidth().aspectRatio(0.75f).clip(Sharp),
                        )
                        Text("📅 ${photo.takenAt.take(10)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoRow(
    context: Context,
    photo: BodyPhotoDto,
    compareMode: Boolean,
    selected: Boolean,
    onToggleSelect: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        Modifier.fillMaxWidth(),
        shape = Sharp,
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("📅 ${photo.takenAt.take(10)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (!compareMode) {
                    TextButton(
                        onClick = onDelete,
                        modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "Remove photo from ${photo.takenAt.take(10)}" },
                    ) { Text("Remove") }
                }
            }
            LocalPhoto(
                context = context,
                localRef = photo.localRef,
                desc = "Progress photo from ${photo.takenAt.take(10)}${photo.caption?.let { ", $it" } ?: ""}",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.8f)
                    .clip(Sharp)
                    .then(if (compareMode) Modifier.clickable(onClick = onToggleSelect) else Modifier),
            )
            photo.caption?.takeIf { it.isNotBlank() }?.let {
                Text("💬 $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (compareMode) {
                Text(
                    if (selected) "✅ Selected to compare" else "👆 Tap the photo to select",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Loads a progress image from private storage by localRef; graceful placeholder if it isn't here. */
@Composable
private fun LocalPhoto(context: Context, localRef: String, desc: String, modifier: Modifier) {
    val file = remember(localRef) { ImageUtil.progressPhotoFile(context, localRef) }
    val exists = remember(localRef) { file.exists() }
    if (exists) {
        AsyncImage(
            model = file,
            contentDescription = desc,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        Box(
            modifier
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .semantics { contentDescription = "Photo not on this device" },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "📵 Photo not on this device",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Dialogs
// ---------------------------------------------------------------------------

@Composable
private fun LogMeasurementsDialog(
    isMinor: Boolean,
    submitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (BodyMetricRequest) -> Unit,
) {
    val values = remember { mutableStateMapOf<String, String>() }
    var bodyFatText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf(LocalDate.now().toString()) }

    fun parse(key: String): Double? = values[key]?.toDoubleOrNull()
    val anyValue = BODY_METRICS.any { parse(it.key) != null } || (!isMinor && bodyFatText.toDoubleOrNull() != null)

    AlertDialog(
        onDismissRequest = { if (!submitting) onDismiss() },
        title = { Text("📏 Log measurements") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Unfocused fields need a visible border/fill of their own - the default outline
                // color is too low-contrast against this dialog's background, so every unfocused
                // field looked like flat, unclickable background (only the focused one was visible).
                val fieldColors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                )
                BODY_METRICS.forEach { meta ->
                    OutlinedTextField(
                        value = values[meta.key] ?: "",
                        onValueChange = { new -> values[meta.key] = new.filter { c -> c.isDigit() || c == '.' }.take(6) },
                        label = { Text("${emojiFor(meta.key)} ${meta.label} (${meta.unit})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "${meta.label} in ${meta.unit}" },
                    )
                }
                if (!isMinor) {
                    OutlinedTextField(
                        value = bodyFatText,
                        onValueChange = { new -> bodyFatText = new.filter { c -> c.isDigit() || c == '.' }.take(5) },
                        label = { Text("📊 Body fat % (optional)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Body fat percentage, optional" },
                    )
                }
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it.take(10) },
                    label = { Text("📅 Date (YYYY-MM-DD)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Measurement date" },
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = anyValue && !submitting,
                onClick = {
                    onSave(
                        BodyMetricRequest(
                            measuredAt = dateText.ifBlank { null },
                            weightKg = parse("weightKg"),
                            waistCm = parse("waistCm"),
                            hipCm = parse("hipCm"),
                            chestCm = parse("chestCm"),
                            shoulderCm = parse("shoulderCm"),
                            armCm = parse("armCm"),
                            forearmCm = parse("forearmCm"),
                            thighCm = parse("thighCm"),
                            calfCm = parse("calfCm"),
                            neckCm = parse("neckCm"),
                            bodyFatPct = if (isMinor) null else bodyFatText.toDoubleOrNull(),
                        ),
                    )
                },
            ) { Text(if (submitting) "Saving..." else "Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !submitting) { Text("Cancel") } },
    )
}

@Composable
private fun CaptionDialog(onDismiss: () -> Unit, onConfirm: (String?) -> Unit) {
    var caption by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("📝 Add a note?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("🔒 $CONSENT_LINE", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it.take(80) },
                    label = { Text("Caption (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Optional caption for this photo" },
                )
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(caption) }) { Text("Save photo") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
