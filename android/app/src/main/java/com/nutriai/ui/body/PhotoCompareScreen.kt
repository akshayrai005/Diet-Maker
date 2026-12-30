package com.nutriai.ui.body

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.nutriai.data.AppRepository
import com.nutriai.data.remote.dto.BodyPhotoDto
import com.nutriai.data.remote.dto.BodyPoint
import com.nutriai.ui.theme.Spacing
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

private val Sharp = RoundedCornerShape(0.dp)

data class CompareState(
    val loading: Boolean = true,
    val photos: List<BodyPhotoDto> = emptyList(),
    val measurements: List<BodyPoint> = emptyList(),
    val beforeIdx: Int? = null,
    val afterIdx: Int? = null,
    val error: String? = null,
)

@HiltViewModel
class PhotoCompareViewModel @Inject constructor(
    private val repository: AppRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(CompareState())
    val state: StateFlow<CompareState> = _state.asStateFlow()

    init { load() }

    private fun load() {
        viewModelScope.launch {
            val photos = repository.getBodyPhotos().getOrNull() ?: emptyList()
            val series = repository.getBodySeries().getOrNull()
            _state.value = _state.value.copy(
                loading = false,
                photos = photos.sortedBy { it.measuredAt },
                measurements = series?.points ?: emptyList(),
            )
            if (photos.size >= 2) {
                _state.value = _state.value.copy(beforeIdx = 0, afterIdx = photos.size - 1)
            }
        }
    }

    fun selectBefore(idx: Int) { _state.value = _state.value.copy(beforeIdx = idx) }
    fun selectAfter(idx: Int) { _state.value = _state.value.copy(afterIdx = idx) }
}

