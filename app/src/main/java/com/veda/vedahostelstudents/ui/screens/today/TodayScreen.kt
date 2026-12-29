package com.veda.vedahostelstudents.ui.screens.today
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.style.TextOverflow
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
    onReportProblemClick: () -> Unit,
    onSendFeedbackClick: () -> Unit,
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

    val greeting = firstName?.let { "$greetingPrefix $it" } ?: greetingPrefix.removeSuffix(",")
    val location = listOfNotNull(student.hostelName.takeIf { it.isNotBlank() },
        student.roomNumber.takeIf { it.isNotBlank() }?.let { "Room $it" }).joinToString(" · ")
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
        Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(greeting, color = VedaInk, fontWeight = FontWeight.SemiBold,
                fontSize = 26.sp, lineHeight = 32.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (location.isNotBlank()) Text(location, color = VedaMuted, fontSize = 15.sp)
        }
        val time = activeSession?.let { "${it.startTimeText} – ${it.endTimeText}" }
            ?: nextSessionInfo?.timeRangeText.orEmpty()
        val tomorrow = nextSessionInfo?.title?.contains("(Tomorrow)", ignoreCase = true) == true
        val label = when {
            activeSession != null && hasMarkedCurrentSession -> "Recorded"
            activeSession != null -> "Open now"
            nextSessionInfo == null -> "No open session"
            tomorrow -> "Tomorrow"
            else -> "Later today"
        }
        val sessionTitle = when (activeSession?.sessionType ?: nextSessionInfo?.sessionType) {
            AttendanceSessionType.MORNING -> "Morning attendance"
            AttendanceSessionType.EVENING -> "Evening attendance"
            else -> "Attendance"
        }
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp),
            color = Color(0xFF101451), contentColor = Color.White) {
            Column(Modifier.padding(18.dp)) {
                Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = .12f)) {
                    Text(label, Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        color = if (activeSession != null) Color(0xFFACFFDC) else Color(0xFFE0E6FF),
                        fontWeight = FontWeight.Medium, fontSize = 13.sp)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(sessionTitle, Modifier.weight(1.15f), fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 26.sp)
                    Image(painterResource(R.drawable.veda_facade), null, Modifier.weight(1f).height(90.dp))
                }
                if (time.isNotBlank()) Text(time, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                if (activeSession != null) Spacer(Modifier.height(16.dp))
                when {
                    activeSession == null -> Unit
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
        }
        val category = when (hourOfDay) {
            in 4..10 -> "Breakfast"
            in 11..14 -> "Lunch"
            in 15..17 -> "Evening Snacks"
            else -> "Dinner"
        }
        val meal = menu?.takeIf { it.isPublished }?.meals?.find { it.category.equals(category, true) }
        val dishes = meal?.items?.filter { it.isNotBlank() }?.joinToString().orEmpty()
        Text(if (hourOfDay >= 17) "This evening" else "Today", style = VedaTheme.typography.sectionTitle,
            color = VedaInk, modifier = Modifier.padding(start = 4.dp))
        HomeUpdate(if (dishes.isBlank()) "Mess menu" else category, dishes.ifBlank { "View weekly menu" },
            meal?.timeText.orEmpty(), onMessMenuClick) {
            Image(painterResource(R.drawable.veda_dinner), null, Modifier.size(56.dp))
        }
        HomeUpdate("Latest notice", latest?.title?.ifBlank { "View notices" } ?: "View notices",
            latest?.dateText.orEmpty(), onNoticesClick) {
            Icon(Icons.Filled.NotificationsNone, null, tint = VedaPrimary, modifier = Modifier.size(26.dp))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(Triple("Contacts", Icons.Filled.Contacts, onContactsClick),
                Triple("Hostel details", Icons.Filled.Hotel, onHostelInfoClick)).forEach { (title, icon, go) ->
                Surface(onClick = go, modifier = Modifier.weight(1f), shape = RoundedCornerShape(18.dp),
                    color = VedaSurface) {
                    Row(Modifier.heightIn(min = 64.dp).padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, null, tint = VedaPrimary, modifier = Modifier.size(21.dp))
                        Text(title, color = VedaInk, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(
                Triple("Report a problem", Icons.Filled.Build, onReportProblemClick),
                Triple("Send feedback", Icons.Filled.Feedback, onSendFeedbackClick)
            ).forEach { (label, icon, open) ->
                Surface(onClick = open, color = VedaAccentSoft, shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Row(Modifier.heightIn(min = 60.dp).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(icon, null, tint = VedaPrimary, modifier = Modifier.size(20.dp))
                        Text(label, color = VedaInk, fontSize = 14.sp, lineHeight = 18.sp,
                            fontWeight = FontWeight.SemiBold)
                    }
                }
            }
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
            onReportProblemClick = {},
            onSendFeedbackClick = {},
            onHostelInfoClick = {}
        )
    }
}

@Composable
private fun HomeUpdate(label: String, title: String, detail: String, open: () -> Unit,
    art: @Composable () -> Unit) {
    Surface(onClick = open, shape = RoundedCornerShape(20.dp), color = VedaSurface) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(56.dp).background(VedaAccentSoft, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center) { art() }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(label, color = VedaMuted, fontSize = 13.sp)
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = VedaInk,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (detail.isNotBlank()) Text(detail, color = VedaMuted, fontSize = 13.sp)
            }
            Text("›", fontSize = 23.sp, color = VedaMuted)
        }
    }
}
