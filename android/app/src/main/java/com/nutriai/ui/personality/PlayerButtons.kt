package com.nutriai.ui.personality

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * One button of a player control row. The default button padding is 24dp a side, which leaves a four-button row
 * only enough room to break "Back" into "Bac / k", so these use 4dp, a fixed height and a single line.
 */
@Composable
internal fun RowScope.PlayerButton(label: String, primary: Boolean = false, weight: Float = 1f, onClick: () -> Unit) {
    val modifier = Modifier.weight(weight).height(46.dp)
    val padding = PaddingValues(horizontal = 4.dp)
    if (primary) {
        Button(onClick = onClick, modifier = modifier, contentPadding = padding) {
            Text(label, maxLines = 1, softWrap = false, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    } else {
        OutlinedButton(onClick = onClick, modifier = modifier, contentPadding = padding) {
            Text(label, maxLines = 1, softWrap = false, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
