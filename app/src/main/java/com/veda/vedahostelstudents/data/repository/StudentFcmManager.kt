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

/**
 * Manages FCM registration tokens and server-side notification preference synchronization for VEDA Student App.
 * Only mutates allowed non-authorization fields (fcmTokens, notificationPreferences, updatedAt) on existing active docs.
 */
object StudentFcmManager {

    private const val TAG = "StudentFcmManager"

    private val auth: FirebaseAuth
        get() = FirebaseAuth.getInstance()

    private val firestore: FirebaseFirestore
        get() = FirebaseFirestore.getInstance()

    fun registerCurrentFcmToken(context: Context? = null) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val token = FirebaseMessaging.getInstance().token.await()
                if (!token.isNullOrBlank()) {
                    saveTokenToServer(token)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to retrieve FCM token class=${e.javaClass.simpleName}")
            }
        }
    }

    suspend fun saveTokenToServer(token: String) {
        val uid = auth.currentUser?.uid ?: return
        if (token.isBlank()) return

        try {
            val userDocRef = firestore.collection("studentUsers").document(uid)
            val userSnap = userDocRef.get().await()
            if (!userSnap.exists() || userSnap.getBoolean("isActivated") != true || userSnap.getBoolean("isActive") == false) {
                return
            }

            val studentId = userSnap.getString("studentId").orEmpty()
            val hostelId = userSnap.getString("hostelId").orEmpty()

            userDocRef.update(
                mapOf(
                    "fcmTokens" to FieldValue.arrayUnion(token),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (studentId.isNotBlank() && hostelId.isNotBlank()) {
                firestore.collection("hostels")
                    .document(hostelId)
                    .collection("students")
                    .document(studentId)
                    .update("fcmTokens", FieldValue.arrayUnion(token))
                    .await()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error saving FCM token class=${e.javaClass.simpleName}")
        }
    }

    /**
     * Best-effort removal of this device's FCM token from server records prior to sign-out.
     */
    suspend fun removeCurrentFcmToken(uid: String?, hostelId: String?, studentId: String?) {
        if (uid.isNullOrBlank()) return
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

    fun syncNotificationPreferencesToServer(
        attendanceReminders: Boolean,
        hostelNotices: Boolean,
        importantAnnouncements: Boolean
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            val uid = auth.currentUser?.uid ?: return@launch

            val prefMap = mapOf(
                "attendanceReminders" to attendanceReminders,
                "hostelNotices" to hostelNotices,
                "importantAnnouncements" to importantAnnouncements
            )

            try {
                val userDocRef = firestore.collection("studentUsers").document(uid)
                val userSnap = userDocRef.get().await()
                if (!userSnap.exists() || userSnap.getBoolean("isActivated") != true || userSnap.getBoolean("isActive") == false) {
                    return@launch
                }

                val studentId = userSnap.getString("studentId").orEmpty()
                val hostelId = userSnap.getString("hostelId").orEmpty()

                userDocRef.update(
                    mapOf(
                        "notificationPreferences" to prefMap,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                if (studentId.isNotBlank() && hostelId.isNotBlank()) {
                    firestore.collection("hostels")
                        .document(hostelId)
                        .collection("students")
                        .document(studentId)
                        .update("notificationPreferences", prefMap)
                        .await()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error syncing notification preferences class=${e.javaClass.simpleName}")
            }
        }
    }
}
