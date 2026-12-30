package com.veda.vedahostelstudents.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import com.google.firebase.firestore.Source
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
    // Lexicographic ID order puts MORNING before EVENING on the same date.
    // Read one extra row on demand so the latest two real sessions are not lost at a date boundary.
    private const val RECENT_LIMIT = 3L
    private var currentSessionListener: ListenerRegistration? = null
    private var watchedSessionId: String? = null
    private var currentSessionFallback = false
    private const val HISTORY_PAGE_SIZE = 20L
    private var generation = 0
    private val _historyPage = MutableStateFlow(HistoryPage())
    val historyPage = _historyPage.asStateFlow()

    data class HistoryPage(
        val records: List<AttendanceRecord> = emptyList(),
        val loading: Boolean = false,
        val hasMore: Boolean = true,
        val error: String? = null
    )
    private var pageCursor: DocumentSnapshot? = null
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
            val pending = try { recordRef.get(Source.CACHE).await().metadata.hasPendingWrites() }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { false }
            if (pending) return Result.failure(Exception("Your previous submission is still syncing."))
            // The deterministic ID and create-only student rule enforce first-write-wins.
            // A separate transactional read is unnecessary for successful check-ins.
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
            val confirmed = withTimeoutOrNull(20_000L) {
                recordRef.set(recordData).await()
                true
            } == true
            if (!confirmed) {
                return Result.failure(Exception("Attendance is still syncing. Wait for confirmation before trying again."))
            }

            if (auth.currentUser?.uid == user.uid &&
                HostelRepository.student.value.hostelId == hostelId &&
                HostelRepository.student.value.id.ifBlank { HostelRepository.student.value.studentId } == studentId) {
                HostelRepository.confirmCurrentSessionRecord(sessionId, AttendanceRecord(
                    id = recordId, sessionId = sessionId, sessionType = sessionType, status = status
                ))
            }
            com.veda.vedahostelstudents.data.reminder.AttendanceReminderManager.onAttendanceMarked(context, sessionType)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = e.message ?: ""
            when {
                e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.ALREADY_EXISTS ->
                    Result.failure(Exception("Attendance already marked."))
                e is FirebaseNetworkException || msg.contains("Internet connection") ->
                    Result.failure(Exception("Internet connection is required to mark attendance."))
                e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED -> {
                    // Read only on rejection to distinguish a duplicate from a closed session.
                    val alreadyMarked = withTimeoutOrNull(5_000L) {
                        try { recordRef.get(Source.SERVER).await().exists() }
                        catch (cancelled: CancellationException) { throw cancelled }
                        catch (_: Exception) { false }
                    } == true
                    Result.failure(Exception(if (alreadyMarked) "Attendance already marked."
                        else "Attendance could not be marked. The session may have ended."))
                }
                msg.contains("PERMISSION_DENIED") ->
                    Result.failure(Exception("Attendance could not be marked. The session may have ended."))
                else -> Result.failure(Exception("Attendance could not be marked. Please try again."))
            }
        }
    }

    fun retryHistory() {
        if (HostelRepository.isHistoryLoading.value) return
        historyListener?.remove()
        historyListener = null
        ensureRecentAttendanceListener()
    }

    private fun historyQuery(hostelId: String, studentId: String) =
        firestore.collection("hostels").document(hostelId).collection("attendanceRecords")
            .whereEqualTo("studentId", studentId)
            .orderBy(FieldPath.documentId(), Query.Direction.DESCENDING)

    // Bind the membership without starting a query. Outside an attendance window,
    // the Today screen does not need any attendance records.
    fun bindAttendanceScope(hostelId: String, studentId: String) {
        if (hostelId.isBlank() || studentId.isBlank()) return
        if (activeHistoryHostelId == hostelId && activeHistoryStudentId == studentId) return
        stopAttendanceHistoryListener()
        activeHistoryHostelId = hostelId
        activeHistoryStudentId = studentId
    }

    fun hasDedicatedCurrentSession(sessionId: String): Boolean =
        watchedSessionId == sessionId && currentSessionListener != null && !currentSessionFallback

    // An active session only needs its deterministic document, not an attendance-history query.
    // If an older deployed ruleset denies the missing-document read, fall back to the scoped journal.
    fun watchCurrentSession(sessionId: String?) {
        val hostel = activeHistoryHostelId ?: return
        val student = activeHistoryStudentId ?: return
        if (watchedSessionId == sessionId) return
        currentSessionListener?.remove()
        currentSessionListener = null
        watchedSessionId = sessionId
        currentSessionFallback = false
        if (sessionId == null) return
        HostelRepository.updateCurrentSessionRecord(sessionId, null)
        val recordId = "${sessionId}_$student"
        currentSessionListener = firestore.collection("hostels").document(hostel)
            .collection("attendanceRecords").document(recordId)
            .addSnapshotListener(com.google.firebase.firestore.MetadataChanges.INCLUDE) { snapshot, error ->
                if (activeHistoryHostelId != hostel || activeHistoryStudentId != student ||
                    watchedSessionId != sessionId) return@addSnapshotListener
                if (error != null) {
                    currentSessionFallback = true
                    if (cachedRawRecords.isNotEmpty()) refreshAttendanceHistory()
                    ensureRecentAttendanceListener()
                    return@addSnapshotListener
                }
                if (snapshot == null || snapshot.metadata.hasPendingWrites()) return@addSnapshotListener
                if (!snapshot.exists()) {
                    if (!snapshot.metadata.isFromCache) HostelRepository.updateCurrentSessionRecord(sessionId, null)
                    return@addSnapshotListener
                }
                val record = decode(listOf(snapshot)).firstOrNull { it.sessionId == sessionId }
                if (record != null || !snapshot.metadata.isFromCache) {
                    HostelRepository.updateCurrentSessionRecord(sessionId, record)
                }
            }
    }

    // The recent journal is only subscribed to when the student opens Activity (or a fallback is needed).
    fun ensureRecentAttendanceListener() {
        val hostelId = activeHistoryHostelId ?: return
        val studentId = activeHistoryStudentId ?: return
        if (historyListener != null) return
        HostelRepository.setHistoryLoading(true)

        historyListener = historyQuery(hostelId, studentId).limit(RECENT_LIMIT)
            .addSnapshotListener(com.google.firebase.firestore.MetadataChanges.INCLUDE) { snapshot, error ->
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

                val rawList = decode(snapshot.documents)
                cachedRawRecords = rawList
                refreshAttendanceHistory()
            }
    }

    private fun decode(documents: List<DocumentSnapshot>): List<AttendanceRecord> {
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

        return documents.mapNotNull { doc ->
            if (doc.metadata.hasPendingWrites()) return@mapNotNull null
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

    }

    // Cursor pages are fetched only when the student opens the full journal.
    suspend fun loadHistoryPage(reset: Boolean = false) {
        val hostel = activeHistoryHostelId ?: return
        val student = activeHistoryStudentId ?: return
        if (_historyPage.value.loading && !reset) return
        if (!reset && !_historyPage.value.hasMore) return
        if (reset) {
            generation++
            pageCursor = null
            _historyPage.value = HistoryPage()
        }
        val request = generation
        _historyPage.value = _historyPage.value.copy(loading = true, error = null)
        try {
            val query = historyQuery(hostel, student).limit(HISTORY_PAGE_SIZE)
            val snapshot = (pageCursor?.let { query.startAfter(it) } ?: query).get().await()
            if (request != generation || activeHistoryHostelId != hostel || activeHistoryStudentId != student) return
            val docs = snapshot.documents
            pageCursor = docs.lastOrNull() ?: pageCursor
            val combined = sortBySession((_historyPage.value.records + decode(docs)).distinctBy { it.recordId })
            _historyPage.value = HistoryPage(
                records = combined,
                hasMore = docs.size.toLong() == HISTORY_PAGE_SIZE && !snapshot.metadata.isFromCache,
                error = if (snapshot.metadata.isFromCache) "Showing cached records. Connect to load the complete history." else null
            )
            // Do not advance an authoritative paging cursor through an incomplete offline cache.
            if (snapshot.metadata.isFromCache) pageCursor = null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (request == generation) _historyPage.value = _historyPage.value.copy(
                error = "Could not load attendance history. Retry when connected.")
        } finally {
            if (request == generation) _historyPage.value = _historyPage.value.copy(loading = false)
        }
    }

    fun stopAttendanceHistoryListener() {
        historyListener?.remove()
        historyListener = null
        currentSessionListener?.remove()
        currentSessionListener = null
        watchedSessionId = null
        currentSessionFallback = false
        activeHistoryHostelId = null
        activeHistoryStudentId = null
        cachedRawRecords = emptyList()
        generation++
        pageCursor = null
        _historyPage.value = HistoryPage()
    }

    fun refreshAttendanceHistory() {
        val schedule = HostelRepository.attendanceSchedule.value
        val fullList = buildFullAttendanceHistory(cachedRawRecords, schedule).take(2)
        HostelRepository.updateAttendanceHistory(fullList)
    }

    fun buildFullAttendanceHistory(
        rawRecords: List<AttendanceRecord>,
        schedule: AttendanceScheduleConfig,
        daysBack: Int = 30
    ): List<AttendanceRecord> {
        return sortBySession(rawRecords)
    }

    internal fun sortBySession(records: List<AttendanceRecord>): List<AttendanceRecord> =
        records.sortedWith(
            compareByDescending<AttendanceRecord> { it.sessionId.substringBefore('_') }
                .thenByDescending { it.sessionType == AttendanceSessionType.EVENING }
                .thenByDescending { it.markedAt?.time ?: 0L }
                .thenByDescending { it.recordId }
        )

    private fun parseTimeToMins(timeStr: String): Int {
        val parts = timeStr.trim().split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h * 60 + m
    }
}
