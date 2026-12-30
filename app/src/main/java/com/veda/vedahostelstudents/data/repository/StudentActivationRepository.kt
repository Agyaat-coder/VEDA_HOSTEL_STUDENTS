package com.veda.vedahostelstudents.data.repository

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.functions.FirebaseFunctionsException
import com.veda.vedahostelstudents.data.model.HostelInfo
import com.veda.vedahostelstudents.data.model.Student
import kotlinx.coroutines.tasks.await

enum class ActivationResult {
    SUCCESS,
    INVALID_CODE,
    INVALID_DETAILS,
    INVALID_PHONE,
    HOSTEL_INACTIVE,
    ALREADY_USED,
    ALREADY_ACTIVATED,
    ACCOUNT_DEACTIVATED,
    DUPLICATE_KEY,
    CONFLICTING_MAPPING,
    TOO_MANY_ATTEMPTS,
    NETWORK_ERROR,
    PERMISSION_DENIED,
    SERVICE_UNAVAILABLE,
    TIMEOUT,
    GENERIC_ERROR
}

data class StudentRegistrationInput(
    val hostelCode: String,
    val fullName: String,
    val fatherName: String,
    val branch: String,
    val roomNumber: String,
    val phoneNumber: String
)

enum class AccountSetupResult {
    SUCCESS,
    EMAIL_ALREADY_IN_USE,
    WEAK_PASSWORD,
    INVALID_EMAIL,
    PASSWORD_TOO_SHORT,
    PASSWORDS_DONT_MATCH,
    NETWORK_ERROR,
    NOT_AUTHENTICATED,
    GENERIC_ERROR
}

enum class LoginResult {
    SUCCESS,
    INVALID_CREDENTIALS,
    USER_NOT_FOUND,
    NETWORK_ERROR,
    GENERIC_ERROR
}

object StudentActivationRepository {

    private const val TAG = "StudentActivation"
    private val ACTIVATION_CODE_REGEX = Regex("^[A-Z0-9-]{6,32}$")
    private val HOSTEL_CODE_REGEX = Regex("^[A-Z0-9_-]{4,32}$")
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val DEACTIVATED_STATUSES = setOf(
        "DEACTIVATED", "DISABLED", "REVOKED", "INACTIVE", "REMOVED", "DELETED"
    )

    private val auth: FirebaseAuth
        get() = FirebaseAuth.getInstance()

    private val firestore: FirebaseFirestore
        get() = FirebaseFirestore.getInstance()

    fun normalizeActivationCode(rawCode: String): String {
        return rawCode.trim().uppercase()
    }

    fun isValidActivationCodeFormat(rawCode: String): Boolean {
        val normalized = normalizeActivationCode(rawCode)
        return normalized.isNotBlank() && ACTIVATION_CODE_REGEX.matches(normalized)
    }

    fun normalizeHostelCode(rawCode: String): String {
        return rawCode.trim().uppercase()
    }

    fun isValidHostelCodeFormat(rawCode: String): Boolean {
        val normalized = normalizeHostelCode(rawCode)
        return normalized.isNotBlank() && HOSTEL_CODE_REGEX.matches(normalized)
    }

    fun normalizePhone(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        return if (digits.length == 12 && digits.startsWith("91")) digits.substring(2) else digits
    }

    fun isValidPhone(rawPhone: String): Boolean {
        val digits = normalizePhone(rawPhone)
        return digits.length == 10
    }

    fun deriveFloorFromRoom(roomNumber: String): String {
        val digitsOnly = roomNumber.filter { it.isDigit() }
        return when {
            digitsOnly.length >= 3 -> {
                val floorNum = digitsOnly.substring(0, digitsOnly.length - 2).toIntOrNull()
                if (floorNum != null && floorNum > 0) "Floor $floorNum" else ""
            }
            digitsOnly.isNotEmpty() -> "Floor 1"
            else -> ""
        }
    }

    fun normalizeRoomId(roomNumber: String): String {
        val norm = roomNumber.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
        return if (norm.isNotBlank()) "ROOM_$norm" else ""
    }