@Composable
fun PhotoCompareScreen(vm: PhotoCompareViewModel = hiltViewModel()) {
    val state by vm.state.collectAsState()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Text("📸 Before / After", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        if (state.loading) {
            CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally).padding(Spacing.xl))
            return@Column
        }
        if (state.photos.size < 2) {
            Card(shape = Sharp, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(Spacing.lg).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📷", fontSize = 48.sp)
                    Text("Need at least 2 progress photos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Go to Body → Photos to add them", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            return@Column
        }

        val before = state.beforeIdx?.let { state.photos.getOrNull(it) }
        val after = state.afterIdx?.let { state.photos.getOrNull(it) }

        // Side by side photos
        if (before != null && after != null) {
            Row(Modifier.fillMaxWidth().height(300.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("BEFORE", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFFEF4444))
                    Text(before.measuredAt.take(10), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    AsyncImage(
                        model = before.url ?: before.thumbnailUrl,
                        contentDescription = "Before",
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop,
                    )
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("AFTER", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                    Text(after.measuredAt.take(10), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    AsyncImage(
                        model = after.url ?: after.thumbnailUrl,
                        contentDescription = "After",
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop,
                    )
                }
            }

            // Slider overlay compare
            var sliderMode by remember { mutableStateOf(false) }
            var sliderPos by remember { mutableFloatStateOf(0.5f) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                FilterChip(selected = !sliderMode, onClick = { sliderMode = false }, label = { Text("Side by Side") })
                Spacer(Modifier.width(8.dp))
                FilterChip(selected = sliderMode, onClick = { sliderMode = true }, label = { Text("Slider") })
            }
            if (sliderMode) {
                val screenW = LocalConfiguration.current.screenWidthDp.dp - Spacing.md * 2
                Box(Modifier.fillMaxWidth().height(350.dp).clip(RoundedCornerShape(12.dp))) {
                    AsyncImage(
                        model = after.url ?: after.thumbnailUrl, contentDescription = "After",
                        modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                    )
                    Box(
                        Modifier.fillMaxHeight().fillMaxWidth(sliderPos).clip(RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp))
                    ) {
                        AsyncImage(
                            model = before.url ?: before.thumbnailUrl, contentDescription = "Before",
                            modifier = Modifier.fillMaxSize().width(screenW), contentScale = ContentScale.Crop,
                        )
                    }
                    Box(
                        Modifier.fillMaxHeight().width(3.dp).offset(x = screenW * sliderPos).background(Color.White)
                    )
                }
                Slider(value = sliderPos, onValueChange = { sliderPos = it }, modifier = Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("◀ BEFORE", style = MaterialTheme.typography.labelSmall, color = Color(0xFFEF4444))
                    Text("AFTER ▶", style = MaterialTheme.typography.labelSmall, color = Color(0xFF10B981))
                }
            }

            // Measurement changes
            val beforeDate = before.measuredAt.take(10)
            val afterDate = after.measuredAt.take(10)
            val mBefore = state.measurements.firstOrNull { it.measuredAt.take(10) == beforeDate }
            val mAfter = state.measurements.firstOrNull { it.measuredAt.take(10) == afterDate }

            if (mBefore != null && mAfter != null) {
                Card(shape = Sharp, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("📊 Changes", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        DiffRow("⚖️ Weight", mBefore.weightKg, mAfter.weightKg, "kg", lowerIsBetter = true)
                        DiffRow("📏 Waist", mBefore.waistCm, mAfter.waistCm, "cm", lowerIsBetter = true)
                        DiffRow("💪 Chest", mBefore.chestCm, mAfter.chestCm, "cm", lowerIsBetter = false)
                        DiffRow("💪 Arm", mBefore.armCm, mAfter.armCm, "cm", lowerIsBetter = false)
                        DiffRow("🔱 Shoulder", mBefore.shoulderCm, mAfter.shoulderCm, "cm", lowerIsBetter = false)
                        DiffRow("🤜 Forearm", mBefore.forearmCm, mAfter.forearmCm, "cm", lowerIsBetter = false)
                        DiffRow("🦵 Thigh", mBefore.thighCm, mAfter.thighCm, "cm", lowerIsBetter = false)
                    }
                }
            }
        }

        // Timeline picker
        Text("📅 Select photos to compare:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        Text("Tap a photo for BEFORE, long-press for AFTER", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.photos.indices.toList()) { idx ->
                val photo = state.photos[idx]
                val isBefore = idx == state.beforeIdx
                val isAfter = idx == state.afterIdx
                val borderColor = when {
                    isBefore -> Color(0xFFEF4444)
                    isAfter -> Color(0xFF10B981)
                    else -> Color.Transparent
                }
                Column(
                    Modifier
                        .width(72.dp)
                        .clickable { vm.selectBefore(idx) }
                        .pointerInput(Unit) { detectHorizontalDragGestures { _, _ -> vm.selectAfter(idx) } },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier.size(64.dp).clip(RoundedCornerShape(8.dp))
                            .background(borderColor.copy(alpha = 0.2f))
                    ) {
                        AsyncImage(
                            model = photo.thumbnailUrl ?: photo.url,
                            contentDescription = photo.measuredAt.take(10),
                            modifier = Modifier.fillMaxSize().padding(2.dp).clip(RoundedCornerShape(6.dp)),
                            contentScale = ContentScale.Crop,
                        )
                    }
                    Text(
                        photo.measuredAt.takeLast(5),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        color = if (isBefore || isAfter) borderColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (isBefore) Text("B", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEF4444))
                    if (isAfter) Text("A", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                }
            }
        }
    }
}

@Composable
private fun DiffRow(emoji: String, before: Double?, after: Double?, unit: String, lowerIsBetter: Boolean) {
    if (before == null || after == null) return
    val diff = after - before
    val improved = if (lowerIsBetter) diff < 0 else diff > 0
    val color = if (improved) Color(0xFF10B981) else if (diff == 0.0) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFFEF4444)
    val arrow = if (diff > 0) "↑" else if (diff < 0) "↓" else "→"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(emoji, style = MaterialTheme.typography.bodyMedium)
        Text("${String.format("%.1f", before)} $unit", style = MaterialTheme.typography.bodySmall)
        Text("→", style = MaterialTheme.typography.bodySmall)
        Text("${String.format("%.1f", after)} $unit", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
        Text("$arrow ${String.format("%.1f", kotlin.math.abs(diff))}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = color)
    }
}
