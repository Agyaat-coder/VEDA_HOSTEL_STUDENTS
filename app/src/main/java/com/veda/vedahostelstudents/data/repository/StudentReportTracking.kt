package com.veda.vedahostelstudents.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.Date

data class TrackedReport(
    val id: String,
    val category: String,
    val description: String,
    val status: String,
    val createdAt: Date?,
    val updatedAt: Date?
)

data class ReportSnapshot(
    val reports: List<TrackedReport> = emptyList(),
    val fromCache: Boolean = false,
    val pendingWrites: Boolean = false,
    val error: String? = null,
    val loading: Boolean = true
)

object StudentReportTracking {
    fun observe(hostelId: String, studentId: String): Flow<ReportSnapshot> = callbackFlow {
        if (hostelId.isBlank() || studentId.isBlank() || FirebaseAuth.getInstance().currentUser == null) {
            trySend(ReportSnapshot(error = "Your hostel account is not ready.", loading = false))
            close()
            return@callbackFlow
        }
        val listener = FirebaseFirestore.getInstance().collection("hostels").document(hostelId)
            .collection("supportReports").whereEqualTo("studentId", studentId)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null || snapshot == null) {
                    trySend(ReportSnapshot(error = "Couldn’t load your reports. Please try again.", loading = false))
                    close()
                    return@addSnapshotListener
                }
                val reports = snapshot.documents.map { doc ->
                    TrackedReport(
                        id = doc.id,
                        category = doc.getString("category") ?: "General",
                        description = doc.getString("description").orEmpty(),
                        status = doc.getString("status") ?: "",
                        createdAt = doc.getTimestamp("createdAt")?.toDate(),
                        updatedAt = doc.getTimestamp("updatedAt")?.toDate()
                    )
                }.sortedByDescending { it.createdAt?.time ?: 0L }
                trySend(ReportSnapshot(reports, snapshot.metadata.isFromCache,
                    snapshot.metadata.hasPendingWrites(), loading = false))
            }
        awaitClose { listener.remove() }
    }
}
