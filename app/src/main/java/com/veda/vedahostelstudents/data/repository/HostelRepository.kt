package com.veda.vedahostelstudents.data.repository

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.veda.vedahostelstudents.data.model.AttendanceRecord
import com.veda.vedahostelstudents.data.model.AttendanceSession
import com.veda.vedahostelstudents.data.model.AttendanceSessionType
import com.veda.vedahostelstudents.data.model.AttendanceStatus
import com.veda.vedahostelstudents.data.model.ContactInfo
import com.veda.vedahostelstudents.data.model.HostelInfo
import com.veda.vedahostelstudents.data.model.MealItem
import com.veda.vedahostelstudents.data.model.MessDayMenu
import com.veda.vedahostelstudents.data.model.Notice
import com.veda.vedahostelstudents.data.model.SessionStatus
import com.veda.vedahostelstudents.data.model.Student
import com.veda.vedahostelstudents.data.util.StudentNotificationManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class AttendanceScheduleConfig(
    val hostelId: String = "",
    val morningStart: String = "",
    val morningEnd: String = "",
    val eveningStart: String = "",
    val eveningEnd: String = "",
    val timezone: String = "Asia/Kolkata",
    val isConfigured: Boolean = false
)

data class NextSessionInfo(
    val sessionType: AttendanceSessionType,
    val title: String,
    val timeRangeText: String
)

object HostelRepository {

    private const val PREFS_NAME = "veda_student_prefs"
    private const val IST_ZONE_ID = "Asia/Kolkata"
    private const val KEY_IS_ACTIVATED = "is_activated"
    private const val KEY_STUDENT_ID = "student_id"
    private const val KEY_STUDENT_UID = "student_uid"
    private const val KEY_STUDENT_NAME = "student_name"
    private const val KEY_FATHER_NAME = "father_name"
    private const val KEY_STUDENT_EMAIL = "student_email"
    private const val KEY_STUDENT_PHONE = "student_phone"
    private const val KEY_ROLL_NUMBER = "roll_number"
    private const val KEY_HOSTEL_ID = "hostel_id"
    private const val KEY_HOSTEL_NAME = "hostel_name"
    private const val KEY_HOSTEL_CODE = "hostel_code"
    private const val KEY_CAMPUS = "campus"
    private const val KEY_ADDRESS = "address"
    private const val KEY_ROOM_NUMBER = "room_number"
    private const val KEY_FLOOR_NUMBER = "floor_number"
    private const val KEY_COURSE = "course"
    private const val KEY_BRANCH = "branch"
    private const val KEY_YEAR = "year"
    private const val KEY_WARDEN_NAME = "warden_name"
    private const val KEY_READ_NOTICE_IDS = "read_notice_ids"
    private const val KEY_NOTIFIED_NOTICE_IDS = "notified_notice_ids"
    private const val KEY_NOTICES_SEEDED_HOSTEL_ID = "notices_seeded_hostel_id"
    private const val KEY_APPEARANCE_PREFERENCE = "appearance_preference"

    // Real-Time Listeners
    private var studentListener: ListenerRegistration? = null
    private var hostelListener: ListenerRegistration? = null
    private var noticesListener: ListenerRegistration? = null
    private var contactsListener: ListenerRegistration? = null
    private var messMenuListener: ListenerRegistration? = null
    private var messMenuScope: String? = null
    private var scheduleListener: ListenerRegistration? = null
    private var activeHostelId: String? = null
    private var activeStudentId: String? = null
    // null: awaiting authoritative listener; false: server rejected; true: verified.
    private val profileVerification = MutableStateFlow<Boolean?>(null)

    // Current Student State
    private val _student = MutableStateFlow(Student(isActivated = false))
    val student: StateFlow<Student> = _student.asStateFlow()

    // Hostel Information
    private val _hostelInfo = MutableStateFlow(HostelInfo())
    val hostelInfo: StateFlow<HostelInfo> = _hostelInfo.asStateFlow()

    private val _isHostelLoading = MutableStateFlow(false)
    val isHostelLoading: StateFlow<Boolean> = _isHostelLoading.asStateFlow()

    private val _hostelError = MutableStateFlow<String?>(null)
    val hostelError: StateFlow<String?> = _hostelError.asStateFlow()

    // Attendance Schedule Config
    private val _attendanceSchedule = MutableStateFlow(AttendanceScheduleConfig())
    val attendanceSchedule: StateFlow<AttendanceScheduleConfig> = _attendanceSchedule.asStateFlow()

    // Active Attendance Session State
    private val _activeSession = MutableStateFlow<AttendanceSession?>(null)
    val activeSession: StateFlow<AttendanceSession?> = _activeSession.asStateFlow()

    // Next Session Info
    private val _nextSessionInfo = MutableStateFlow<NextSessionInfo?>(null)
    val nextSessionInfo: StateFlow<NextSessionInfo?> = _nextSessionInfo.asStateFlow()

    // Has Marked Current Active Session
    private val _hasMarkedCurrentSession = MutableStateFlow(false)
    val hasMarkedCurrentSession: StateFlow<Boolean> = _hasMarkedCurrentSession.asStateFlow()

    // Current Active Session Attendance Record (if marked)
    private val _currentSessionRecord = MutableStateFlow<AttendanceRecord?>(null)
    val currentSessionRecord: StateFlow<AttendanceRecord?> = _currentSessionRecord.asStateFlow()

    // Recorded Attendance History
    private val _attendanceHistory = MutableStateFlow<List<AttendanceRecord>>(emptyList())
    val attendanceHistory: StateFlow<List<AttendanceRecord>> = _attendanceHistory.asStateFlow()

    private val _isHistoryLoading = MutableStateFlow(false)
    val isHistoryLoading: StateFlow<Boolean> = _isHistoryLoading.asStateFlow()

    private val _historyError = MutableStateFlow<String?>(null)
    val historyError: StateFlow<String?> = _historyError.asStateFlow()

    // Notices State
    private val _notices = MutableStateFlow<List<Notice>>(emptyList())
    val notices: StateFlow<List<Notice>> = _notices.asStateFlow()

    private val _isNoticesLoading = MutableStateFlow(false)
    val isNoticesLoading: StateFlow<Boolean> = _isNoticesLoading.asStateFlow()
    private val _noticesError = MutableStateFlow<String?>(null)
    val noticesError: StateFlow<String?> = _noticesError.asStateFlow()

    // Contacts State
    private val _contacts = MutableStateFlow<List<ContactInfo>>(emptyList())
    val contacts: StateFlow<List<ContactInfo>> = _contacts.asStateFlow()

