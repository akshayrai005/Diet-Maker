package com.nutriai.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver

/**
 * Drop-in replacement for material3 Card used by every screen.
 *
 * A Card with a see-through fill (e.g. Color.copy(alpha = 0.08f)) and an elevation lets its own drop shadow show
 * through the fill, which reads as a thick grey "halo" border. Here any translucent container colour is first
 * composited onto the theme surface so the card is always opaque: same tint, no halo, shadow stays underneath.
 */
@Composable
private fun solidColors(colors: CardColors): CardColors {
    val c = colors.containerColor
    if (c.alpha >= 0.999f) return colors
    return CardDefaults.cardColors(
        containerColor = c.compositeOver(MaterialTheme.colorScheme.surface),
        contentColor = colors.contentColor,
        disabledContainerColor = colors.disabledContainerColor,
        disabledContentColor = colors.disabledContentColor,
    )
}

@Composable
fun Card(
    modifier: Modifier = Modifier,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.cardColors(),
    elevation: CardElevation = CardDefaults.cardElevation(),
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    androidx.compose.material3.Card(modifier, shape, solidColors(colors), elevation, border, content)
}

@Composable
fun Card(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.cardColors(),
    elevation: CardElevation = CardDefaults.cardElevation(),
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    androidx.compose.material3.Card(onClick, modifier, enabled, shape, solidColors(colors), elevation, border, null, content)
}
