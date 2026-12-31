package com.veda.vedahostelstudents.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.veda.vedahostelstudents.R
import com.veda.vedahostelstudents.ui.theme.LocalVedaColors

private val AuthEase = CubicBezierEasing(.22f, .75f, .18f, 1f)
private val LocalAuthEntrance = staticCompositionLocalOf<() -> Float> { { 1f } }

/** Authentication-only palette: never changes the approved dashboard theme. */
@Composable
internal fun FluidAuthTheme(content: @Composable () -> Unit) {
    val entrance = remember { Animatable(0f) }
    LaunchedEffect(Unit) { entrance.animateTo(1f, tween(460, easing = AuthEase)) }
    val progress = remember { { entrance.value } }
    val current = LocalVedaColors.current
    val dark = current.isDark
    val canvas = if (dark) Color(0xFF140D23) else Color(0xFFFAF5F0)
    val surface = if (dark) Color(0xFF241B35) else Color(0xFFFFFBF8)
    val ink = if (dark) Color(0xFFF7F0FF) else Color(0xFF2C1938)
    val muted = if (dark) Color(0xFFC3B6D0) else Color(0xFF685670)
    val accent = if (dark) Color(0xFFCFACFF) else Color(0xFF63318A)
    val border = if (dark) Color(0xFF685477) else Color(0xFFAD9BB3)
    val palette = current.copy(canvas = canvas, surface = surface, raised = if (dark) Color(0xFF332345) else Color(0xFFEDE2F3),
        ink = ink, muted = muted, primary = accent, secondary = accent, border = border,
        accentSoft = if (dark) Color(0xFF3B2852) else Color(0xFFE8D9F1))
    CompositionLocalProvider(LocalVedaColors provides palette, LocalAuthEntrance provides progress) {
        MaterialTheme(colorScheme = MaterialTheme.colorScheme.copy(
            background = canvas, surface = surface, surfaceVariant = palette.raised,
            onBackground = ink, onSurface = ink, onSurfaceVariant = muted, primary = accent,
            onPrimary = if (dark) Color(0xFF251336) else Color.White, outline = border
        ), content = content)
    }
}

/** Cached paths, no continuous animation or large background bitmaps. */
@Composable
internal fun Modifier.fluidAuthBackground(compact: Boolean = false): Modifier {
    val entrance = LocalAuthEntrance.current
    val bend by animateFloatAsState(if (compact) .80f else 1f, tween(440, easing = AuthEase), label = "authCurve")
    val dark = MaterialTheme.colorScheme.background.red < 0.4f
    val base = MaterialTheme.colorScheme.background
    val layer = if (dark) Color(0xFF342050) else Color(0xFFE9DAF0)
    val upper = if (dark) Color(0xFF201235) else Color(0xFFF1E4F3)
    val edge = if (dark) Color(0xFF8760B5) else Color(0xFFD18B82)
    return drawWithCache {
        val w = size.width
        val h = size.height
        val progress = entrance().coerceIn(0f, 1f)
        val top = minOf(h * 0.52f, 310.dp.toPx()) * bend * (.68f + .32f * progress)
        val wave = 1f - progress
        val lower = minOf(h * 0.13f, 84.dp.toPx())
        val silhouette = Path().apply {
            moveTo(0f, 0f); lineTo(w, 0f); lineTo(w, top * .68f)
            cubicTo(w * (.74f - .08f * wave), top * (1.05f + .18f * wave), w * (.38f + .12f * wave), top * (.62f - .20f * wave), 0f, top)
            close()
        }
        val upperSilhouette = Path().apply {
            moveTo(0f, 0f); lineTo(w, 0f); lineTo(w, top * .23f)
            cubicTo(w * .7f, top * .54f, w * .23f, top * .08f, 0f, top * .53f)
            close()
        }
        val ridge = Path().apply {
            moveTo(0f, top)
            cubicTo(w * (.38f + .12f * wave), top * (.62f - .20f * wave), w * (.74f - .08f * wave), top * (1.05f + .18f * wave), w, top * .68f)
        }
        val bottom = Path().apply {
            moveTo(0f, h); lineTo(w, h); lineTo(w, h - lower)
            cubicTo(w * .67f, h - lower * .1f, w * .22f, h - lower * .56f, 0f, h - lower * .2f)
            close()
        }
        val gradient = Brush.verticalGradient(listOf(layer, upper), endY = top.coerceAtLeast(1f))
        onDrawBehind {
            drawRect(base)
            drawPath(silhouette, gradient)
            drawPath(upperSilhouette, upper)
            drawPath(ridge, edge.copy(alpha = .52f), style = Stroke(width = 1.5.dp.toPx()))
            drawPath(bottom, layer.copy(alpha = .48f))
        }
    }
}