    private val _isContactsLoading = MutableStateFlow(false)
    val isContactsLoading: StateFlow<Boolean> = _isContactsLoading.asStateFlow()
    private val _contactsError = MutableStateFlow<String?>(null)
    val contactsError: StateFlow<String?> = _contactsError.asStateFlow()

    // Mess Menu State
    private val _weeklyMessMenus = MutableStateFlow<Map<String, MessDayMenu>>(emptyMap())
    val weeklyMessMenus: StateFlow<Map<String, MessDayMenu>> = _weeklyMessMenus.asStateFlow()

    private val _messMenu = MutableStateFlow(MessDayMenu(isPublished = false))
    val messMenu: StateFlow<MessDayMenu> = _messMenu.asStateFlow()

    private val _isMessLoading = MutableStateFlow(false)
    val isMessLoading: StateFlow<Boolean> = _isMessLoading.asStateFlow()
    private val _messError = MutableStateFlow<String?>(null)
    val messError: StateFlow<String?> = _messError.asStateFlow()

    private var appContext: Context? = null
    private var hasLoadedNotices = false
    private val readNoticeIds: MutableSet<String> = mutableSetOf()
    private val notifiedNoticeIds: MutableSet<String> = mutableSetOf()
    private var noticesSeededHostelId: String = ""

    // Canonical Notification Toggles - Delegated to StudentNotificationPreferences
    val attendanceRemindersEnabled: StateFlow<Boolean> = StudentNotificationPreferences.attendanceRemindersEnabled
    val noticeAlertsEnabled: StateFlow<Boolean> = StudentNotificationPreferences.hostelNoticesEnabled
    val announcementsEnabled: StateFlow<Boolean> = StudentNotificationPreferences.importantAnnouncementsEnabled

    // Appearance Preference ("System", "Dark", "Light")
    private val _appearancePreference = MutableStateFlow("Dark")
    val appearancePreference: StateFlow<String> = _appearancePreference.asStateFlow()

    fun init(context: Context) {
        appContext = context.applicationContext
        StudentNotificationPreferences.init(context)
        StudentNotificationManager.createNotificationChannels(context)
        com.veda.vedahostelstudents.data.reminder.AttendanceReminderManager.init(context)
        com.veda.vedahostelstudents.data.reminder.AttendanceReminderManager.onAppForegroundOpened(context)

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _appearancePreference.value = prefs.getString(KEY_APPEARANCE_PREFERENCE, "System") ?: "System"
        readNoticeIds.clear()
        readNoticeIds.addAll(prefs.getStringSet(KEY_READ_NOTICE_IDS, emptySet()).orEmpty())
        notifiedNoticeIds.clear()
        notifiedNoticeIds.addAll(prefs.getStringSet(KEY_NOTIFIED_NOTICE_IDS, emptySet()).orEmpty())
        noticesSeededHostelId = prefs.getString(KEY_NOTICES_SEEDED_HOSTEL_ID, "") ?: ""

        val currentAuthUser = try {
            FirebaseAuth.getInstance().currentUser
        } catch (_: Exception) {
            null
        }

        val isActivated = prefs.getBoolean(KEY_IS_ACTIVATED, false)
        val savedUid = prefs.getString(KEY_STUDENT_UID, "") ?: ""

        if (isActivated && currentAuthUser != null && savedUid == currentAuthUser.uid) {
            val id = prefs.getString(KEY_STUDENT_ID, "") ?: ""
            val name = prefs.getString(KEY_STUDENT_NAME, "") ?: ""
            val fatherName = prefs.getString(KEY_FATHER_NAME, "") ?: ""
            val email = prefs.getString(KEY_STUDENT_EMAIL, "") ?: ""
            val phone = prefs.getString(KEY_STUDENT_PHONE, "") ?: ""
            val roll = prefs.getString(KEY_ROLL_NUMBER, "") ?: ""
            val hostelId = prefs.getString(KEY_HOSTEL_ID, "") ?: ""
            val hostel = prefs.getString(KEY_HOSTEL_NAME, "") ?: ""
            val hostelCode = prefs.getString(KEY_HOSTEL_CODE, "") ?: ""
            val campus = prefs.getString(KEY_CAMPUS, "") ?: ""
            val address = prefs.getString(KEY_ADDRESS, "") ?: ""
            val room = prefs.getString(KEY_ROOM_NUMBER, "") ?: ""
            val floor = prefs.getString(KEY_FLOOR_NUMBER, "") ?: ""
            val course = prefs.getString(KEY_COURSE, "B.Tech") ?: "B.Tech"
            val branch = prefs.getString(KEY_BRANCH, "General") ?: "General"
            val year = prefs.getString(KEY_YEAR, "1st Year") ?: "1st Year"
            val warden = prefs.getString(KEY_WARDEN_NAME, "Warden") ?: "Warden"

            _student.value = Student(
                studentId = id,
                id = id,
                uid = currentAuthUser.uid,
                rollNumber = roll,
                fullName = name,
                name = name,
                fatherName = fatherName,
                email = email,
                phoneNumber = phone,
                hostelId = hostelId,
                hostelName = hostel,
                hostelCode = hostelCode,
                roomNumber = room,
                floorNumber = floor,
                course = course,
                branch = branch,
                year = year,
                wardenName = warden,
                isActivated = true
            )

            _hostelInfo.value = HostelInfo(
                hostelId = hostelId,
                name = hostel,
                campus = campus,
                address = address,
                wardenName = warden
            )

            if (hostelId.isNotBlank() && id.isNotBlank()) {
                startRealtimeListeners(context, hostelId, id)
            }
        } else {
            if (isActivated && currentAuthUser != null && savedUid != currentAuthUser.uid) {
                // Prevent cross-account cache leakage if Auth switched users unexpectedly
                clearAccountLocalState(context)
            }
            _student.value = Student(isActivated = false)
        }
    }

    suspend fun awaitCachedSessionVerification(context: Context, cached: Student): Student? {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return null
        val id = cached.id.ifBlank { cached.studentId }
        if (!cached.isActivated || cached.uid != uid || id.isBlank() || cached.hostelId.isBlank()) return null
        startRealtimeListeners(context, cached.hostelId, id)
        // The self-student read rule checks both the active mapping and roster entry.
        // Reuse this listener rather than reading mapping, roster and hostel again.
        val verified = if (StudentAttendanceRepository.isNetworkAvailable(context)) {
            withTimeoutOrNull(4_000L) { profileVerification.first { it != null } }
        } else profileVerification.value
        return _student.value.takeIf {
            verified != false && it.isActivated && it.uid == uid &&
                it.hostelId == cached.hostelId && it.id.ifBlank { it.studentId } == id &&
                FirebaseAuth.getInstance().currentUser?.uid == uid
        }
    }