    fun isStudentDocDeactivated(doc: DocumentSnapshot): Boolean {
        if (doc.getBoolean("isActive") == false) return true
        if (doc.getBoolean("deactivated") == true) return true
        if (doc.getBoolean("isDeactivated") == true) return true
        if (doc.getBoolean("disabled") == true) return true
        val status = doc.getString("status")?.trim()?.uppercase() ?: ""
        val activationStatus = doc.getString("activationStatus")?.trim()?.uppercase() ?: ""
        return status in DEACTIVATED_STATUSES || activationStatus in DEACTIVATED_STATUSES
    }

    fun isStudentDocActivated(doc: DocumentSnapshot): Boolean {
        return doc.getBoolean("activated") == true || doc.getBoolean("isActivated") == true
    }

    private fun isTransientFirestoreError(e: Exception): Boolean {
        if (e is FirebaseNetworkException) return true
        if (e is FirebaseFirestoreException) {
            return e.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                e.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
        }
        val msg = e.message ?: ""
        return msg.contains("UNAVAILABLE", ignoreCase = true) ||
            msg.contains("DEADLINE_EXCEEDED", ignoreCase = true) ||
            msg.contains("network", ignoreCase = true)
    }

    suspend fun ensureAnonymousAuth(): Pair<String?, ActivationResult?> {
        return try {
            val user = auth.currentUser
            if (user != null) {
                Pair(user.uid, null)
            } else {
                val authResult = auth.signInAnonymously().await()
                val uid = authResult.user?.uid
                if (uid != null) {
                    Pair(uid, null)
                } else {
                    Log.e(TAG, "AuthResult returned null user")
                    Pair(null, ActivationResult.GENERIC_ERROR)
                }
            }
        } catch (e: Exception) {
            val errorCode = (e as? FirebaseAuthException)?.errorCode ?: "NONE"
            Log.e(TAG, "ensureAnonymousAuth error class=${e.javaClass.simpleName} code=$errorCode")
            val errorResult = when {
                e is FirebaseNetworkException ||
                    e.message?.contains("network-request-failed") == true ||
                    errorCode == "ERROR_NETWORK_REQUEST_FAILED" -> ActivationResult.NETWORK_ERROR
                errorCode == "ERROR_ADMIN_RESTRICTED_OPERATION" ||
                    errorCode == "ERROR_OPERATION_NOT_ALLOWED" -> ActivationResult.SERVICE_UNAVAILABLE
                e is FirebaseAuthException -> ActivationResult.SERVICE_UNAVAILABLE
                else -> ActivationResult.GENERIC_ERROR
            }
            Pair(null, errorResult)
        }
    }

