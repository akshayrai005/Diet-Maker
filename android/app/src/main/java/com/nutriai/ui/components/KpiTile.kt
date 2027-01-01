package com.nutriai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The one KPI tile used across the app: opaque light-to-tint gradient, coloured drop shadow (reads as raised),
 * a soft highlight rim, emoji badge, label and a bold coloured value. No outline, no translucent fill, so no halo.
 * Pass Modifier.weight(1f) (Row / FlowRow) or Modifier.fillMaxWidth() to control its width.
 */
@Composable
fun KpiTile(
    emoji: String,
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
    sub: String? = null,
) {
    val shape = RoundedCornerShape(16.dp)
    val tint = color.copy(alpha = 0.18f).compositeOver(Color.White)
    Box(
        modifier
            .shadow(10.dp, shape, ambientColor = color.copy(alpha = 0.30f), spotColor = color.copy(alpha = 0.50f))
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color.White, tint))),
    ) {
        // thin top highlight gives the raised look
        Box(Modifier.fillMaxWidth().height(2.dp).background(Color.White.copy(alpha = 0.9f)))
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(color.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) { Text(emoji, fontSize = 17.sp) }
                Text(
                    label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF4B5563), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = color, maxLines = 1)
            if (sub != null) {
                Spacer(Modifier.height(2.dp))
                Text(sub, style = MaterialTheme.typography.labelSmall, color = Color(0xFF6B7280), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** The raised 3D surface behind every KPI: opaque gradient, coloured shadow, top highlight. Put any content inside. */
@Composable
fun KpiSurface(color: Color, modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val tint = color.copy(alpha = 0.18f).compositeOver(Color.White)
    Box(
        modifier
            .shadow(10.dp, shape, ambientColor = color.copy(alpha = 0.30f), spotColor = color.copy(alpha = 0.50f))
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color.White, tint))),
    ) {
        Box(Modifier.fillMaxWidth().height(2.dp).background(Color.White.copy(alpha = 0.9f)))
        Column(Modifier.fillMaxWidth(), content = content)
    }
}

/** Small centred 3D KPI for dense 3-per-row grids (Home calorie/macro cells). */
@Composable
fun KpiTileCompact(emoji: String, label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    KpiSurface(color, modifier) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji, fontSize = 16.sp)
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = color, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF4B5563), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}