    fun startRealtimeListeners(context: Context, hostelId: String, studentId: String) {
        if (hostelId.isBlank() || studentId.isBlank()) return
        if (activeHostelId == hostelId && activeStudentId == studentId && studentListener != null) return

        stopRealtimeListeners()
        activeHostelId = hostelId
        activeStudentId = studentId
        StudentAttendanceRepository.bindAttendanceScope(hostelId, studentId)
        appContext = context.applicationContext

        _weeklyMessMenus.value = emptyMap()
        _messMenu.value = MessDayMenu(isPublished = false)

        StudentFcmManager.registerCurrentFcmToken(context)
        StudentFcmManager.syncNotificationPreferencesToServer(
            context = context,
            attendanceReminders = attendanceRemindersEnabled.value,
            hostelNotices = noticeAlertsEnabled.value,
            importantAnnouncements = announcementsEnabled.value
        )

        val firestore = FirebaseFirestore.getInstance()
        val listenerUid = FirebaseAuth.getInstance().currentUser?.uid

        _isHostelLoading.value = true
        _isNoticesLoading.value = true
        _isContactsLoading.value = true
        _isMessLoading.value = true

        // 1. Real-Time Student Profile Listener
        studentListener = firestore.collection("hostels")
            .document(hostelId)
            .collection("students")
            .document(studentId)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (activeHostelId != hostelId || activeStudentId != studentId ||
                    FirebaseAuth.getInstance().currentUser?.uid != listenerUid) return@addSnapshotListener
                if (error != null) {
                    if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        appContext?.let { signOut(it) }
                        profileVerification.value = false
                    }
                    // Keep cached session on transient network errors
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                if (!snapshot.exists()) {
                    if (!snapshot.metadata.isFromCache) {
                        appContext?.let { signOut(it) }
                        profileVerification.value = false
                    }
                    return@addSnapshotListener
                }

                val currentUid = try {
                    FirebaseAuth.getInstance().currentUser?.uid
                } catch (_: Exception) {
                    null
                }
                val docUid = snapshot.getString("studentUid") ?: ""
                val isActivated = StudentActivationRepository.isStudentDocActivated(snapshot)
                val isDeactivated = StudentActivationRepository.isStudentDocDeactivated(snapshot)
                val docHostelId = snapshot.getString("hostelId") ?: hostelId

                if (!isActivated || isDeactivated || docHostelId != hostelId ||
                    (currentUid != null && docUid != currentUid)
                ) {
                    // Cached data may precede a server-side reactivation or profile correction.
                    if (!snapshot.metadata.isFromCache && !snapshot.metadata.hasPendingWrites()) {
                        appContext?.let { signOut(it) }
                        profileVerification.value = false
                    }
                    return@addSnapshotListener
                }

                val name = snapshot.getString("name") ?: snapshot.getString("fullName") ?: "Student"
                val fatherName = snapshot.getString("fatherName") ?: _student.value.fatherName
                val hostelCode = snapshot.getString("hostelCode") ?: _student.value.hostelCode
                val roll = snapshot.getString("rollNumber") ?: ""
                val room = snapshot.getString("roomNumber") ?: ""
                val fl = snapshot.getString("floor") ?: ""
                val ph = snapshot.getString("phone") ?: ""
                val em = snapshot.getString("email") ?: ""
                val crs = snapshot.getString("course") ?: "B.Tech"
                val br = snapshot.getString("branch") ?: "General"
                val yr = snapshot.getString("year") ?: "1st Year"

                val updatedStudent = _student.value.copy(
                    id = studentId,
                    studentId = studentId,
                    uid = docUid.ifBlank { _student.value.uid },
                    fullName = name,
                    name = name,
                    fatherName = fatherName,
                    rollNumber = roll,
                    phoneNumber = ph,
                    email = em,
                    course = crs,
                    branch = br,
                    year = yr,
                    hostelId = hostelId,
                    hostelCode = hostelCode,
                    roomNumber = room,
                    floorNumber = fl,
                    isActivated = true
                )
                if (updatedStudent != _student.value) {
                    setActivatedStudentAndHostel(context, updatedStudent, _hostelInfo.value)
                }
                if (!snapshot.metadata.isFromCache && !snapshot.metadata.hasPendingWrites()) {
                    profileVerification.value = true
                }
            }

        // The cached identity already provides the dashboard title.
        if (_hostelInfo.value.name.isBlank()) ensureHostelInfo()

