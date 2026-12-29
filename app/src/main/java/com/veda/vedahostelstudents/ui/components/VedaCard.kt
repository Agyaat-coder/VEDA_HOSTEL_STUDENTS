package com.veda.vedahostelstudents.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.veda.vedahostelstudents.ui.theme.VedaShapesInstance
import com.veda.vedahostelstudents.ui.theme.VedaSpacingInstance
import com.veda.vedahostelstudents.ui.theme.VedaSurface
import com.veda.vedahostelstudents.ui.theme.vedaPressable

@Composable
fun VedaCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    backgroundColor: Color = VedaSurface,
    borderColor: Color? = null,
    borderWidth: Dp = 1.dp,
    shape: Shape = VedaShapesInstance.card,
    contentPadding: Dp = VedaSpacingInstance.cardPadding,
    content: @Composable BoxScope.() -> Unit
) {
    val borderStroke = borderColor?.let { BorderStroke(borderWidth, it) }

    Surface(
        modifier = modifier,
        shape = shape,
        color = backgroundColor,
        border = borderStroke,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        val clickModifier = if (onClick != null) {
            Modifier.vedaPressable(onClick = onClick)
        } else {
            Modifier
        }

        Box(
            modifier = Modifier
                .clip(shape)
                .then(clickModifier)
                .padding(contentPadding),
            content = content
        )
    }
}