    /**
     * Verifies the currently authenticated UID against its server-managed studentUsers mapping
     * and student document. Preserves cached session during temporary offline/network failures;
     * signs out only when the backend authoritatively reports deletion, deactivation, reassignment,
     * or permission denial.
     */
    suspend fun checkExistingStudentSession(
        context: Context,
        allowOfflineFallback: Boolean = true
    ): Student? {
        val currentUser = auth.currentUser ?: return null
        val currentUid = currentUser.uid

        val cachedStudent = HostelRepository.student.value.takeIf {
            it.isActivated && it.uid == currentUid
        }
        // For returning students, init already starts the authoritative self-profile listener.
        // Explicit sign-in and a missing cache keep the full server mapping verification below.
        if (allowOfflineFallback && cachedStudent != null && cachedStudent.hostelId.isNotBlank() &&
            cachedStudent.id.ifBlank { cachedStudent.studentId }.isNotBlank()) {
            return HostelRepository.awaitCachedSessionVerification(context, cachedStudent)
        }
        if (allowOfflineFallback && !StudentAttendanceRepository.isNetworkAvailable(context)) {
            if (cachedStudent != null && (cachedStudent.uid.isBlank() || cachedStudent.uid == currentUid)) {
                return cachedStudent
            }
            return null
        }

        return try {
            val source = if (StudentAttendanceRepository.isNetworkAvailable(context)) {
                Source.SERVER
            } else {
                Source.DEFAULT
            }

            val userMappingSnap = firestore.collection("studentUsers")
                .document(currentUid)
                .get(source)
                .await()

            if (!userMappingSnap.exists()) {
                if (!userMappingSnap.metadata.isFromCache) {
                    HostelRepository.signOut(context)
                    return null
                }
                return if (allowOfflineFallback) cachedStudent else null
            }

            val mappingActive = userMappingSnap.getBoolean("isActivated") == true &&
                userMappingSnap.getBoolean("isActive") != false
            val studentId = userMappingSnap.getString("studentId") ?: ""
            val hostelId = userMappingSnap.getString("hostelId") ?: ""
            val mappingUid = userMappingSnap.getString("studentUid")

            if (!mappingActive || studentId.isBlank() || hostelId.isBlank() ||
                (!mappingUid.isNullOrBlank() && mappingUid != currentUid)
            ) {
                if (!userMappingSnap.metadata.isFromCache) {
                    HostelRepository.signOut(context)
                }
                return null
            }

            val stDoc = firestore.collection("hostels")
                .document(hostelId)
                .collection("students")
                .document(studentId)
                .get(source)
                .await()

            if (!stDoc.exists()) {
                if (!stDoc.metadata.isFromCache) {
                    HostelRepository.signOut(context)
                    return null
                }
                return if (allowOfflineFallback) cachedStudent else null
            }

            val docUid = stDoc.getString("studentUid") ?: ""
            val docHostelId = stDoc.getString("hostelId") ?: hostelId
            val isActivated = isStudentDocActivated(stDoc)
            val isDeactivated = isStudentDocDeactivated(stDoc)

            if (!isActivated || isDeactivated || docUid != currentUid || docHostelId != hostelId) {
                HostelRepository.signOut(context)
                return null
            }

            val (student, _) = fetchStudentAndHostelFromFirestore(context, stDoc, currentUid)
            HostelRepository.startRealtimeListeners(context, hostelId, studentId)
            student
        } catch (e: Exception) {
            Log.e(TAG, "checkExistingStudentSession error class=${e.javaClass.simpleName}")
            if (e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                HostelRepository.signOut(context)
                return null
            }
            if (allowOfflineFallback && isTransientFirestoreError(e) && cachedStudent != null &&
                (cachedStudent.uid.isBlank() || cachedStudent.uid == currentUid)
            ) {
                return cachedStudent
            }
            null
        }
    }

