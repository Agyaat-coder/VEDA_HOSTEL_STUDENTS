package com.veda.vedahostelstudents.ui.screens.attendance

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.veda.vedahostelstudents.data.model.AttendanceStatus
import com.veda.vedahostelstudents.ui.components.*
import com.veda.vedahostelstudents.ui.theme.VedaTheme

@Composable
fun AttendanceSuccessScreen(
    sessionTitle: String,
    dateTimeText: String,
    status: AttendanceStatus?,
    onViewInActivity: () -> Unit,
    onBackToHome: () -> Unit
) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Text("Attendance recorded", style = VedaTheme.typography.screenTitle)
            PremiumGroup(sessionTitle) {
                if (status != null) StatusChip(status)
                Text(dateTimeText, Modifier.padding(vertical = 12.dp))
            }
            Button(onClick = onViewInActivity, modifier = Modifier.fillMaxWidth()) { Text("View history") }
            TextButton(onClick = onBackToHome, modifier = Modifier.fillMaxWidth()) { Text("Back to Today") }
        }
    }
}
