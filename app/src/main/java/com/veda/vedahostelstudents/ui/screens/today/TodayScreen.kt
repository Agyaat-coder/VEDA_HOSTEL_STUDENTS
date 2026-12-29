package com.veda.vedahostelstudents.ui.screens.today
import androidx.compose.animation.core.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.platform.LocalView
import androidx.compose.foundation.interaction.MutableInteractionSource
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
    var showConfirmAbsentDialog by remember(activeSession?.id) { mutableStateOf(false) }

    val view = LocalView.current
    var justSaved by remember(activeSession?.id) { mutableStateOf<AttendanceStatus?>(null) }
    var failure by remember(activeSession?.id) { mutableStateOf<String?>(null) }
    val recorded = hasMarkedCurrentSession || justSaved != null
    val status = currentSessionRecord?.status ?: justSaved
    fun submit(choice: AttendanceStatus) {
        if (activeSession == null || isMarkingAttendance || recorded) return
        isMarkingAttendance = true
        markingStatus = choice
        failure = null
        scope.launch {
            try {
                StudentAttendanceRepository.markAttendance(context, choice).onSuccess {
                    justSaved = choice
                    view.performHapticFeedback(if (android.os.Build.VERSION.SDK_INT >= 30)
                        android.view.HapticFeedbackConstants.CONFIRM else android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                }.onFailure {
                    failure = it.message ?: "Couldn't save attendance. Please try again."
                }
            } finally {
                isMarkingAttendance = false
            }
        }
    }
    val hourOfDay by produceState(Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Kolkata")).get(Calendar.HOUR_OF_DAY)) {
        while (true) {
            kotlinx.coroutines.delay(60_000)
            value = Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Kolkata")).get(Calendar.HOUR_OF_DAY)
        }
    }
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
            activeSession != null && recorded -> when (status) {
                AttendanceStatus.PRESENT -> "Present"
                AttendanceStatus.ABSENT -> "Absent"
                else -> "Attendance saved"
            }
            activeSession != null -> "Open now"
            !schedule.isConfigured -> "No schedule yet"
            nextSessionInfo == null -> "Closed"
            tomorrow -> "Tomorrow"
            else -> "Later today"
        }
        val target = when {
            activeSession != null && recorded && status == AttendanceStatus.PRESENT -> Color(0xFF075541)
            activeSession != null && recorded && status == AttendanceStatus.ABSENT -> Color(0xFF68273E)
            activeSession == null && nextSessionInfo == null -> Color(0xFF30394B)
            else -> Color(0xFF101451)
        }
        val cardColor by androidx.compose.animation.animateColorAsState(target, tween(220), label = "Session state")
        val sessionTitle = when (activeSession?.sessionType ?: nextSessionInfo?.sessionType) {
            AttendanceSessionType.MORNING -> "Morning attendance"
            AttendanceSessionType.EVENING -> "Evening attendance"
            else -> "Attendance"
        }
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp),
            color = cardColor, contentColor = Color.White) {
            Column(Modifier.padding(18.dp)) {
                val compact = activeSession != null && recorded
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (compact) {
                        val progress = remember(activeSession?.id) { Animatable(if (justSaved == null) 1f else 0f) }
                        LaunchedEffect(progress) { progress.animateTo(1f, tween(250)) }
                        Canvas(Modifier.size(26.dp)) {
                            val p = progress.value
                            val edge = size.minDimension
                            val mid = androidx.compose.ui.geometry.Offset(edge * .38f, edge * .77f)
                            val start = androidx.compose.ui.geometry.Offset(edge * .10f, edge * .49f)
                            val end = androidx.compose.ui.geometry.Offset(edge * .91f, edge * .20f)
                            drawLine(Color.White, start, start + (mid - start) * (p * 3).coerceAtMost(1f), edge * .11f)
                            if (p > .33f) drawLine(Color.White, mid, mid + (end - mid) * ((p - .33f) / .67f), edge * .11f)
                        }
                    } else if (activeSession != null) {
                        val glow = remember { Animatable(1f) }
                        LaunchedEffect(Unit) {
                            glow.animateTo(.5f, repeatable(4, tween(650), RepeatMode.Reverse))
                        }
                        Canvas(Modifier.size(9.dp)) { drawCircle(Color(0xFFA4F7D3), alpha = glow.value) }
                    }
                    Text(label, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        fontWeight = FontWeight.SemiBold, fontSize = if (compact) 20.sp else 15.sp)
                }
                if (compact) {
                    Spacer(Modifier.height(8.dp))
                    Text(listOfNotNull(sessionTitle, currentSessionRecord?.timeText?.takeIf { it.isNotBlank() })
                        .joinToString(" · "), fontSize = 15.sp)
                } else {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1.15f)) {
                            Text(sessionTitle, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold,
                                fontSize = 22.sp, lineHeight = 26.sp)
                        }
                        Image(painterResource(R.drawable.veda_facade), null, Modifier.weight(1f).height(90.dp))
                    }
                    if (time.isNotBlank()) Text(time, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                    if (activeSession != null) {
                        Spacer(Modifier.height(12.dp))
                        failure?.let { message ->
                            Text(message, Modifier.semantics { liveRegion = LiveRegionMode.Polite }.padding(bottom = 10.dp))
                        }
                        PremiumAction(if (isMarkingAttendance && markingStatus == AttendanceStatus.PRESENT)
                            "Saving…" else "Mark present", !isMarkingAttendance) {
                            submit(AttendanceStatus.PRESENT)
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
                        submit(AttendanceStatus.ABSENT)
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
    val presses = remember { MutableInteractionSource() }
    Surface(onClick = open, interactionSource = presses, modifier = Modifier.pressMotion(presses),
        shape = RoundedCornerShape(20.dp), color = VedaSurface) {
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
