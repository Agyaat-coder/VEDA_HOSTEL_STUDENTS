package com.veda.vedahostelstudents.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.veda.vedahostelstudents.ui.theme.VedaAbsent
import com.veda.vedahostelstudents.ui.theme.VedaAbsentSoft
import com.veda.vedahostelstudents.ui.theme.VedaError
import com.veda.vedahostelstudents.ui.theme.VedaErrorSoft
import com.veda.vedahostelstudents.ui.theme.VedaNotMarked
import com.veda.vedahostelstudents.ui.theme.VedaNotMarkedSoft
import com.veda.vedahostelstudents.ui.theme.VedaPresent
import com.veda.vedahostelstudents.ui.theme.VedaPresentSoft
import com.veda.vedahostelstudents.ui.theme.VedaShapesInstance
import com.veda.vedahostelstudents.ui.theme.VedaSuccess
import com.veda.vedahostelstudents.ui.theme.VedaSuccessSoft
import com.veda.vedahostelstudents.ui.theme.VedaTheme
import com.veda.vedahostelstudents.ui.theme.VedaWarning
import com.veda.vedahostelstudents.ui.theme.VedaWarningSoft

enum class VedaStatusStyle {
    PRESENT,
    ABSENT,
    NOT_MARKED,
    SUCCESS,
    WARNING,
    ERROR
}

@Composable
fun VedaStatusBadge(
    text: String,
    style: VedaStatusStyle,
    modifier: Modifier = Modifier
) {
    val (bgColor, textColor) = when (style) {
        VedaStatusStyle.PRESENT -> VedaPresentSoft to VedaPresent
        VedaStatusStyle.ABSENT -> VedaAbsentSoft to VedaAbsent
        VedaStatusStyle.NOT_MARKED -> VedaNotMarkedSoft to VedaNotMarked
        VedaStatusStyle.SUCCESS -> VedaSuccessSoft to VedaSuccess
        VedaStatusStyle.WARNING -> VedaWarningSoft to VedaWarning
        VedaStatusStyle.ERROR -> VedaErrorSoft to VedaError
    }

    VedaCustomStatusBadge(
        text = text,
        backgroundColor = bgColor,
        textColor = textColor,
        modifier = modifier
    )
}

@Composable
fun VedaCustomStatusBadge(
    text: String,
    backgroundColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(VedaShapesInstance.chip)
            .background(backgroundColor)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = VedaTheme.typography.caption,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}
