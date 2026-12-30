package com.nutriai.ui.common

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.delay

@Composable
fun FadeSlideIn(
    index: Int = 0,
    delayPerItem: Long = 50L,
    content: @Composable () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(index * delayPerItem)
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(300)) + slideInVertically(tween(300)) { it / 4 },
    ) {
        content()
    }
}

@Composable
fun ScaleIn(
    index: Int = 0,
    delayPerItem: Long = 60L,
    content: @Composable () -> Unit,
) {
    val scale = remember { Animatable(0.8f) }
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index * delayPerItem)
        scale.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
    }
    LaunchedEffect(Unit) {
        delay(index * delayPerItem)
        alpha.animateTo(1f, tween(200))
    }
    Box(Modifier.scale(scale.value).alpha(alpha.value)) { content() }
}

@Composable
fun PulseOnChange(
    key: Any,
    content: @Composable () -> Unit,
) {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(key) {
        scale.animateTo(1.15f, tween(100))
        scale.animateTo(1f, spring(Spring.DampingRatioMediumBouncy))
    }
    Box(Modifier.scale(scale.value)) { content() }
}

@Composable
fun AnimatedCounter(
    targetValue: Float,
    durationMs: Int = 800,
    content: @Composable (Float) -> Unit,
) {
    val animatedValue by animateFloatAsState(
        targetValue = targetValue,
        animationSpec = tween(durationMs, easing = FastOutSlowInEasing),
        label = "counter",
    )
    content(animatedValue)
}

@Composable
fun performHaptic(type: HapticType = HapticType.Click) {
    val view = LocalView.current
    LaunchedEffect(Unit) {
        val constant = when (type) {
            HapticType.Click -> HapticFeedbackConstants.CONTEXT_CLICK
            HapticType.Success -> if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.CONTEXT_CLICK
            HapticType.Error -> if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
            HapticType.Toggle -> HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(constant)
    }
}

enum class HapticType { Click, Success, Error, Toggle }

@Composable
fun hapticClick(): () -> Unit {
    val view = LocalView.current
    return { view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK) }
}

@Composable
fun hapticSuccess(): () -> Unit {
    val view = LocalView.current
    return {
        val c = if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.CONTEXT_CLICK
        view.performHapticFeedback(c)
    }
}

fun Modifier.animateListItem() = this.animateContentSize(spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMedium))

@Composable
fun StaggeredColumn(
    itemCount: Int,
    modifier: Modifier = Modifier,
    delayPerItem: Long = 50L,
    content: @Composable (Int) -> Unit,
) {
    androidx.compose.foundation.layout.Column(modifier) {
        repeat(itemCount) { index ->
            FadeSlideIn(index = index, delayPerItem = delayPerItem) {
                content(index)
            }
        }
    }
}