    /**
     * Spark-plan self-registration using a shared Hostel Code (no Cloud Functions required).
     * Looks up hostelCodes/{CODE} directly, validates the student-provided details, and
     * atomically creates studentUsers/{uid} and hostels/{hostelId}/students/{uid}.
     */
    suspend fun joinHostelWithCode(
        context: Context,
        input: StudentRegistrationInput
    ): ActivationResult {
        val code = normalizeHostelCode(input.hostelCode)
        val fullName = input.fullName.trim()
        val fatherName = input.fatherName.trim()
        val branch = input.branch.trim()
        val roomNumber = input.roomNumber.trim()
        val phone = normalizePhone(input.phoneNumber)

        if (!isValidHostelCodeFormat(code)) {
            return ActivationResult.INVALID_CODE
        }
        if (fullName.length < 2 || fatherName.length < 2 || branch.isBlank() || roomNumber.isBlank()) {
            return ActivationResult.INVALID_DETAILS
        }
        if (!isValidPhone(phone)) {
            return ActivationResult.INVALID_PHONE
        }

        val (uid, authError) = ensureAnonymousAuth()
        if (uid == null || authError != null) {
            return authError ?: ActivationResult.NETWORK_ERROR
        }

        if (!StudentAttendanceRepository.isNetworkAvailable(context)) {
            return ActivationResult.NETWORK_ERROR
        }

        return try {
            // Check if this auth UID is already linked to a hostel.
            val existingMapping = firestore.collection("studentUsers")
                .document(uid)
                .get(Source.SERVER)
                .await()

            if (existingMapping.exists()) {
                val existingHostelId = existingMapping.getString("hostelId").orEmpty()
                val existingStudentId = existingMapping.getString("studentId").orEmpty()
                if (existingHostelId.isNotBlank() && existingStudentId.isNotBlank()) {
                    val hydrate = verifyAndHydrateActivatedStudent(context, uid, existingHostelId, existingStudentId)
                    return if (hydrate == ActivationResult.SUCCESS) ActivationResult.SUCCESS else hydrate
                }
                return ActivationResult.CONFLICTING_MAPPING
            }

            // Look up the exact hostel code document (no list/enumeration allowed).
            val codeSnap = firestore.collection("hostelCodes")
                .document(code)
                .get(Source.SERVER)
                .await()

            if (!codeSnap.exists()) {
                return ActivationResult.INVALID_CODE
            }

            val isActive = codeSnap.getBoolean("isActive") != false
            val hostelId = codeSnap.getString("hostelId")?.trim().orEmpty()
            val hostelName = codeSnap.getString("hostelName")?.trim().orEmpty().ifBlank { "My Hostel" }
            val wardenName = codeSnap.getString("wardenName")?.trim().orEmpty().ifBlank { "Warden" }

            if (hostelId.isBlank()) {
                return ActivationResult.INVALID_CODE
            }
            if (!isActive) {
                return ActivationResult.HOSTEL_INACTIVE
            }

            val floor = deriveFloorFromRoom(roomNumber)
            val roomId = normalizeRoomId(roomNumber)

            val mappingRef = firestore.collection("studentUsers").document(uid)
            val studentRef = firestore.collection("hostels")
                .document(hostelId)
                .collection("students")
                .document(uid)

            val mappingData = hashMapOf(
                "studentUid" to uid,
                "studentId" to uid,
                "hostelId" to hostelId,
                "hostelCode" to code,
                "isActivated" to true,
                "isActive" to true,
                "joinedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val studentData = hashMapOf(
                "studentId" to uid,
                "studentUid" to uid,
                "hostelId" to hostelId,
                "hostelName" to hostelName,
                "hostelCode" to code,
                "fullName" to fullName,
                "name" to fullName,
                "fatherName" to fatherName,
                "branch" to branch,
                "roomNumber" to roomNumber,
                "roomId" to roomId,
                "floor" to floor,
                "phone" to phone,
                "course" to "B.Tech",
                "year" to "1st Year",
                "wardenName" to wardenName,
                "activated" to true,
                "isActivated" to true,
                "isActive" to true,
                "deactivated" to false,
                "activationStatus" to "ACTIVATED",
                "joinedVia" to "HOSTEL_CODE",
                "createdAt" to FieldValue.serverTimestamp(),
                "activatedAt" to FieldValue.serverTimestamp()
            )

            val batch = firestore.batch()
            batch.set(mappingRef, mappingData)
            batch.set(studentRef, studentData)
            batch.commit().await()

            verifyAndHydrateActivatedStudent(context, uid, hostelId, uid)
        } catch (e: Exception) {
            Log.e(TAG, "joinHostelWithCode error class=${e.javaClass.simpleName}", e)
            when {
                e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    ActivationResult.PERMISSION_DENIED
                e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.ALREADY_EXISTS ->
                    ActivationResult.ALREADY_ACTIVATED
                e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.NOT_FOUND ->
                    ActivationResult.INVALID_CODE
                isTransientFirestoreError(e) -> ActivationResult.NETWORK_ERROR
                else -> ActivationResult.GENERIC_ERROR
            }
        }
    }

    /**
     * Legacy alias retained so older call sites compile; directs callers to provide
     * student details via [joinHostelWithCode] (Cloud Functions are no longer used).
     */
    @Deprecated("Use joinHostelWithCode for Spark-plan hostel-code-only registration")
    suspend fun activateAccount(context: Context, rawCode: String): ActivationResult {
        return ActivationResult.INVALID_DETAILS
    }

