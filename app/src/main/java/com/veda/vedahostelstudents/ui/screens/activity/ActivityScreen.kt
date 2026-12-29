package com.veda.vedahostelstudents.ui.screens.activity
import com.veda.vedahostelstudents.data.repository.StudentAttendanceRepository
import androidx.compose.material3.pulltorefresh.PullToRefreshBox

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.veda.vedahostelstudents.data.model.AttendanceRecord
import com.veda.vedahostelstudents.data.model.AttendanceSessionType
import com.veda.vedahostelstudents.ui.components.SegmentedControl
import com.veda.vedahostelstudents.ui.components.StatusChip
import com.veda.vedahostelstudents.ui.components.VedaCard
import com.veda.vedahostelstudents.ui.components.VedaEmptyState
import com.veda.vedahostelstudents.ui.components.VedaErrorState
import com.veda.vedahostelstudents.ui.components.VedaLoadingState
import com.veda.vedahostelstudents.ui.theme.VedaAccentSoft
import com.veda.vedahostelstudents.ui.theme.VedaBorder
import com.veda.vedahostelstudents.ui.theme.VedaCanvas
import com.veda.vedahostelstudents.ui.theme.VedaInk
import com.veda.vedahostelstudents.ui.theme.VedaMuted
import com.veda.vedahostelstudents.ui.theme.VedaPrimary
import com.veda.vedahostelstudents.ui.theme.VedaShapesInstance
import com.veda.vedahostelstudents.ui.theme.VedaSpacingInstance
import com.veda.vedahostelstudents.ui.theme.VedaSurface
import com.veda.vedahostelstudents.ui.theme.VedaTheme

@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
fun ActivityScreen(
    attendanceHistory: List<AttendanceRecord>,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onViewAllAttendance: () -> Unit = {}
) {
    val filters = remember { listOf("All", "Morning", "Evening") }
    var selectedFilterIndex by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(0) }

    val filteredList = when (selectedFilterIndex) {
        1 -> attendanceHistory.filter { it.sessionType == AttendanceSessionType.MORNING }
        2 -> attendanceHistory.filter { it.sessionType == AttendanceSessionType.EVENING }
        else -> attendanceHistory
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VedaCanvas)
            .padding(horizontal = VedaSpacingInstance.screenPaddingHorizontal)
    ) {
        Spacer(modifier = Modifier.height(VedaSpacingInstance.xs))

        // Screen Header & Subtitle (Pages 27 & 33)
        Column(modifier = Modifier.padding(vertical = VedaSpacingInstance.md)) {
            Text(
                text = "Activity",
                style = VedaTheme.typography.screenTitle,
                color = VedaInk
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Your hostel attendance",
                style = VedaTheme.typography.bodySecondary,
                color = VedaMuted
            )
        }

        // Segmented Control Filters (All, Morning, Evening)
        SegmentedControl(
            items = filters,
            selectedIndex = selectedFilterIndex,
            onSegmentSelected = { selectedFilterIndex = it },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(VedaSpacingInstance.lg))

        if (errorMessage != null && attendanceHistory.isNotEmpty()) {
            androidx.compose.material3.TextButton(onClick = StudentAttendanceRepository::retryHistory) {
                Text("Refresh failed · Retry")
            }
        }
        PullToRefreshBox(
            isRefreshing = isLoading && attendanceHistory.isNotEmpty(),
            onRefresh = StudentAttendanceRepository::retryHistory,
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            when {
                // STATE 1: LOADING
                isLoading && attendanceHistory.isEmpty() -> {
                    com.veda.vedahostelstudents.ui.components.LoadingRows("Loading attendance journal")
                }

                // STATE 2: ERROR
                errorMessage != null && attendanceHistory.isEmpty() -> {
                    VedaErrorState(
                        title = "Let's try that again",
                        message = errorMessage,
                        onRetryClick = StudentAttendanceRepository::retryHistory
                    )
                }

                // STATE 3: EMPTY JOURNAL
                filteredList.isEmpty() -> {
                    VedaEmptyState(
                        title = if (attendanceHistory.isEmpty()) "No attendance yet" else "No ${filters[selectedFilterIndex].lowercase()} records",
                        message = if (attendanceHistory.isEmpty()) "Your first recorded session will appear here." else "Select All to see your other sessions.",
                        icon = Icons.AutoMirrored.Filled.EventNote
                    )
                }

                // STATE 4: ATTENDANCE TIMELINE JOURNAL (COMPACT COMPOSITION)
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(VedaSpacingInstance.sm)
                    ) {
                        item {
                            val present = filteredList.count { it.status == com.veda.vedahostelstudents.data.model.AttendanceStatus.PRESENT }
                            val absent = filteredList.count { it.status == com.veda.vedahostelstudents.data.model.AttendanceStatus.ABSENT }
                            androidx.compose.material3.Surface(
                                shape = VedaShapesInstance.large,
                                color = androidx.compose.ui.graphics.Color(0xFF101451),
                                contentColor = androidx.compose.ui.graphics.Color.White
                            ) {
                                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                                    Text("${filteredList.size} sessions", style = VedaTheme.typography.sectionTitle)
                                    Spacer(Modifier.height(6.dp))
                                    Text("$present present  ·  $absent absent  ·  ${filteredList.size - present - absent} unmarked",
                                        style = VedaTheme.typography.bodySecondary)
                                }
                            }
                        }
                        items(filteredList, key = { it.id.ifBlank { "${it.sessionId}_${it.recordId}" } }) { record ->
                            VedaTimelineItem(record = record)
                        }
                        item {
                            androidx.compose.material3.TextButton(onClick = onViewAllAttendance,
                                modifier = Modifier.fillMaxWidth()) { Text("View full history") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VedaTimelineItem(
    record: AttendanceRecord,
    modifier: Modifier = Modifier
) {
    VedaCard(
        modifier = modifier.fillMaxWidth(),
        backgroundColor = VedaSurface,
        borderColor = VedaBorder,
        shape = VedaShapesInstance.large,
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Timeline Date Badge / Icon Box
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(VedaShapesInstance.medium)
                        .background(VedaAccentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    val icon = if (record.sessionType == AttendanceSessionType.MORNING) {
                        Icons.Filled.WbSunny
                    } else {
                        Icons.Filled.NightsStay
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = record.title,
                        tint = VedaPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(VedaSpacingInstance.md))

                Column {
                    Text(
                        text = record.dateText.ifBlank { record.dateTimeText },
                        style = VedaTheme.typography.caption,
                        color = VedaPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = record.title,
                        style = VedaTheme.typography.body,
                        fontWeight = FontWeight.Bold,
                        color = VedaInk
                    )
                    if (record.timeText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = record.timeText,
                            style = VedaTheme.typography.caption,
                            color = VedaMuted
                        )
                    }
                }
            }

            StatusChip(status = record.status)
        }
    }
}
