package com.veda.vedahostelstudents.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.veda.vedahostelstudents.data.model.AttendanceRecord
import com.veda.vedahostelstudents.data.model.AttendanceSessionType
import com.veda.vedahostelstudents.data.model.AttendanceStatus
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object StudentAttendanceRepository {

    private const val IST_ZONE_ID = "Asia/Kolkata"
    private val SESSION_DATE_REGEX = Regex("^(\\d{4}-\\d{2}-\\d{2})_(MORNING|EVENING)$")

    private val auth: FirebaseAuth
        get() = FirebaseAuth.getInstance()

    private val firestore: FirebaseFirestore
        get() = FirebaseFirestore.getInstance()

    private var historyListener: ListenerRegistration? = null
    private var activeHistoryHostelId: String? = null
    private var activeHistoryStudentId: String? = null
    private var cachedRawRecords: List<AttendanceRecord> = emptyList()

    fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    internal fun isMinuteInWindow(currentMins: Int, startMins: Int, endMins: Int): Boolean {
        return if (startMins <= endMins) {
            currentMins in startMins until endMins
        } else {
            // Overnight wrap-around (e.g., 22:00 to 02:00)
            currentMins >= startMins || currentMins < endMins
        }
    }

    suspend fun markAttendance(
        context: Context,
        status: AttendanceStatus = AttendanceStatus.PRESENT
    ): Result<Unit> {
        if (status != AttendanceStatus.PRESENT && status != AttendanceStatus.ABSENT) {
            return Result.failure(IllegalArgumentException("Invalid attendance status: $status. Only PRESENT or ABSENT can be marked."))
        }

        if (!isNetworkAvailable(context)) {
            return Result.failure(Exception("Internet connection is required to mark attendance."))
        }

        val user = auth.currentUser
            ?: return Result.failure(Exception("Authentication required."))

        val student = HostelRepository.student.value
        val hostelId = student.hostelId
        val studentId = student.id.ifBlank { student.studentId }

        if (!student.isActivated || hostelId.isBlank() || studentId.isBlank()) {
            return Result.failure(Exception("Student profile or hostel mapping missing."))
        }

        if (student.uid.isNotBlank() && student.uid != user.uid) {
            return Result.failure(Exception("Account verification mismatch. Please sign in again."))
        }

        val schedule = HostelRepository.attendanceSchedule.value
        if (!schedule.isConfigured) {
            return Result.failure(Exception("Attendance schedule is not configured yet."))
        }

        val tz = TimeZone.getTimeZone(IST_ZONE_ID)
        val cal = Calendar.getInstance(tz)
        val currentMins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

        val dateSdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
        val dateStr = dateSdf.format(cal.time)

        val mStart = parseTimeToMins(schedule.morningStart)
        val mEnd = parseTimeToMins(schedule.morningEnd)
        val eStart = parseTimeToMins(schedule.eveningStart)
        val eEnd = parseTimeToMins(schedule.eveningEnd)

        val sessionType: AttendanceSessionType = when {
            isMinuteInWindow(currentMins, mStart, mEnd) -> AttendanceSessionType.MORNING
            isMinuteInWindow(currentMins, eStart, eEnd) -> AttendanceSessionType.EVENING
            else -> return Result.failure(Exception("No attendance session is active right now."))
        }

        val sessionTypeStr = sessionType.name
        val sessionId = "${dateStr}_$sessionTypeStr"
        val recordId = "${sessionId}_$studentId"

        val recordRef = firestore.collection("hostels")
            .document(hostelId)
            .collection("attendanceRecords")
            .document(recordId)

        return try {
            firestore.runTransaction { transaction ->
                val recordSnap = transaction.get(recordRef)
                if (recordSnap.exists()) {
                    throw IllegalStateException("ALREADY_MARKED")
                }

                val recordData = hashMapOf(
                    "recordId" to recordId,
                    "sessionId" to sessionId,
                    "studentId" to studentId,
                    "studentUid" to user.uid,
                    "hostelId" to hostelId,
                    "sessionType" to sessionTypeStr,
                    "status" to status.name,
                    "markedAt" to FieldValue.serverTimestamp()
                )

                transaction.set(recordRef, recordData)
            }.await()

            HostelRepository.setHasMarkedCurrentSession(true)
            com.veda.vedahostelstudents.data.reminder.AttendanceReminderManager.onAttendanceMarked(context, sessionType)
            Result.success(Unit)
        } catch (e: Exception) {
            val msg = e.message ?: ""
            when {
                msg.contains("ALREADY_MARKED") ||
                    (e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.ALREADY_EXISTS) ->
                    Result.failure(Exception("Attendance already marked."))
                e is FirebaseNetworkException || msg.contains("Internet connection") ->
                    Result.failure(Exception("Internet connection is required to mark attendance."))
                e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    Result.failure(Exception("Attendance could not be marked. The session may have ended."))
                msg.contains("PERMISSION_DENIED") ->
                    Result.failure(Exception("Attendance could not be marked. The session may have ended."))
                else -> Result.failure(Exception("Attendance could not be marked. Please try again."))
            }
        }
    }

    fun retryHistory() {
        if (HostelRepository.isHistoryLoading.value) return
        val hostel = activeHistoryHostelId ?: return
        val student = activeHistoryStudentId ?: return
        stopAttendanceHistoryListener()
        startAttendanceHistoryListener(hostel, student)
    }

    fun startAttendanceHistoryListener(hostelId: String, studentId: String) {
        if (hostelId.isBlank() || studentId.isBlank()) return
        if (activeHistoryHostelId == hostelId && activeHistoryStudentId == studentId && historyListener != null) {
            return
        }

        stopAttendanceHistoryListener()
        activeHistoryHostelId = hostelId
        activeHistoryStudentId = studentId
        HostelRepository.setHistoryLoading(true)

        historyListener = firestore.collection("hostels")
            .document(hostelId)
            .collection("attendanceRecords")
            .whereEqualTo("studentId", studentId)
            .addSnapshotListener { snapshot, error ->
                if (activeHistoryHostelId != hostelId || activeHistoryStudentId != studentId) return@addSnapshotListener
                if (error != null) {
                    if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        cachedRawRecords = emptyList()
                        HostelRepository.updateAttendanceHistory(emptyList())
                    }
                    HostelRepository.setHistoryError("Unable to load attendance history.")
                    return@addSnapshotListener
                }

                if (snapshot == null) {
                    HostelRepository.setHistoryError("Unable to load attendance history.")
                    return@addSnapshotListener
                }

                val tz = TimeZone.getTimeZone(IST_ZONE_ID)
                val timeFormatter = SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.US).apply {
                    timeZone = tz
                }
                val dateOnlyFormatter = SimpleDateFormat("dd MMM yyyy", Locale.US).apply {
                    timeZone = tz
                }
                val timeOnlyFormatter = SimpleDateFormat("hh:mm a", Locale.US).apply {
                    timeZone = tz
                }
                val monthYearFormatter = SimpleDateFormat("MMMM yyyy", Locale.US).apply {
                    timeZone = tz
                }
                val sessionDateParser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                    timeZone = tz
                    isLenient = false
                }

                val rawList = snapshot.documents.mapNotNull { doc ->
                    try {
                        val recId = doc.id
                        val sessId = doc.getString("sessionId") ?: ""
                        val typeStr = doc.getString("sessionType") ?: ""
                        val sessType = when {
                            typeStr.equals("EVENING", ignoreCase = true) || sessId.endsWith("_EVENING") ->
                                AttendanceSessionType.EVENING
                            typeStr.equals("MORNING", ignoreCase = true) || sessId.endsWith("_MORNING") ->
                                AttendanceSessionType.MORNING
                            else -> return@mapNotNull null
                        }

                        val statusStr = doc.getString("status") ?: return@mapNotNull null
                        val status = when (statusStr.uppercase(Locale.US)) {
                            "ABSENT" -> AttendanceStatus.ABSENT
                            "PRESENT" -> AttendanceStatus.PRESENT
                            else -> return@mapNotNull null
                        }

                        // Use actual server timestamp; if pending local write, derive date from sessionId without fabricating a clock time.
                        val serverTimestamp: Date? = doc.getTimestamp("markedAt")?.toDate()
                        val sessionDateFallback: Date? = SESSION_DATE_REGEX.matchEntire(sessId)
                            ?.groupValues?.getOrNull(1)
                            ?.let { datePart -> runCatching { sessionDateParser.parse(datePart) }.getOrNull() }

                        val displayDate = serverTimestamp ?: sessionDateFallback

                        AttendanceRecord(
                            id = recId,
                            recordId = recId,
                            sessionId = sessId,
                            sessionType = sessType,
                            title = sessType.displayName,
                            dateTimeText = when {
                                serverTimestamp != null -> timeFormatter.format(serverTimestamp)
                                sessionDateFallback != null -> "${dateOnlyFormatter.format(sessionDateFallback)} • Syncing"
                                else -> "Syncing"
                            },
                            dateText = displayDate?.let { dateOnlyFormatter.format(it) } ?: "",
                            timeText = serverTimestamp?.let { timeOnlyFormatter.format(it) } ?: "Syncing",
                            monthYearText = displayDate?.let { monthYearFormatter.format(it) } ?: "",
                            status = status,
                            markedAt = serverTimestamp ?: sessionDateFallback
                        )
                    } catch (_: Exception) {
                        null
                    }
                }

                cachedRawRecords = rawList
                refreshAttendanceHistory()
            }
    }

    fun stopAttendanceHistoryListener() {
        historyListener?.remove()
        historyListener = null
        activeHistoryHostelId = null
        activeHistoryStudentId = null
        cachedRawRecords = emptyList()
    }

    fun refreshAttendanceHistory() {
        val schedule = HostelRepository.attendanceSchedule.value
        val fullList = buildFullAttendanceHistory(cachedRawRecords, schedule)
        HostelRepository.updateAttendanceHistory(fullList)
    }

    fun buildFullAttendanceHistory(
        rawRecords: List<AttendanceRecord>,
        schedule: AttendanceScheduleConfig,
        daysBack: Int = 30
    ): List<AttendanceRecord> {
        return rawRecords.sortedWith(
            compareByDescending<AttendanceRecord> { it.markedAt?.time ?: 0L }
                .thenByDescending { it.sessionId }
        )
    }

    private fun parseTimeToMins(timeStr: String): Int {
        val parts = timeStr.trim().split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h * 60 + m
    }
}