    private suspend fun verifyAndHydrateActivatedStudent(
        context: Context,
        expectedUid: String,
        hostelId: String,
        studentId: String
    ): ActivationResult {
        return try {
            val stDoc = firestore.collection("hostels")
                .document(hostelId)
                .collection("students")
                .document(studentId)
                .get(Source.SERVER)
                .await()

            if (!stDoc.exists()) {
                Log.e(TAG, "Activated student document missing after callable confirmation")
                return ActivationResult.GENERIC_ERROR
            }

            val docUid = stDoc.getString("studentUid") ?: ""
            if (docUid != expectedUid || !isStudentDocActivated(stDoc)) {
                Log.e(TAG, "Activated student document failed UID/activation verification")
                return ActivationResult.PERMISSION_DENIED
            }
            if (isStudentDocDeactivated(stDoc)) {
                return ActivationResult.ACCOUNT_DEACTIVATED
            }

            fetchStudentAndHostelFromFirestore(context, stDoc, expectedUid)
            HostelRepository.startRealtimeListeners(context, hostelId, studentId)
            ActivationResult.SUCCESS
        } catch (e: Exception) {
            Log.e(TAG, "verifyAndHydrateActivatedStudent error class=${e.javaClass.simpleName}")
            when {
                e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    ActivationResult.PERMISSION_DENIED
                isTransientFirestoreError(e) -> ActivationResult.NETWORK_ERROR
                else -> ActivationResult.GENERIC_ERROR
            }
        }
    }

    private suspend fun tryRecoverCommittedActivation(context: Context, expectedUid: String): Boolean {
        return try {
            val mapping = firestore.collection("studentUsers")
                .document(expectedUid)
                .get(Source.SERVER)
                .await()

            if (!mapping.exists()) return false
            if (mapping.getBoolean("isActivated") != true || mapping.getBoolean("isActive") == false) return false

            val hostelId = mapping.getString("hostelId") ?: ""
            val studentId = mapping.getString("studentId") ?: ""
            if (hostelId.isBlank() || studentId.isBlank()) return false

            verifyAndHydrateActivatedStudent(context, expectedUid, hostelId, studentId) == ActivationResult.SUCCESS
        } catch (_: Exception) {
            false
        }
    }

    internal fun mapFunctionsActivationError(
        error: Throwable,
        code: FirebaseFunctionsException.Code?,
        message: String
    ): ActivationResult {
        val upperMsg = message.uppercase()
        return when {
            code == FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED ||
                upperMsg.contains("TOO_MANY_ATTEMPTS") -> ActivationResult.TOO_MANY_ATTEMPTS
            upperMsg.contains("ACCOUNT_DEACTIVATED") -> ActivationResult.ACCOUNT_DEACTIVATED
            upperMsg.contains("DUPLICATE_KEY") -> ActivationResult.DUPLICATE_KEY
            upperMsg.contains("CONFLICTING_MAPPING") -> ActivationResult.CONFLICTING_MAPPING
            upperMsg.contains("ALREADY_USED") ||
                code == FirebaseFunctionsException.Code.ALREADY_EXISTS -> ActivationResult.ALREADY_USED
            upperMsg.contains("ALREADY_ACTIVATED") -> ActivationResult.ALREADY_ACTIVATED
            upperMsg.contains("INVALID_CODE") ||
                code == FirebaseFunctionsException.Code.NOT_FOUND ||
                code == FirebaseFunctionsException.Code.INVALID_ARGUMENT -> ActivationResult.INVALID_CODE
            code == FirebaseFunctionsException.Code.FAILED_PRECONDITION -> ActivationResult.CONFLICTING_MAPPING
            code == FirebaseFunctionsException.Code.DEADLINE_EXCEEDED -> ActivationResult.TIMEOUT
            code == FirebaseFunctionsException.Code.PERMISSION_DENIED ||
                code == FirebaseFunctionsException.Code.UNAUTHENTICATED -> ActivationResult.PERMISSION_DENIED
            code == FirebaseFunctionsException.Code.UNAVAILABLE -> ActivationResult.SERVICE_UNAVAILABLE
            error is FirebaseNetworkException ||
                upperMsg.contains("NETWORK") ||
                upperMsg.contains("UNAVAILABLE") -> ActivationResult.NETWORK_ERROR
            else -> ActivationResult.GENERIC_ERROR
        }
    }