        // 3. Real-Time Attendance Schedule Listener
        scheduleListener = firestore.collection("hostels")
            .document(hostelId)
            .collection("attendanceSchedule")
            .document("config")
            .addSnapshotListener { snapshot, error ->
                if (activeHostelId != hostelId || activeStudentId != studentId ||
                    FirebaseAuth.getInstance().currentUser?.uid != listenerUid) return@addSnapshotListener
                if (error != null) {
                    // Preserve cached schedule during transient network errors
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                if (!snapshot.exists()) {
                    if (!snapshot.metadata.isFromCache) {
                        val unconfiguredSched = AttendanceScheduleConfig(
                            hostelId = hostelId,
                            isConfigured = false
                        )
                        _attendanceSchedule.value = unconfiguredSched
                        recalculateActiveSessionState(unconfiguredSched)
                    }
                    return@addSnapshotListener
                }

                val mStart = snapshot.getString("morningStart") ?: ""
                val mEnd = snapshot.getString("morningEnd") ?: ""
                val eStart = snapshot.getString("eveningStart") ?: ""
                val eEnd = snapshot.getString("eveningEnd") ?: ""
                val tz = snapshot.getString("timezone")?.ifBlank { IST_ZONE_ID } ?: IST_ZONE_ID

                val isConfigured = mStart.isNotBlank() && mEnd.isNotBlank() &&
                    eStart.isNotBlank() && eEnd.isNotBlank()

                val sched = AttendanceScheduleConfig(
                    hostelId = hostelId,
                    morningStart = mStart,
                    morningEnd = mEnd,
                    eveningStart = eStart,
                    eveningEnd = eEnd,
                    timezone = tz,
                    isConfigured = isConfigured
                )
                _attendanceSchedule.value = sched
                recalculateActiveSessionState(sched)
                com.veda.vedahostelstudents.data.reminder.AttendanceReminderManager.onScheduleUpdated(context, sched)
                com.veda.vedahostelstudents.data.reminder.AttendanceReminderManager.onAppForegroundOpened(context, sched)
            }

        // 4. Real-Time Notices Listener (rule-compliant query: isActive == true && isPublished == true; sorted client-side)
        noticesListener = firestore.collection("hostels")
            .document(hostelId)
            .collection("notices")
            .whereEqualTo("isActive", true)
            .whereEqualTo("isPublished", true)
            .addSnapshotListener { snapshot, error ->
                if (activeHostelId != hostelId || activeStudentId != studentId ||
                    FirebaseAuth.getInstance().currentUser?.uid != listenerUid) return@addSnapshotListener
                if (error != null || snapshot == null) {
                    _noticesError.value = when (error?.code) {
                        FirebaseFirestoreException.Code.PERMISSION_DENIED -> "You do not have permission to view these notices."
                        FirebaseFirestoreException.Code.UNAVAILABLE -> "Notices are temporarily unavailable. Check your connection and retry."
                        else -> "Unable to load notices right now. Please retry."
                    }
                    _isNoticesLoading.value = false
                    return@addSnapshotListener
                }
                _noticesError.value = null

                val tz = TimeZone.getTimeZone(IST_ZONE_ID)
                val dateOnlyFormatter = SimpleDateFormat("dd MMM yyyy", Locale.US).apply {
                    timeZone = tz
                }

                val noticeList = snapshot.documents.mapNotNull { doc ->
                    try {
                        val isActive = doc.getBoolean("isActive") == true
                        val isPublished = doc.getBoolean("isPublished") == true
                        if (!isActive || !isPublished) return@mapNotNull null

                        val id = doc.id
                        val title = doc.getString("title") ?: ""
                        val desc = doc.getString("description") ?: doc.getString("message") ?: ""
                        val category = doc.getString("category") ?: "General"
                        val createdBy = doc.getString("createdByName") ?: doc.getString("createdBy") ?: "Warden Office"
                        val priority = doc.getString("priority") ?: "NORMAL"
                        val timestamp = doc.getTimestamp("createdAt")?.toDate()

                        Notice(
                            id = id,
                            noticeId = id,
                            title = title,
                            description = desc,
                            category = category,
                            dateText = timestamp?.let { dateOnlyFormatter.format(it) } ?: "",
                            isUnread = !readNoticeIds.contains(id),
                            publisher = createdBy,
                            isActive = true,
                            priority = priority,
                            createdAt = timestamp
                        )
                    } catch (_: Exception) {
                        null
                    }
                }.sortedByDescending { it.createdAt?.time ?: 0L }

                _notices.value = noticeList
                _isNoticesLoading.value = false
                hasLoadedNotices = true

                // Trigger local system notifications for newly published notices (Spark-plan friendly)
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val isInitialSeedForHostel = noticesSeededHostelId != hostelId
                if (isInitialSeedForHostel) {
                    notifiedNoticeIds.clear()
                    notifiedNoticeIds.addAll(noticeList.map { it.id })
                    noticesSeededHostelId = hostelId
                    prefs.edit()
                        .putString(KEY_NOTICES_SEEDED_HOSTEL_ID, hostelId)
                        .putStringSet(KEY_NOTIFIED_NOTICE_IDS, HashSet(notifiedNoticeIds))
                        .apply()
                } else {
                    val newNotices = noticeList.filter { it.id !in notifiedNoticeIds }
                    if (newNotices.isNotEmpty()) {
                        // Cap notifications per burst to avoid spamming after long inactivity
                        val toNotify = newNotices.take(3)
                        for (notice in toNotify) {
                            if (!readNoticeIds.contains(notice.id)) {
                                val isImportant = notice.priority.equals("HIGH", ignoreCase = true) ||
                                    notice.priority.equals("URGENT", ignoreCase = true) ||
                                    notice.priority.equals("CRITICAL", ignoreCase = true) ||
                                    notice.category.equals("Urgent", ignoreCase = true) ||
                                    notice.category.equals("Emergency", ignoreCase = true) ||
                                    notice.category.equals("Important", ignoreCase = true) ||
                                    notice.category.equals("Announcement", ignoreCase = true)
                                val type = if (isImportant) {
                                    StudentNotificationType.IMPORTANT_ANNOUNCEMENT
                                } else {
                                    StudentNotificationType.HOSTEL_NOTICE
                                }
                                val headerTitle = if (isImportant) {
                                    "Important: ${notice.title.ifBlank { "Hostel Announcement" }}"
                                } else {
                                    notice.title.ifBlank { "New Hostel Notice" }
                                }
                                val bodyText = notice.description.ifBlank { "Tap to read the latest notice from your warden." }
                                StudentNotificationManager.postNotification(
                                    context = context,
                                    type = type,
                                    title = headerTitle,
                                    message = bodyText,
                                    notificationId = notice.id.hashCode(),
                                    noticeId = notice.id,
                                    hostelId = hostelId
                                )
                            }
                        }
                        notifiedNoticeIds.addAll(newNotices.map { it.id })
                        prefs.edit()
                            .putStringSet(KEY_NOTIFIED_NOTICE_IDS, HashSet(notifiedNoticeIds))
                            .apply()
                    }
                }
            }

        // Contacts and the weekly menu are requested only by screens that use them.
        ensureMessMenu()
    }

