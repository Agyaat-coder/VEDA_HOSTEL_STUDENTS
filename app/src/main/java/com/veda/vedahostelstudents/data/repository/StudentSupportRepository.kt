package com.veda.vedahostelstudents.data.repository

import android.content.Context
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.tasks.await

object StudentSupportRepository {

    private val auth: FirebaseAuth
        get() = FirebaseAuth.getInstance()

    private val firestore: FirebaseFirestore
        get() = FirebaseFirestore.getInstance()

    suspend fun submitSupportReport(
        context: Context,
        category: String,
        description: String
    ): Result<Unit> {
        if (!StudentAttendanceRepository.isNetworkAvailable(context)) {
            return Result.failure(Exception("Internet connection is required to submit a report."))
        }

        val user = auth.currentUser
            ?: return Result.failure(Exception("Authentication required."))

        val student = HostelRepository.student.value
        val hostelId = student.hostelId
        val studentId = student.id.ifBlank { student.studentId }

        if (hostelId.isBlank() || studentId.isBlank()) {
            return Result.failure(Exception("Student profile or hostel mapping missing."))
        }

        val trimmedCategory = category.trim().ifBlank { "General" }
        val trimmedDesc = description.trim()

        if (trimmedDesc.isBlank()) {
            return Result.failure(Exception("Please describe the problem before submitting."))
        }

        return try {
            val reportRef = firestore.collection("hostels")
                .document(hostelId)
                .collection("supportReports")
                .document()

            val reportData = hashMapOf(
                "reportId" to reportRef.id,
                "studentId" to studentId,
                "studentUid" to user.uid,
                "hostelId" to hostelId,
                "category" to trimmedCategory,
                "description" to trimmedDesc,
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp()
            )

            reportRef.set(reportData).await()
            Result.success(Unit)
        } catch (e: Exception) {
            val msg = e.message ?: ""
            when {
                e is FirebaseNetworkException || msg.contains("Internet connection") ->
                    Result.failure(Exception("Internet connection is required to submit a report."))
                e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    Result.failure(Exception("Permission denied. Could not submit report."))
                else -> Result.failure(Exception(msg.ifBlank { "Failed to submit report. Please try again." }))
            }
        }
    }

    suspend fun submitFeedback(
        context: Context,
        rating: Int,
        message: String
    ): Result<Unit> {
        if (!StudentAttendanceRepository.isNetworkAvailable(context)) {
            return Result.failure(Exception("Internet connection is required to submit feedback."))
        }

        val user = auth.currentUser
            ?: return Result.failure(Exception("Authentication required."))

        val student = HostelRepository.student.value
        val hostelId = student.hostelId
        val studentId = student.id.ifBlank { student.studentId }

        if (hostelId.isBlank() || studentId.isBlank()) {
            return Result.failure(Exception("Student profile or hostel mapping missing."))
        }

        val trimmedMessage = message.trim()
        if (trimmedMessage.isBlank()) {
            return Result.failure(Exception("Please enter your feedback message before submitting."))
        }

        return try {
            val feedbackRef = firestore.collection("hostels")
                .document(hostelId)
                .collection("feedback")
                .document()

            val feedbackData = hashMapOf(
                "feedbackId" to feedbackRef.id,
                "studentId" to studentId,
                "studentUid" to user.uid,
                "hostelId" to hostelId,
                "rating" to rating.coerceIn(1, 5),
                "message" to trimmedMessage,
                "createdAt" to FieldValue.serverTimestamp()
            )

            feedbackRef.set(feedbackData).await()
            Result.success(Unit)
        } catch (e: Exception) {
            val msg = e.message ?: ""
            when {
                e is FirebaseNetworkException || msg.contains("Internet connection") ->
                    Result.failure(Exception("Internet connection is required to submit feedback."))
                e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    Result.failure(Exception("Permission denied. Could not submit feedback."))
                else -> Result.failure(Exception(msg.ifBlank { "Failed to submit feedback. Please try again." }))
            }
        }
    }
}