    private suspend fun fetchStudentAndHostelFromFirestore(
        context: Context,
        studentDocSnap: DocumentSnapshot,
        authenticatedUid: String
    ): Pair<Student, HostelInfo> {
        val studentId = studentDocSnap.id
        val name = studentDocSnap.getString("name") ?: studentDocSnap.getString("fullName") ?: "Student"
        val fatherName = studentDocSnap.getString("fatherName") ?: ""
        val hostelCode = studentDocSnap.getString("hostelCode") ?: ""
        val roll = studentDocSnap.getString("rollNumber") ?: ""
        val room = studentDocSnap.getString("roomNumber") ?: ""
        val floor = studentDocSnap.getString("floor") ?: ""
        val phone = studentDocSnap.getString("phone") ?: ""
        val email = studentDocSnap.getString("email") ?: ""
        val course = studentDocSnap.getString("course") ?: "B.Tech"
        val branch = studentDocSnap.getString("branch") ?: "General"
        val year = studentDocSnap.getString("year") ?: "1st Year"
        val hostelId = studentDocSnap.getString("hostelId") ?: ""

        var hostelName = studentDocSnap.getString("hostelName") ?: "My Hostel"
        var campus = ""
        var address = ""
        var wardenName = studentDocSnap.getString("wardenName") ?: "Warden"
        var floors = 1
        var rooms = 0

        if (hostelId.isNotBlank()) {
            try {
                val hDoc = firestore.collection("hostels").document(hostelId).get().await()
                if (hDoc.exists()) {
                    hostelName = hDoc.getString("name") ?: hostelName
                    campus = hDoc.getString("location") ?: hDoc.getString("campus") ?: hDoc.getString("address") ?: ""
                    address = hDoc.getString("address") ?: ""
                    wardenName = hDoc.getString("wardenName") ?: wardenName
                    floors = (hDoc.getLong("totalFloors") ?: 1L).toInt()
                    rooms = (hDoc.getLong("totalRooms") ?: 0L).toInt()
                }
            } catch (e: Exception) {
                Log.e(TAG, "fetchStudentAndHostelFromFirestore hostel error class=${e.javaClass.simpleName}")
            }
        }

        val student = Student(
            studentId = studentId,
            id = studentId,
            uid = authenticatedUid,
            fullName = name,
            name = name,
            fatherName = fatherName,
            rollNumber = roll,
            email = email,
            phoneNumber = phone,
            course = course,
            branch = branch,
            year = year,
            hostelId = hostelId,
            hostelName = hostelName,
            hostelCode = hostelCode,
            roomNumber = room,
            floorNumber = floor,
            wardenName = wardenName,
            isActivated = true
        )

        val hostelInfo = HostelInfo(
            hostelId = hostelId,
            name = hostelName,
            campus = campus,
            address = address,
            totalFloors = floors,
            totalRooms = rooms,
            wardenName = wardenName
        )

        HostelRepository.setActivatedStudentAndHostel(context, student, hostelInfo)
        return Pair(student, hostelInfo)
    }

    fun isValidEmail(email: String): Boolean {
        return email.isNotBlank() && EMAIL_REGEX.matches(email.trim())
    }