/** Actual shipped artwork and logo, not a flattened mockup. */
@Composable
internal fun FluidAuthHeader(compact: Boolean = false) {
    val dark = MaterialTheme.colorScheme.background.red < .4f
    val engraving = if (dark) MaterialTheme.colorScheme.primary.copy(alpha = .72f)
        else MaterialTheme.colorScheme.onBackground.copy(alpha = .56f)
    val entrance = LocalAuthEntrance.current
    val artHeight by animateDpAsState(if (compact) 72.dp else 112.dp, tween(440, easing = AuthEase), label = "authArt")
    val logoSize by animateDpAsState(if (compact) 54.dp else 70.dp, tween(440, easing = AuthEase), label = "authLogo")
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Image(painterResource(R.drawable.veda_facade), contentDescription = null,
            modifier = Modifier.fillMaxWidth(.92f).height(artHeight).graphicsLayer {
                val p = entrance()
                alpha = .45f + .55f * p
                translationY = -18.dp.toPx() * (1f - p)
            },
            contentScale = ContentScale.Fit, colorFilter = ColorFilter.tint(engraving))
        Spacer(Modifier.height(6.dp))
        Image(painterResource(R.drawable.ic_veda_logo), contentDescription = null,
            modifier = Modifier.size(logoSize).graphicsLayer {
                val p = entrance()
                scaleX = .84f + .16f * p; scaleY = scaleX
                translationY = 10.dp.toPx() * (1f - p)
            },
            contentScale = ContentScale.Fit)
        Spacer(Modifier.height(8.dp))
        Text("VEDA Residence", fontWeight = FontWeight.Bold,
            fontSize = 22.sp, color = MaterialTheme.colorScheme.onBackground)
    }
}

/** Finite, cancellable entrance motion. Compose respects the animator duration scale. */
@Composable
internal fun FluidAuthForm(mode: Any = Unit, content: @Composable ColumnScope.() -> Unit) {
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(mode) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, tween(460, easing = AuthEase))
    }
    Column(Modifier.fillMaxWidth().graphicsLayer {
        val p = reveal.value
        alpha = .20f + .80f * p
        translationY = (1f - p) * 32.dp.toPx()
        transformOrigin = TransformOrigin(.5f, 0f)
        scaleX = .97f + .03f * p
        scaleY = scaleX
    }, content = content)
}

/** Auth CTA owns exactly one click target and provides subtle press feedback. */
@Composable
internal fun FluidAuthButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && enabled && !isLoading) .955f else 1f,
        if (pressed) tween(95, easing = FastOutSlowInEasing) else spring(dampingRatio = .82f, stiffness = 520f), label = "authPress")
    val view = LocalView.current
    val dark = MaterialTheme.colorScheme.background.red < .4f
    val fill = if (dark) Color(0xFF7642A7) else MaterialTheme.colorScheme.primary
    Button(
        onClick = { view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); onClick() },
        modifier = modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp).graphicsLayer {
            scaleX = scale; scaleY = scale
        },
        enabled = enabled && !isLoading, interactionSource = source,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = fill, contentColor = Color.White)
    ) {
        if (isLoading) {
            CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
            Spacer(Modifier.width(10.dp))
        } else if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontWeight = FontWeight.SemiBold)
        if (!isLoading && trailingIcon != null) {
            Spacer(Modifier.width(8.dp))
            Icon(trailingIcon, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
internal fun FluidAuthSecondary(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    OutlinedButton(onClick = onClick, enabled = enabled,
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
        shape = RoundedCornerShape(14.dp)) {
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}


// Floating labels remain visible after typing; field layout is compact and IME-safe.
@Composable
internal fun FluidAuthField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    errorMessage: String? = null,
    isError: Boolean = errorMessage != null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val colors = MaterialTheme.colorScheme
    OutlinedTextField(
        value = value, onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = label?.let { value -> { Text(value) } },
        placeholder = placeholder?.takeIf { it.isNotBlank() }?.let { value -> { Text(value) } },
        leadingIcon = leadingIcon, trailingIcon = trailingIcon,
        enabled = enabled, maxLines = maxLines, keyboardActions = keyboardActions,
        singleLine = singleLine, isError = isError,
        supportingText = errorMessage?.let { message -> { Text(message) } },
        visualTransformation = visualTransformation, keyboardOptions = keyboardOptions,
        shape = RoundedCornerShape(13.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.surface,
            unfocusedContainerColor = colors.surface.copy(alpha = .78f),
            disabledContainerColor = colors.surface.copy(alpha = .62f),
            focusedBorderColor = colors.primary,
            unfocusedBorderColor = colors.outline,
            focusedLabelColor = colors.primary,
            unfocusedLabelColor = colors.onSurfaceVariant,
            focusedTextColor = colors.onSurface,
            unfocusedTextColor = colors.onSurface,
            cursorColor = colors.primary
        )
    )
}
