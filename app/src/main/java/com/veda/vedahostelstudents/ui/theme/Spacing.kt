package com.veda.vedahostelstudents.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// ==============================================================================
// SPACING SYSTEM (EXACT REFERENCE SPECS - PAGE 46)
// ==============================================================================

data class VedaSpacing(
    // Base Grid Scale: 4 · 8 · 12 · 16 · 24 · 32 · 48 dp
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
    val xxxl: Dp = 48.dp,

    // Layout Insets
    val screenPaddingHorizontal: Dp = 24.dp, // Content inset 24dp (Page 46)
    val screenPaddingVertical: Dp = 24.dp,
    val cardPadding: Dp = 20.dp,
    val sectionSpacing: Dp = 16.dp,
    val iconTextSpacing: Dp = 8.dp,
    val buttonSpacing: Dp = 12.dp,
    val listSpacing: Dp = 12.dp
)

val LocalVedaSpacing = staticCompositionLocalOf { VedaSpacing() }

val VedaSpacingInstance = VedaSpacing()
