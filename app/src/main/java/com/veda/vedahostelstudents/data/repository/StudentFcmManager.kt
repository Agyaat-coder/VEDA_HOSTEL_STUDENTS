package com.veda.vedahostelstudents.data.repository

import android.content.Context
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicLong

/**
 * Manages FCM registration tokens and server-side notification preference synchronization for VEDA Student App.
 * Only mutates allowed non-authorization fields (fcmTokens, notificationPreferences, updatedAt) on existing active docs.
 */
object StudentFcmManager {

    private const val TAG = "StudentFcmManager"
    private val syncMutex = Mutex()
    private val preferencesSequence = AtomicLong()
    private fun acknowledgements(context: Context, uid: String) =
        context.applicationContext.getSharedPreferences("veda_fcm_ack_$uid", Context.MODE_PRIVATE)
    private fun membershipKey(): String {
        val student = HostelRepository.student.value
        return "${student.hostelId}/${student.id.ifBlank { student.studentId }}"
    }

    private val auth: FirebaseAuth
        get() = FirebaseAuth.getInstance()

    private val firestore: FirebaseFirestore
        get() = FirebaseFirestore.getInstance()

    fun registerCurrentFcmToken(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val token = FirebaseMessaging.getInstance().token.await()
                if (!token.isNullOrBlank()) {
                    saveTokenToServer(context, token)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to retrieve FCM token class=${e.javaClass.simpleName}")
            }
        }
    }

    suspend fun saveTokenToServer(context: Context, token: String) {
        val uid = auth.currentUser?.uid ?: return
        if (token.isBlank()) return
        syncMutex.withLock {
            if (auth.currentUser?.uid != uid) return@withLock
            val prefs = acknowledgements(context, uid)
            val key = membershipKey() + "|" + token
            if (prefs.getString("token", null) == key) return@withLock
            try {
                val userRef = firestore.collection("studentUsers").document(uid)
                val mapping = userRef.get().await()
                if (!mapping.exists() || mapping.getBoolean("isActivated") != true ||
                    mapping.getBoolean("isActive") == false || auth.currentUser?.uid != uid) return@withLock
                val studentId = mapping.getString("studentId").orEmpty()
                val hostelId = mapping.getString("hostelId").orEmpty()
                if (studentId.isBlank() || hostelId.isBlank()) return@withLock
                val studentRef = firestore.collection("hostels").document(hostelId)
                    .collection("students").document(studentId)
                val batch = firestore.batch()
                batch.update(userRef, mapOf("fcmTokens" to FieldValue.arrayUnion(token),
                    "updatedAt" to FieldValue.serverTimestamp()))
                batch.update(studentRef, "fcmTokens", FieldValue.arrayUnion(token))
                batch.commit().await()
                prefs.edit().putString("token", "$hostelId/$studentId|$token").apply()
            } catch (e: Exception) {
                Log.e(TAG, "Error saving FCM token class=${e.javaClass.simpleName}")
            }
        }
    }

    /**
     * Best-effort removal of this device's FCM token from server records prior to sign-out.
     */
    suspend fun removeCurrentFcmToken(context: Context, uid: String?, hostelId: String?, studentId: String?) {
        if (uid.isNullOrBlank()) return
        syncMutex.withLock {
            acknowledgements(context, uid).edit().clear().apply()
            try {
                val token = FirebaseMessaging.getInstance().token.await()
                if (token.isNullOrBlank()) return

                try {
                    firestore.collection("studentUsers")
                        .document(uid)
                        .update(
                            mapOf(
                                "fcmTokens" to FieldValue.arrayRemove(token),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        .await()
                } catch (_: Exception) {
                    // Best-effort cleanup
                }

                if (!hostelId.isNullOrBlank() && !studentId.isNullOrBlank()) {
                    try {
                        firestore.collection("hostels")
                            .document(hostelId)
                            .collection("students")
                            .document(studentId)
                            .update("fcmTokens", FieldValue.arrayRemove(token))
                            .await()
                    } catch (_: Exception) {
                        // Best-effort cleanup
                    }
                }
            } catch (_: Exception) {
                // Best-effort cleanup
            }
        }
    }

    fun syncNotificationPreferencesToServer(
        context: Context?,
        attendanceReminders: Boolean,
        hostelNotices: Boolean,
        importantAnnouncements: Boolean
    ) {
        if (context == null) return
        val uid = auth.currentUser?.uid ?: return
        val sequence = preferencesSequence.incrementAndGet()
        CoroutineScope(Dispatchers.IO).launch {
            syncMutex.withLock {
                if (auth.currentUser?.uid != uid || sequence != preferencesSequence.get()) return@withLock
                val prefs = acknowledgements(context, uid)
                val values = "$attendanceReminders/$hostelNotices/$importantAnnouncements"
                if (prefs.getString("preferences", null) == membershipKey() + "|" + values) return@withLock
                val prefMap = mapOf("attendanceReminders" to attendanceReminders,
                    "hostelNotices" to hostelNotices, "importantAnnouncements" to importantAnnouncements)
                try {
                    val userRef = firestore.collection("studentUsers").document(uid)
                    val mapping = userRef.get().await()
                    if (!mapping.exists() || mapping.getBoolean("isActivated") != true ||
                        mapping.getBoolean("isActive") == false || auth.currentUser?.uid != uid) return@withLock
                    val studentId = mapping.getString("studentId").orEmpty()
                    val hostelId = mapping.getString("hostelId").orEmpty()
                    if (studentId.isBlank() || hostelId.isBlank()) return@withLock
                    val studentRef = firestore.collection("hostels").document(hostelId)
                        .collection("students").document(studentId)
                    val batch = firestore.batch()
                    batch.update(userRef, mapOf("notificationPreferences" to prefMap,
                        "updatedAt" to FieldValue.serverTimestamp()))
                    batch.update(studentRef, "notificationPreferences", prefMap)
                    batch.commit().await()
                    prefs.edit().putString("preferences", "$hostelId/$studentId|$values").apply()
                } catch (e: Exception) {
                    Log.e(TAG, "Error syncing notification preferences class=${e.javaClass.simpleName}")
                }
            }
        }
    }
}
