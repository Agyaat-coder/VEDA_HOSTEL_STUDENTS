package com.veda.vedahostelstudents.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

// ==============================================================================
// VEDA MOTION & ANIMATION TOKENS
// ==============================================================================

object VedaMotion {
    // Duration Tokens
    const val DurationFast = 100 // Press feedback, ripples
    const val DurationStandard = 200 // Tabs, color changes, crossfades
    const val DurationSlow = 280 // Screen transitions, dialogs

    // Easing Tokens
    val EasingStandard = FastOutSlowInEasing
    val EasingEmphasized = LinearOutSlowInEasing

    // Animation Specs
    val FastSpec = tween<Float>(durationMillis = DurationFast, easing = EasingStandard)
    val StandardSpec = tween<Float>(durationMillis = DurationStandard, easing = EasingStandard)
    val SlowSpec = tween<Float>(durationMillis = DurationSlow, easing = EasingEmphasized)
}

/**
 * Reusable press feedback modifier (`vedaPressable`).
 * Provides subtle scale feedback (1.0 -> 0.955 -> 1.0) on tap over 100ms
 * without delaying click callbacks or altering card dimensions.
 */
fun Modifier.vedaPressable(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.955f else 1.0f,
        animationSpec = if (isPressed) VedaMotion.FastSpec else spring(dampingRatio = .82f, stiffness = 520f),
        label = "pressScale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}