    suspend fun setupAccountPassword(
        context: Context,
        emailStr: String,
        passwordStr: String,
        confirmPasswordStr: String
    ): AccountSetupResult {
        val trimmedEmail = emailStr.trim()
        val trimmedPass = passwordStr.trim()
        val trimmedConfirm = confirmPasswordStr.trim()

        if (!isValidEmail(trimmedEmail)) {
            return AccountSetupResult.INVALID_EMAIL
        }

        if (trimmedPass.length < 8) {
            return AccountSetupResult.PASSWORD_TOO_SHORT
        }

        if (trimmedPass != trimmedConfirm) {
            return AccountSetupResult.PASSWORDS_DONT_MATCH
        }

        if (!StudentAttendanceRepository.isNetworkAvailable(context)) {
            return AccountSetupResult.NETWORK_ERROR
        }

        val currentUser = auth.currentUser
            ?: return AccountSetupResult.NOT_AUTHENTICATED

        val originalUid = currentUser.uid

        return try {
            val credential = EmailAuthProvider.getCredential(trimmedEmail, trimmedPass)
            val linkResult = currentUser.linkWithCredential(credential).await()
            val linkedUser = linkResult.user

            check(linkedUser != null && linkedUser.uid == originalUid) {
                "UID mismatch after linking"
            }

            val student = HostelRepository.student.value
            val hostelId = student.hostelId
            val studentId = student.id.ifBlank { student.studentId }

            if (hostelId.isNotBlank() && studentId.isNotBlank()) {
                try {
                    firestore.collection("hostels")
                        .document(hostelId)
                        .collection("students")
                        .document(studentId)
                        .update("email", trimmedEmail)
                        .await()
                } catch (e: Exception) {
                    Log.e(TAG, "Failed updating student email class=${e.javaClass.simpleName}")
                }

                try {
                    firestore.collection("studentUsers")
                        .document(originalUid)
                        .update("email", trimmedEmail)
                        .await()
                } catch (e: Exception) {
                    Log.e(TAG, "Failed updating studentUsers email class=${e.javaClass.simpleName}")
                }
            }

            val updatedStudent = student.copy(email = trimmedEmail, uid = originalUid)
            HostelRepository.setActivatedStudentAndHostel(context, updatedStudent, HostelRepository.hostelInfo.value)

            AccountSetupResult.SUCCESS
        } catch (e: Exception) {
            val errorCode = (e as? FirebaseAuthException)?.errorCode ?: ""
            val msg = e.message ?: ""
            Log.e(TAG, "setupAccountPassword error class=${e.javaClass.simpleName} code=$errorCode")

            when {
                e is FirebaseAuthUserCollisionException ||
                    errorCode == "ERROR_EMAIL_ALREADY_IN_USE" ||
                    msg.contains("email address is already in use") -> AccountSetupResult.EMAIL_ALREADY_IN_USE
                e is FirebaseAuthWeakPasswordException ||
                    errorCode == "ERROR_WEAK_PASSWORD" -> AccountSetupResult.WEAK_PASSWORD
                e is FirebaseNetworkException || msg.contains("network") -> AccountSetupResult.NETWORK_ERROR
                else -> AccountSetupResult.GENERIC_ERROR
            }
        }
    }

    suspend fun signInWithEmailPassword(
        context: Context,
        emailStr: String,
        passwordStr: String
    ): LoginResult {
        val trimmedEmail = emailStr.trim()
        val trimmedPass = passwordStr.trim()

        if (trimmedEmail.isBlank() || trimmedPass.isBlank()) {
            return LoginResult.INVALID_CREDENTIALS
        }

        if (!StudentAttendanceRepository.isNetworkAvailable(context)) {
            return LoginResult.NETWORK_ERROR
        }

        return try {
            val authResult = auth.signInWithEmailAndPassword(trimmedEmail, trimmedPass).await()
            val user = authResult.user
            if (user != null) {
                val student = checkExistingStudentSession(context, allowOfflineFallback = false)
                if (student != null) {
                    LoginResult.SUCCESS
                } else {
                    LoginResult.USER_NOT_FOUND
                }
            } else {
                LoginResult.GENERIC_ERROR
            }
        } catch (e: Exception) {
            val errorCode = (e as? FirebaseAuthException)?.errorCode ?: ""
            val msg = e.message ?: ""
            Log.e(TAG, "signInWithEmailPassword error class=${e.javaClass.simpleName} code=$errorCode")

            when {
                errorCode == "ERROR_WRONG_PASSWORD" ||
                    errorCode == "ERROR_INVALID_EMAIL" ||
                    errorCode == "ERROR_INVALID_CREDENTIAL" ||
                    msg.contains("INVALID_LOGIN_CREDENTIALS") -> LoginResult.INVALID_CREDENTIALS
                errorCode == "ERROR_USER_NOT_FOUND" ||
                    errorCode == "ERROR_USER_DISABLED" -> LoginResult.USER_NOT_FOUND
                e is FirebaseNetworkException || msg.contains("network") -> LoginResult.NETWORK_ERROR
                else -> LoginResult.GENERIC_ERROR
            }
        }
    }

    suspend fun sendPasswordReset(
        emailStr: String
    ): Result<Unit> {
        val trimmedEmail = emailStr.trim()
        if (!isValidEmail(trimmedEmail)) {
            return Result.failure(Exception("Please enter a valid email address."))
        }

        return try {
            auth.sendPasswordResetEmail(trimmedEmail).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "sendPasswordReset error class=${e.javaClass.simpleName}")
            if (e is FirebaseNetworkException) {
                Result.failure(Exception("Network error. Please check your internet connection."))
            } else {
                // Avoid account enumeration
                Result.success(Unit)
            }
        }
    }
}
