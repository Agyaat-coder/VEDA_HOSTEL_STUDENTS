package com.veda.vedahostelstudents.ui.theme

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

// ==============================================================================
// SHAPE SYSTEM (EXACT REFERENCE SPECS - PAGE 46)
// Radii: 12dp chips · 16dp fields · 24dp cards · 32dp devices / dialogs
// ==============================================================================

data class VedaShapes(
    val small: CornerBasedShape = RoundedCornerShape(12.dp),
    val medium: CornerBasedShape = RoundedCornerShape(16.dp),
    val large: CornerBasedShape = RoundedCornerShape(20.dp),
    val card: CornerBasedShape = RoundedCornerShape(24.dp), // 24dp cards (Page 44, 45, 46)
    val button: CornerBasedShape = RoundedCornerShape(16.dp),
    val input: CornerBasedShape = RoundedCornerShape(16.dp), // 16dp fields (Page 46)
    val chip: CornerBasedShape = RoundedCornerShape(12.dp), // 12dp chips (Page 46)
    val dialog: CornerBasedShape = RoundedCornerShape(32.dp), // 32dp dialogs (Page 46)
    val bottomSheet: CornerBasedShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
)

val LocalVedaShapes = staticCompositionLocalOf { VedaShapes() }

val VedaShapesInstance = VedaShapes()

val MaterialShapes = Shapes(
    small = VedaShapesInstance.small,
    medium = VedaShapesInstance.medium,
    large = VedaShapesInstance.large
)