    fun ensureHostelInfo() {
        val hostelId = activeHostelId ?: return
        val context = appContext ?: return
        if (hostelListener != null) return
        _isHostelLoading.value = true
        hostelListener = FirebaseFirestore.getInstance().collection("hostels")
            .document(hostelId)
            .addSnapshotListener { snapshot, error ->
                if (activeHostelId != hostelId) return@addSnapshotListener
                if (error != null) {
                    _hostelError.value = "Unable to load hostel details."
                    _isHostelLoading.value = false
                    return@addSnapshotListener
                }
                if (snapshot == null || !snapshot.exists()) {
                    _hostelError.value = "Hostel details not found."
                    _isHostelLoading.value = false
                    return@addSnapshotListener
                }

                val hName = snapshot.getString("name") ?: ""
                val campus = snapshot.getString("location") ?: snapshot.getString("campus") ?: snapshot.getString("address") ?: ""
                val addr = snapshot.getString("address") ?: ""
                val city = snapshot.getString("city") ?: ""
                val state = snapshot.getString("state") ?: ""
                val pin = snapshot.getString("pinCode") ?: snapshot.getString("pin") ?: ""
                val desc = snapshot.getString("description") ?: ""
                val warden = snapshot.getString("wardenName") ?: ""
                val floors = (snapshot.getLong("totalFloors") ?: 0L).toInt()
                val rooms = (snapshot.getLong("totalRooms") ?: 0L).toInt()
                val students = (snapshot.getLong("totalStudents") ?: 0L).toInt()

                val updatedHostel = HostelInfo(
                    hostelId = hostelId,
                    name = hName,
                    campus = campus,
                    address = addr,
                    city = city,
                    state = state,
                    pinCode = pin,
                    description = desc,
                    totalFloors = floors,
                    totalRooms = rooms,
                    totalStudents = students,
                    wardenName = warden,
                    contacts = _contacts.value
                )
                _hostelInfo.value = updatedHostel
                _isHostelLoading.value = false
                _hostelError.value = null

                val updatedStudent = _student.value.copy(hostelName = hName, wardenName = warden)
                if (updatedStudent.isActivated) {
                    setActivatedStudentAndHostel(context, updatedStudent, updatedHostel)
                } else {
                    _student.value = updatedStudent
                }
            }

    }

    fun ensureContacts() {
        val hostelId = activeHostelId ?: return
        if (contactsListener != null) return
        _isContactsLoading.value = true
        val firestore = FirebaseFirestore.getInstance()
        contactsListener = firestore.collection("hostels")
            .document(hostelId)
            .collection("contacts")
            .whereEqualTo("isActive", true)
            .addSnapshotListener { snapshot, error ->
                if (activeHostelId != hostelId) return@addSnapshotListener
                if (error != null || snapshot == null) {
                    _contactsError.value = when (error?.code) {
                        FirebaseFirestoreException.Code.PERMISSION_DENIED -> "You do not have permission to view hostel contacts."
                        FirebaseFirestoreException.Code.UNAVAILABLE -> "Contacts are temporarily unavailable. Check your connection and retry."
                        else -> "Unable to load hostel contacts right now. Please retry."
                    }
                    _isContactsLoading.value = false
                    return@addSnapshotListener
                }
                _contactsError.value = null

                val contactList = snapshot.documents.mapNotNull { doc ->
                    try {
                        if (doc.getBoolean("isActive") != true) return@mapNotNull null

                        val id = doc.id
                        val name = doc.getString("name") ?: ""
                        val role = doc.getString("role") ?: ""
                        val dept = doc.getString("department") ?: ""
                        val phone = doc.getString("phone") ?: doc.getString("phoneNumber") ?: ""
                        val email = doc.getString("email") ?: ""
                        val desc = doc.getString("description") ?: ""
                        val priority = (doc.getLong("priority") ?: 0L).toInt()
                        val title = doc.getString("title") ?: role.ifBlank { name }

                        ContactInfo(
                            contactId = id,
                            title = title,
                            name = name,
                            role = role,
                            department = dept,
                            phoneNumber = phone,
                            email = email,
                            description = desc,
                            isActive = true,
                            priority = priority
                        )
                    } catch (_: Exception) {
                        null
                    }
                }.sortedBy { it.priority }

                _contacts.value = contactList
                _hostelInfo.value = _hostelInfo.value.copy(contacts = contactList)
                _isContactsLoading.value = false
            }

    }

    fun ensureMessMenu(fullWeek: Boolean = false) {
        val hostelId = activeHostelId ?: return
        val day = SimpleDateFormat("EEEE", Locale.US).apply {
            timeZone = TimeZone.getTimeZone(IST_ZONE_ID)
        }.format(Date()).uppercase(Locale.US)
        val desiredScope = if (fullWeek || messMenuScope == "ALL") "ALL" else day
        if (messMenuScope == desiredScope && messMenuListener != null) {
            // Also roll the dashboard's cached menu at midnight when the whole week is loaded.
            if (desiredScope == "ALL") _messMenu.value = getMessMenuForOffset(0)
            return
        }
        messMenuListener?.remove()
        messMenuScope = desiredScope
        _isMessLoading.value = true
        val query = FirebaseFirestore.getInstance().collection("hostels")
            .document(hostelId)
            .collection("messMenus")
            .whereEqualTo("isPublished", true)
        val scopedQuery = if (desiredScope == "ALL") query else query.whereEqualTo(
            com.google.firebase.firestore.FieldPath.documentId(), desiredScope)
        messMenuListener = scopedQuery.addSnapshotListener { snapshot, error ->
                if (activeHostelId != hostelId || messMenuScope != desiredScope) return@addSnapshotListener
                if (error != null || snapshot == null) {
                    _messError.value = when (error?.code) {
                        FirebaseFirestoreException.Code.PERMISSION_DENIED -> "You do not have permission to view the mess menu."
                        FirebaseFirestoreException.Code.UNAVAILABLE -> "The mess menu is temporarily unavailable. Check your connection and retry."
                        else -> "Unable to load the mess menu right now. Please retry."
                    }
                    _isMessLoading.value = false
                    return@addSnapshotListener
                }
                _messError.value = null

                val resultMap = mutableMapOf<String, MessDayMenu>()

                snapshot.documents.forEach { doc ->
                    if (doc.getBoolean("isPublished") != true) return@forEach

                    val docIdUpper = doc.id.trim().uppercase(Locale.US)
                    val docDayUpper = (doc.getString("dayOfWeek") ?: "").trim().uppercase(Locale.US)
                    val docDate = doc.getString("date") ?: ""

                    val dayKey = when {
                        docDayUpper.isNotBlank() -> docDayUpper
                        docIdUpper in listOf("SUNDAY", "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY") -> docIdUpper
                        else -> docIdUpper
                    }

                    val breakfastItems = parseMealItems(doc, "breakfast")
                    val lunchItems = parseMealItems(doc, "lunch")
                    val snacksItems = parseMealItems(doc, "snacks").ifEmpty { parseMealItems(doc, "eveningSnacks") }
                    val dinnerItems = parseMealItems(doc, "dinner")

                    val breakfastTime = doc.getString("breakfastTime") ?: "07:30 AM – 09:30 AM"
                    val lunchTime = doc.getString("lunchTime") ?: "12:30 PM – 02:30 PM"
                    val snacksTime = doc.getString("snacksTime") ?: "05:00 PM – 06:00 PM"
                    val dinnerTime = doc.getString("dinnerTime") ?: "08:00 PM – 09:30 PM"

                    val mealsList = mutableListOf<MealItem>()

                    if (breakfastItems.isNotEmpty()) {
                        mealsList.add(MealItem(category = "Breakfast", timeText = breakfastTime, items = breakfastItems))
                    }
                    if (lunchItems.isNotEmpty()) {
                        mealsList.add(MealItem(category = "Lunch", timeText = lunchTime, items = lunchItems))
                    }
                    if (snacksItems.isNotEmpty()) {
                        mealsList.add(MealItem(category = "Evening Snacks", timeText = snacksTime, items = snacksItems))
                    }
                    if (dinnerItems.isNotEmpty()) {
                        mealsList.add(MealItem(category = "Dinner", timeText = dinnerTime, items = dinnerItems))
                    }

                    val dayMenu = MessDayMenu(
                        menuId = doc.id,
                        hostelId = hostelId,
                        date = docDate,
                        dayName = dayKey,
                        dateText = "",
                        meals = mealsList,
                        specialNote = doc.getString("specialNote").orEmpty(),
                        isPublished = true
                    )

                    resultMap[docIdUpper] = dayMenu
                    if (dayKey.isNotBlank()) {
                        resultMap[dayKey] = dayMenu
                    }
                    if (docDayUpper.isNotBlank()) {
                        resultMap[docDayUpper] = dayMenu
                    }
                    if (docDate.isNotBlank()) {
                        resultMap[docDate] = dayMenu
                    }
                }

                _weeklyMessMenus.value = resultMap
                _messMenu.value = getMessMenuForOffset(0)
                _isMessLoading.value = false
            }

    }

