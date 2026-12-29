package com.veda.vedahostelstudents.ui.screens.today
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.veda.vedahostelstudents.R
import com.veda.vedahostelstudents.data.model.*
import com.veda.vedahostelstudents.data.repository.AttendanceScheduleConfig
import com.veda.vedahostelstudents.data.repository.NextSessionInfo
import com.veda.vedahostelstudents.data.repository.StudentAttendanceRepository
import com.veda.vedahostelstudents.ui.components.*
import com.veda.vedahostelstudents.ui.theme.*
import kotlinx.coroutines.launch
import java.util.Calendar

@Composable
fun TodayScreen(
    student: Student,
    activeSession: AttendanceSession?,
    nextSessionInfo: NextSessionInfo?,
    schedule: AttendanceScheduleConfig,
    hasMarkedCurrentSession: Boolean,
    currentSessionRecord: AttendanceRecord?,
    unreadNoticesCount: Int,
    onNoticesClick: () -> Unit,
    onMessMenuClick: () -> Unit,
    onContactsClick: () -> Unit = {},
    onHostelInfoClick: () -> Unit,
    menu: MessDayMenu? = null,
    latest: Notice? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isMarkingAttendance by remember { mutableStateOf(false) }
    var markingStatus by remember { mutableStateOf<AttendanceStatus?>(null) }
    var showConfirmAbsentDialog by remember { mutableStateOf(false) }

    val hourOfDay = Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Kolkata")).get(Calendar.HOUR_OF_DAY)
    val greetingPrefix = when (hourOfDay) {
        in 4..11 -> "Good morning,"
        in 12..16 -> "Good afternoon,"
        else -> "Good evening,"
    }

    val firstName = student.fullName.trim().split("\\s+".toRegex()).firstOrNull()?.takeIf { it.isNotBlank() }
        ?: student.name.trim().split("\\s+".toRegex()).firstOrNull()?.takeIf { it.isNotBlank() }

    val greetingText = if (firstName.isNullOrBlank()) {
        "Welcome"
    } else {
        "$firstName"
    }

    val roomHostelText = if (student.roomNumber.isNotBlank() && student.hostelName.isNotBlank()) {
        "${student.hostelName} · Room ${student.roomNumber}"
    } else if (student.hostelName.isNotBlank()) {
        student.hostelName
    } else {
        "Hostel Student"
    }
    Column(Modifier.fillMaxSize().background(VedaCanvas).verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PremiumBrand {
            IconButton(onClick = onNoticesClick) {
                Box {
                    Icon(Icons.Filled.NotificationsNone, "Notices, $unreadNoticesCount unread", tint = VedaInk)
                    if (unreadNoticesCount > 0) Box(Modifier.align(Alignment.TopEnd).size(8.dp)
                        .background(VedaPrimary, androidx.compose.foundation.shape.CircleShape))
                }
            }
        }
        Column(Modifier.padding(horizontal = 6.dp)) {
            Text(greetingPrefix, color = VedaInk, fontSize = 18.sp)
            Text(greetingText, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold,
                color = VedaInk, fontSize = 36.sp, lineHeight = 42.sp)
            Text(roomHostelText, color = VedaMuted, fontSize = 15.sp)
        }
        val title = activeSession?.title ?: nextSessionInfo?.title ?: "Attendance"
        val time = activeSession?.let { "${it.startTimeText} – ${it.endTimeText}" }
            ?: nextSessionInfo?.timeRangeText.orEmpty()
        PremiumSession(title.lowercase().replaceFirstChar { it.uppercase() }, time, activeSession != null) {
            when {
                activeSession == null -> Text(if (nextSessionInfo == null) "No open session" else "Upcoming session")
                hasMarkedCurrentSession -> {
                    Text(when (currentSessionRecord?.status) {
                        AttendanceStatus.PRESENT -> "Recorded as present"
                        AttendanceStatus.ABSENT -> "Recorded as absent"
                        else -> "Attendance recorded"
                    }, fontWeight = FontWeight.Bold)
                    Text(listOfNotNull(currentSessionRecord?.timeText, "Attendance cannot be edited.")
                        .filter { it.isNotBlank() }.joinToString(" · "), fontSize = 14.sp)
                }
                else -> {
                    PremiumAction(if (isMarkingAttendance && markingStatus == AttendanceStatus.PRESENT)
                        "Saving…" else "Mark present", !isMarkingAttendance) {
                        if (isMarkingAttendance) return@PremiumAction
                        isMarkingAttendance = true
                        markingStatus = AttendanceStatus.PRESENT
                        scope.launch {
                            val result = StudentAttendanceRepository.markAttendance(context, AttendanceStatus.PRESENT)
                            isMarkingAttendance = false
                            result.onSuccess {
                                Toast.makeText(context, "Attendance Marked: PRESENT", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                Toast.makeText(context, err.message ?: "Failed to mark attendance", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                    TextButton(onClick = { showConfirmAbsentDialog = true }, enabled = !isMarkingAttendance,
                        modifier = Modifier.fillMaxWidth()) {
                        Text(if (isMarkingAttendance && markingStatus == AttendanceStatus.ABSENT)
                            "Saving…" else "Mark absent", color = Color.White)
                    }
                }
            }
        }
        val category = when (hourOfDay) {
            in 4..10 -> "Breakfast"
            in 11..14 -> "Lunch"
            in 15..17 -> "Evening Snacks"
            else -> "Dinner"
        }
        val meal = menu?.takeIf { it.isPublished }?.meals?.find { it.category.equals(category, true) }
        PremiumGroup(if (hourOfDay >= 17) "This evening" else "Today") {
            PremiumRow(category, meal?.items?.joinToString()?.ifBlank { "View mess menu" } ?: "View mess menu",
                meal?.timeText.orEmpty(), leading = {
                    if (category == "Dinner" && meal != null) {
                        Image(painterResource(R.drawable.veda_dinner), null, Modifier.size(62.dp))
                    } else {
                        Icon(Icons.Filled.Restaurant, null, Modifier.width(62.dp), tint = VedaPrimary)
                    }
                }, action = onMessMenuClick)
            HorizontalDivider()
            PremiumRow("Latest notice", latest?.title?.ifBlank { "View notices" } ?: "View notices",
                latest?.dateText.orEmpty(), leading = {
                    Icon(Icons.Filled.NotificationsNone, null, Modifier.width(62.dp), tint = VedaPrimary)
                }, action = onNoticesClick)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            TextButton(onClick = onContactsClick) { Text("Contacts") }
            TextButton(onClick = onHostelInfoClick) { Text("Hostel details") }
        }
        Spacer(Modifier.height(24.dp))
    }
    // Confirm Absent Dialog (Page 37)
    if (showConfirmAbsentDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmAbsentDialog = false },
            title = {
                Text(
                    text = "Mark yourself absent?",
                    style = VedaTheme.typography.sectionTitle,
                    color = VedaInk
                )
            },
            text = {
                Text(
                    text = "This records ABSENT for this session. You cannot edit it afterward.",
                    style = VedaTheme.typography.bodySecondary,
                    color = VedaMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmAbsentDialog = false
                        isMarkingAttendance = true
                        markingStatus = AttendanceStatus.ABSENT
                        scope.launch {
                            val result = StudentAttendanceRepository.markAttendance(context, AttendanceStatus.ABSENT)
                            isMarkingAttendance = false
                            result.onSuccess {
                                Toast.makeText(context, "Attendance Marked: ABSENT", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                Toast.makeText(context, err.message ?: "Failed to mark attendance", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VedaAbsent,
                        contentColor = VedaSurface
                    ),
                    shape = VedaShapesInstance.button
                ) {
                    Text("Mark Absent", style = VedaTheme.typography.caption)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmAbsentDialog = false }) {
                    Text("Cancel", style = VedaTheme.typography.caption, color = VedaPrimary)
                }
            },
            containerColor = VedaSurface,
            shape = VedaShapesInstance.dialog
        )
    }
}

@Preview(showBackground = true)
@Composable
fun TodayScreenPreview() {
    VEDAHOSTELSTUDENTSTheme {
        TodayScreen(
            student = Student(fullName = "Vivek Anand", roomNumber = "301", hostelName = "Charak Chatravas"),
            activeSession = AttendanceSession(
                sessionType = AttendanceSessionType.EVENING,
                title = "EVENING ATTENDANCE",
                startTimeText = "05:55 PM",
                endTimeText = "06:00 PM",
                cutoffTimeText = "06:00 PM"
            ),
            nextSessionInfo = NextSessionInfo(
                sessionType = AttendanceSessionType.EVENING,
                title = "EVENING ATTENDANCE",
                timeRangeText = "05:55 PM - 06:00 PM"
            ),
            schedule = AttendanceScheduleConfig(isConfigured = true),
            hasMarkedCurrentSession = false,
            currentSessionRecord = null,
            unreadNoticesCount = 2,
            onNoticesClick = {},
            onMessMenuClick = {},
            onContactsClick = {},
            onHostelInfoClick = {}
        )
    }
}
