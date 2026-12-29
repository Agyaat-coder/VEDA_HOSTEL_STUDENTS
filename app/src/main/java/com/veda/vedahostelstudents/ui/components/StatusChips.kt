package com.veda.vedahostelstudents.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.veda.vedahostelstudents.data.model.AttendanceStatus

@Composable
fun StatusChip(
    status: AttendanceStatus,
    modifier: Modifier = Modifier
) {
    val (style, text) = when (status) {
        AttendanceStatus.PRESENT -> VedaStatusStyle.PRESENT to "Present"
        AttendanceStatus.ABSENT -> VedaStatusStyle.ABSENT to "Absent"
        AttendanceStatus.NOT_MARKED -> VedaStatusStyle.NOT_MARKED to "Unmarked"
    }

    VedaStatusBadge(
        text = text,
        style = style,
        modifier = modifier
    )
}