    private fun parseMealItems(doc: com.google.firebase.firestore.DocumentSnapshot, fieldName: String): List<String> {
        val raw = doc.get(fieldName) ?: return emptyList()
        return when (raw) {
            is String -> raw.split(",").map { it.trim() }.filter { it.isNotBlank() }
            is List<*> -> raw.mapNotNull { it?.toString()?.trim() }.filter { it.isNotBlank() }
            else -> {
                val str = raw.toString().trim()
                if (str.isNotBlank()) listOf(str) else emptyList()
            }
        }
    }

    fun getMessMenuForOffset(offsetDays: Int): MessDayMenu {
        val tz = TimeZone.getTimeZone(IST_ZONE_ID)
        val cal = Calendar.getInstance(tz)
        cal.add(Calendar.DAY_OF_YEAR, offsetDays)

        val dateSdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
        val dayOfWeekSdf = SimpleDateFormat("EEEE", Locale.US).apply { timeZone = tz }
        val displayDateSdf = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.US).apply { timeZone = tz }

        val targetDateStr = dateSdf.format(cal.time)
        val targetDayUpper = dayOfWeekSdf.format(cal.time).uppercase(Locale.US)
        val targetDisplayDateStr = displayDateSdf.format(cal.time)

        val map = _weeklyMessMenus.value
        val foundMenu = map[targetDayUpper] ?: map[targetDateStr]

