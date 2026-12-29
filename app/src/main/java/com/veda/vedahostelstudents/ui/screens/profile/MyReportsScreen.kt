package com.veda.vedahostelstudents.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.veda.vedahostelstudents.data.repository.ReportSnapshot
import com.veda.vedahostelstudents.data.repository.StudentReportTracking
import com.veda.vedahostelstudents.data.repository.TrackedReport
import com.veda.vedahostelstudents.ui.components.LoadingRows
import com.veda.vedahostelstudents.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun MyReportsScreen(hostelId: String, studentId: String, onBack: () -> Unit, onReport: () -> Unit) {
    var attempt by remember(hostelId, studentId) { mutableIntStateOf(0) }
    val state by key(hostelId, studentId, attempt) {
        val flow = remember { StudentReportTracking.observe(hostelId, studentId) }
        flow.collectAsState(initial = ReportSnapshot())
    }
    var expanded by remember(hostelId, studentId) { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().background(VedaCanvas)
        .statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = VedaInk) }
            Text("My reports", style = VedaTheme.typography.screenTitle, color = VedaInk)
        }
        Text("Follow updates on issues you’ve reported to the hostel.",
            style = VedaTheme.typography.bodySecondary, color = VedaMuted,
            modifier = Modifier.padding(vertical = 12.dp))
        when {
            state.loading -> LoadingRows("Loading your reports")
            state.error != null -> {
                Text(state.error.orEmpty(), color = VedaInk)
                TextButton(onClick = { attempt++ }) { Text("Retry") }
            }
            else -> {
                if (state.fromCache || state.pendingWrites) {
                    Text("Showing saved information. Updates may be delayed.", color = VedaMuted,
                        style = VedaTheme.typography.caption, modifier = Modifier.padding(bottom = 4.dp))
                    TextButton(onClick = { attempt++ }) { Text("Refresh") }
                }
                if (state.reports.isEmpty()) {
                    Text(if (state.fromCache) "No saved reports on this device." else "You haven’t submitted any reports yet.",
                        color = VedaInk, modifier = Modifier.padding(vertical = 16.dp))
                } else {
                    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)) {
                        items(state.reports, key = { it.id }) { report ->
                            ReportCard(report, expanded == report.id) {
                                expanded = if (expanded == report.id) null else report.id
                            }
                        }
                    }
                }
                Button(onClick = onReport, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Report a problem")
                }
            }
        }
    }
}

@Composable
private fun ReportCard(report: TrackedReport, expanded: Boolean, onClick: () -> Unit) {
    val step = when (report.status.uppercase(Locale.ROOT)) {
        "OPEN" -> 0
        "IN_PROGRESS" -> 1
        "RESOLVED" -> 2
        else -> -1
    }
    val label = when (step) {
        0 -> "Open"
        1 -> "In progress"
        2 -> "Resolved"
        else -> "Status unavailable"
    }
    Surface(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = VedaShapesInstance.card,
        color = VedaSurface, border = androidx.compose.foundation.BorderStroke(1.dp, VedaBorder)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text(report.category, Modifier.weight(1f), style = VedaTheme.typography.sectionTitle, color = VedaInk)
                Text(label, color = if (step == 2) VedaPresent else VedaPrimary,
                    fontWeight = FontWeight.SemiBold, style = VedaTheme.typography.caption)
            }
            Text(report.description, color = VedaMuted, maxLines = if (expanded) Int.MAX_VALUE else 2,
                style = VedaTheme.typography.bodySecondary)
            report.createdAt?.let {
                Text("Submitted ${SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(it)}",
                    color = VedaMuted, style = VedaTheme.typography.caption)
            }
            if (expanded && step >= 0) {
                HorizontalDivider(color = VedaBorder)
                Text("Current status · $label", color = VedaPrimary,
                    fontWeight = FontWeight.SemiBold, style = VedaTheme.typography.bodySecondary)
                Text(when (step) {
                    0 -> "Your report is waiting for the hostel team."
                    1 -> "The hostel team has marked this report as in progress."
                    else -> "The hostel team has marked this report as resolved."
                }, color = VedaMuted, style = VedaTheme.typography.bodySecondary)
                if (step > 0) report.updatedAt?.let {
                    Text("Updated ${SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(it)}",
                        color = VedaMuted, style = VedaTheme.typography.caption)
                }
            }
            Text(if (expanded) "Show less" else "View progress", color = VedaPrimary,
                style = VedaTheme.typography.caption)
        }
    }
}
