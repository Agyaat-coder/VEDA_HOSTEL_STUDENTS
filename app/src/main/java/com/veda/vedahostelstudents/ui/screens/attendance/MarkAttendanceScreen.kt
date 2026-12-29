package com.veda.vedahostelstudents.ui.screens.attendance

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.veda.vedahostelstudents.data.model.AttendanceSession
import com.veda.vedahostelstudents.data.model.AttendanceStatus
import com.veda.vedahostelstudents.ui.components.*
import com.veda.vedahostelstudents.ui.theme.VedaTheme

@Composable
fun MarkAttendanceScreen(
    session: AttendanceSession,
    onBack: () -> Unit,
    onMarkAttendance: (AttendanceStatus) -> Unit = {},
    saving: Boolean = false
) {
    var confirm by remember(session.id) { mutableStateOf(false) }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            TextButton(onClick = onBack, enabled = !saving) { Text("‹  Back") }
            Text("Attendance", style = VedaTheme.typography.screenTitle)
            Text(listOf(session.hostelName, session.dateText).filter { it.isNotBlank() }.joinToString(" · "))
            PremiumSession(session.title, "${session.startTimeText} – ${session.endTimeText}", true) {
                PremiumAction(if (saving) "Saving…" else "Mark present", !saving) {
                    onMarkAttendance(AttendanceStatus.PRESENT)
                }
                TextButton(onClick = { confirm = true }, enabled = !saving, modifier = Modifier.fillMaxWidth()) {
                    Text("Mark absent", color = androidx.compose.ui.graphics.Color.White)
                }
            }
            Text("You can only mark attendance once per session.")
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Mark yourself absent?") },
        text = { Text("You cannot change this after saving.") },
        confirmButton = { TextButton(onClick = {
            confirm = false
            onMarkAttendance(AttendanceStatus.ABSENT)
        }) { Text("Mark absent") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } }
    )
}