        return if (foundMenu != null && foundMenu.isPublished && foundMenu.meals.isNotEmpty()) {
            foundMenu.copy(
                date = targetDateStr,
                dateText = targetDisplayDateStr,
                dayName = when (offsetDays) {
                    -1 -> "Yesterday"
                    0 -> "Today"
                    1 -> "Tomorrow"
                    else -> targetDayUpper
                }
            )
        } else {
            MessDayMenu(
                menuId = "",
                hostelId = _student.value.hostelId,
                date = targetDateStr,
                dayName = when (offsetDays) {
                    -1 -> "Yesterday"
                    0 -> "Today"
                    1 -> "Tomorrow"
                    else -> targetDayUpper
                },
                dateText = targetDisplayDateStr,
                meals = emptyList(),
                isPublished = false
            )
        }
    }

    fun retryContentListeners() {
        val context = appContext ?: return
        val hostelId = activeHostelId ?: return
        val studentId = activeStudentId ?: return
        stopRealtimeListeners()
        startRealtimeListeners(context, hostelId, studentId)
    }

    fun stopRealtimeListeners() {
        studentListener?.remove()
        studentListener = null
        profileVerification.value = null
        hostelListener?.remove()
        hostelListener = null
        noticesListener?.remove()
        noticesListener = null
        contactsListener?.remove()
        contactsListener = null
        messMenuListener?.remove()
        messMenuListener = null
        messMenuScope = null
        scheduleListener?.remove()
        scheduleListener = null
        activeHostelId = null
        activeStudentId = null
        StudentAttendanceRepository.stopAttendanceHistoryListener()
        // Session and attendance state belongs to the detached membership, not the next account.
        _attendanceSchedule.value = AttendanceScheduleConfig()
        _activeSession.value = null
        _nextSessionInfo.value = null
        _currentSessionRecord.value = null
        _hasMarkedCurrentSession.value = false
        _attendanceHistory.value = emptyList()
        _isHistoryLoading.value = false
        _historyError.value = null
        _notices.value = emptyList()
        _noticesError.value = null
        _contactsError.value = null
        _messError.value = null
        _contacts.value = emptyList()
        _weeklyMessMenus.value = emptyMap()
        _messMenu.value = MessDayMenu(isPublished = false)
    }

    fun recalculateActiveSessionState(sched: AttendanceScheduleConfig) {
        _attendanceSchedule.value = sched
        if (!sched.isConfigured || sched.morningStart.isBlank() || sched.morningEnd.isBlank() ||
            sched.eveningStart.isBlank() || sched.eveningEnd.isBlank()
        ) {
            _activeSession.value = null
            StudentAttendanceRepository.watchCurrentSession(null)
            _nextSessionInfo.value = null
            _hasMarkedCurrentSession.value = false
            _currentSessionRecord.value = null
            return
        }

        val tz = TimeZone.getTimeZone(IST_ZONE_ID)
        val cal = Calendar.getInstance(tz)
        val currentMins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

        val mStart = parseTimeToMins(sched.morningStart)
        val mEnd = parseTimeToMins(sched.morningEnd)
        val eStart = parseTimeToMins(sched.eveningStart)
        val eEnd = parseTimeToMins(sched.eveningEnd)

        val sessionDateSdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
        val displayDateSdf = SimpleDateFormat("d MMM yyyy", Locale.US).apply { timeZone = tz }
        val now = Date()
        val dateStrForId = sessionDateSdf.format(now)
        val dateStrForDisplay = displayDateSdf.format(now)

        val formattedMStart = formatTime12Hour(sched.morningStart)
        val formattedMEnd = formatTime12Hour(sched.morningEnd)
        val formattedEStart = formatTime12Hour(sched.eveningStart)
        val formattedEEnd = formatTime12Hour(sched.eveningEnd)

        when {
            StudentAttendanceRepository.isMinuteInWindow(currentMins, mStart, mEnd) -> {
                val sess = AttendanceSession(
                    id = "${dateStrForId}_MORNING",
                    sessionType = AttendanceSessionType.MORNING,
                    title = "Morning Attendance",
                    hostelName = _hostelInfo.value.name,
                    dateText = dateStrForDisplay,
                    startTimeText = formattedMStart,
                    endTimeText = formattedMEnd,
                    status = SessionStatus.ACTIVE,
                    cutoffTimeText = formattedMEnd
                )
                _activeSession.value = sess
                _nextSessionInfo.value = NextSessionInfo(
                    sessionType = AttendanceSessionType.EVENING,
                    title = "Evening Attendance",
                    timeRangeText = "$formattedEStart – $formattedEEnd"
                )
                StudentAttendanceRepository.watchCurrentSession(sess.id)
                if (!StudentAttendanceRepository.hasDedicatedCurrentSession(sess.id)) checkIfAlreadyMarked(sess.id)
            }
            StudentAttendanceRepository.isMinuteInWindow(currentMins, eStart, eEnd) -> {
                val sess = AttendanceSession(
                    id = "${dateStrForId}_EVENING",
                    sessionType = AttendanceSessionType.EVENING,
                    title = "Evening Attendance",
                    hostelName = _hostelInfo.value.name,
                    dateText = dateStrForDisplay,
                    startTimeText = formattedEStart,
                    endTimeText = formattedEEnd,
                    status = SessionStatus.ACTIVE,
                    cutoffTimeText = formattedEEnd
                )
                _activeSession.value = sess
                _nextSessionInfo.value = NextSessionInfo(
                    sessionType = AttendanceSessionType.MORNING,
                    title = "Morning Attendance (Tomorrow)",
                    timeRangeText = "$formattedMStart – $formattedMEnd"
                )
                StudentAttendanceRepository.watchCurrentSession(sess.id)
                if (!StudentAttendanceRepository.hasDedicatedCurrentSession(sess.id)) checkIfAlreadyMarked(sess.id)
            }
            else -> {
                _activeSession.value = null
                StudentAttendanceRepository.watchCurrentSession(null)
                _hasMarkedCurrentSession.value = false
                _currentSessionRecord.value = null

                val nextInfo = if (currentMins < mStart) {
                    NextSessionInfo(
                        sessionType = AttendanceSessionType.MORNING,
                        title = "Morning Attendance",
                        timeRangeText = "$formattedMStart – $formattedMEnd"
                    )
                } else if (currentMins < eStart) {
                    NextSessionInfo(
                        sessionType = AttendanceSessionType.EVENING,
                        title = "Evening Attendance",
                        timeRangeText = "$formattedEStart – $formattedEEnd"
                    )
                } else {
                    NextSessionInfo(
                        sessionType = AttendanceSessionType.MORNING,
                        title = "Morning Attendance (Tomorrow)",
                        timeRangeText = "$formattedMStart – $formattedMEnd"
                    )
                }
                _nextSessionInfo.value = nextInfo
            }
        }
    }

    private fun checkIfAlreadyMarked(sessionId: String) {
        if (sessionId.isBlank()) {
            _hasMarkedCurrentSession.value = false
            _currentSessionRecord.value = null
            return
        }
        val record = _attendanceHistory.value.firstOrNull {
            it.sessionId == sessionId && (it.status == AttendanceStatus.PRESENT || it.status == AttendanceStatus.ABSENT)
        }
        if (record != null) {
            _hasMarkedCurrentSession.value = true
            _currentSessionRecord.value = record
        } else {
            _hasMarkedCurrentSession.value = false
            _currentSessionRecord.value = null
        }
    }

    fun setActivatedStudentAndHostel(context: Context, updatedStudent: Student, updatedHostelInfo: HostelInfo) {
        _student.value = updatedStudent
        _hostelInfo.value = updatedHostelInfo

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_IS_ACTIVATED, true)
            .putString(KEY_STUDENT_ID, updatedStudent.id)
            .putString(KEY_STUDENT_UID, updatedStudent.uid)
            .putString(KEY_STUDENT_NAME, updatedStudent.name)
            .putString(KEY_FATHER_NAME, updatedStudent.fatherName)
            .putString(KEY_STUDENT_EMAIL, updatedStudent.email)
            .putString(KEY_STUDENT_PHONE, updatedStudent.phoneNumber)
            .putString(KEY_ROLL_NUMBER, updatedStudent.rollNumber)
            .putString(KEY_HOSTEL_ID, updatedStudent.hostelId)
            .putString(KEY_HOSTEL_NAME, updatedStudent.hostelName)
            .putString(KEY_HOSTEL_CODE, updatedStudent.hostelCode)
            .putString(KEY_CAMPUS, updatedHostelInfo.campus)
            .putString(KEY_ADDRESS, updatedHostelInfo.address)
            .putString(KEY_ROOM_NUMBER, updatedStudent.roomNumber)
            .putString(KEY_FLOOR_NUMBER, updatedStudent.floorNumber)
            .putString(KEY_COURSE, updatedStudent.course)
            .putString(KEY_BRANCH, updatedStudent.branch)
            .putString(KEY_YEAR, updatedStudent.year)
            .putString(KEY_WARDEN_NAME, updatedStudent.wardenName)
            .apply()
    }

    fun setHistoryLoading(loading: Boolean) {
        _isHistoryLoading.value = loading
    }

    fun setHistoryError(error: String?) {
        _historyError.value = error
        _isHistoryLoading.value = false
    }

    fun updateAttendanceHistory(records: List<AttendanceRecord>) {
        _attendanceHistory.value = records
        _isHistoryLoading.value = false
        _historyError.value = null
        val active = _activeSession.value
        if (active != null && !StudentAttendanceRepository.hasDedicatedCurrentSession(active.id)) {
            checkIfAlreadyMarked(active.id)
        }
    }

    fun updateCurrentSessionRecord(sessionId: String, record: AttendanceRecord?) {
        if (_activeSession.value?.id != sessionId) return
        _currentSessionRecord.value = record
        _hasMarkedCurrentSession.value = record != null
    }

    fun confirmCurrentSessionRecord(sessionId: String, record: AttendanceRecord) {
        if (_activeSession.value?.id != sessionId) return
        // A server listener may already have supplied the real timestamp.
        if (_currentSessionRecord.value?.sessionId != sessionId) updateCurrentSessionRecord(sessionId, record)
    }

    fun setHasMarkedCurrentSession(hasMarked: Boolean) {
        _hasMarkedCurrentSession.value = hasMarked
        val active = _activeSession.value
        if (active != null) {
            checkIfAlreadyMarked(active.id)
        }
    }

    fun markNoticeRead(noticeId: String) {
        if (noticeId.isBlank()) return
        readNoticeIds.add(noticeId)
        appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putStringSet(KEY_READ_NOTICE_IDS, HashSet(readNoticeIds))
            ?.apply()
        _notices.value = _notices.value.map { notice ->
            if (notice.id == noticeId) notice.copy(isUnread = false) else notice
        }
    }

    fun setAttendanceReminders(context: Context?, enabled: Boolean) {
        StudentNotificationPreferences.setAttendanceReminders(context, enabled)
        StudentFcmManager.syncNotificationPreferencesToServer(
            context = context,
            attendanceReminders = enabled,
            hostelNotices = noticeAlertsEnabled.value,
            importantAnnouncements = announcementsEnabled.value
        )
    }

    fun setAttendanceReminders(enabled: Boolean) {
        setAttendanceReminders(appContext, enabled)
    }

    fun setNoticeAlerts(context: Context?, enabled: Boolean) {
        StudentNotificationPreferences.setHostelNotices(context, enabled)
        StudentFcmManager.syncNotificationPreferencesToServer(
            context = context,
            attendanceReminders = attendanceRemindersEnabled.value,
            hostelNotices = enabled,
            importantAnnouncements = announcementsEnabled.value
        )
    }

    fun setNoticeAlerts(enabled: Boolean) {
        setNoticeAlerts(appContext, enabled)
    }

    fun setAnnouncements(context: Context?, enabled: Boolean) {
        StudentNotificationPreferences.setImportantAnnouncements(context, enabled)
        StudentFcmManager.syncNotificationPreferencesToServer(
            context = context,
            attendanceReminders = attendanceRemindersEnabled.value,
            hostelNotices = noticeAlertsEnabled.value,
            importantAnnouncements = enabled
        )
    }

    fun setAnnouncements(enabled: Boolean) {
        setAnnouncements(appContext, enabled)
    }

    fun setAppearancePreference(context: Context, pref: String) {
        _appearancePreference.value = pref
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_APPEARANCE_PREFERENCE, pref).apply()
    }

    fun setAppearancePreference(pref: String) {
        _appearancePreference.value = pref
    }

    private fun clearAccountLocalState(context: Context) {
        _student.value = Student(isActivated = false)
        _hostelInfo.value = HostelInfo()
        _isHostelLoading.value = false
        _hostelError.value = null
        _attendanceSchedule.value = AttendanceScheduleConfig()
        _activeSession.value = null
        _nextSessionInfo.value = null
        _hasMarkedCurrentSession.value = false
        _currentSessionRecord.value = null
        _attendanceHistory.value = emptyList()
        _isHistoryLoading.value = false
        _historyError.value = null
        _notices.value = emptyList()
        _isNoticesLoading.value = false
        _contacts.value = emptyList()
        _isContactsLoading.value = false
        _weeklyMessMenus.value = emptyMap()
        _messMenu.value = MessDayMenu(isPublished = false)
        _isMessLoading.value = false
        hasLoadedNotices = false
        readNoticeIds.clear()
        notifiedNoticeIds.clear()
        noticesSeededHostelId = ""

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .remove(KEY_IS_ACTIVATED)
            .remove(KEY_STUDENT_ID)
            .remove(KEY_STUDENT_UID)
            .remove(KEY_STUDENT_NAME)
            .remove(KEY_FATHER_NAME)
            .remove(KEY_STUDENT_EMAIL)
            .remove(KEY_STUDENT_PHONE)
            .remove(KEY_ROLL_NUMBER)
            .remove(KEY_HOSTEL_ID)
            .remove(KEY_HOSTEL_NAME)
            .remove(KEY_HOSTEL_CODE)
            .remove(KEY_CAMPUS)
            .remove(KEY_ADDRESS)
            .remove(KEY_ROOM_NUMBER)
            .remove(KEY_FLOOR_NUMBER)
            .remove(KEY_COURSE)
            .remove(KEY_BRANCH)
            .remove(KEY_YEAR)
            .remove(KEY_WARDEN_NAME)
            .remove(KEY_READ_NOTICE_IDS)
            .remove(KEY_NOTIFIED_NOTICE_IDS)
            .remove(KEY_NOTICES_SEEDED_HOSTEL_ID)
            .apply()

        StudentNotificationPreferences.resetToDefaults(context)
        StudentNotificationManager.cancelAllNotifications(context)
        com.veda.vedahostelstudents.data.reminder.AttendanceReminderManager.clearAllData(context)
    }

    /**
     * Best-effort FCM token cleanup while still authenticated, then full local/auth sign-out.
     */
    suspend fun signOutWithTokenCleanup(context: Context) {
        val currentStudent = _student.value
        val uid = try {
            FirebaseAuth.getInstance().currentUser?.uid
        } catch (_: Exception) {
            null
        }
        val hostelId = currentStudent.hostelId
        val studentId = currentStudent.id.ifBlank { currentStudent.studentId }

        withTimeoutOrNull(2500L) {
            StudentFcmManager.removeCurrentFcmToken(context, uid, hostelId, studentId)
        }
        signOut(context)
    }

    fun signOut(context: Context) {
        stopRealtimeListeners()
        clearAccountLocalState(context)

        try {
            FirebaseAuth.getInstance().signOut()
        } catch (_: Exception) {
        }
    }

    private fun parseTimeToMins(timeStr: String): Int {
        val parts = timeStr.trim().split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h * 60 + m
    }

    fun formatTime12Hour(time24: String): String {
        if (time24.isBlank()) return ""
        return try {
            val parts = time24.trim().split(":")
            if (parts.size >= 2) {
                val hours = parts[0].toInt()
                val minutes = parts[1].toInt()
                val amPm = if (hours >= 12) "PM" else "AM"
                val hour12 = when (hours % 12) {
                    0 -> 12
                    else -> hours % 12
                }
                String.format(Locale.US, "%02d:%02d %s", hour12, minutes, amPm)
            } else {
                time24
            }
        } catch (e: Exception) {
            time24
        }
    }
}
