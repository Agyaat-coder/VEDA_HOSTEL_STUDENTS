package com.veda.vedahostelstudents.ui.screens.mess

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private val days = listOf("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY")

@Composable
internal fun MessEditorPanel(hostelId: String, studentId: String) {
    if (hostelId.isBlank() || studentId.isBlank()) return
    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
    val hostel = remember(hostelId) { FirebaseFirestore.getInstance().collection("hostels").document(hostelId) }
    var authorized by remember(hostelId, studentId, uid) { mutableStateOf(false) }
    var editing by remember(hostelId, studentId, uid) { mutableStateOf(false) }
    DisposableEffect(hostel, studentId, uid) {
        val listener = hostel.collection("messCommittee").document("editor")
            .addSnapshotListener(com.google.firebase.firestore.MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null || snapshot == null) {
                    authorized = false
                    editing = false
                } else if (!snapshot.metadata.isFromCache) {
                    authorized = snapshot.getString("studentId") == studentId && snapshot.getString("studentUid") == uid
                    if (!authorized) editing = false
                }
            }
        onDispose { listener.remove() }
    }
    if (!authorized) return
    OutlinedButton(onClick = { editing = true }, modifier = Modifier.fillMaxWidth()) {
        Text("Manage weekly menu")
    }
    if (!editing) return
    var day by remember { mutableStateOf(days.first()) }
    val ref = remember(hostel, day) { hostel.collection("messMenus").document(day) }
    val scope = rememberCoroutineScope()
    var breakfast by remember(ref) { mutableStateOf("") }
    var lunch by remember(ref) { mutableStateOf("") }
    var dinner by remember(ref) { mutableStateOf("") }
    var note by remember(ref) { mutableStateOf("") }
    var published by remember(ref) { mutableStateOf(false) }
    var exists by remember(ref) { mutableStateOf(false) }
    var ready by remember(ref) { mutableStateOf(false) }
    var busy by remember(ref) { mutableStateOf(false) }
    var confirmDelete by remember(ref) { mutableStateOf(false) }
    var error by remember(ref) { mutableStateOf("") }
    LaunchedEffect(ref) {
        try {
            val snap = ref.get(Source.SERVER).await()
            exists = snap.exists()
            breakfast = snap.getString("breakfast").orEmpty()
            lunch = snap.getString("lunch").orEmpty()
            dinner = snap.getString("dinner").orEmpty()
            note = snap.getString("specialNote").orEmpty()
            published = snap.getBoolean("isPublished") ?: false
            ready = true
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { error = "Could not load this day. Check your connection or reopen the editor." }
    }
    fun save(delete: Boolean) {
        busy = true
        error = ""
        scope.launch {
            try {
                // Server transaction: permission and document existence are checked at commit.
                FirebaseFirestore.getInstance().runTransaction { tx ->
                    val snap = tx.get(ref)
                    if (delete) tx.delete(ref)
                    else {
                        val data = hashMapOf<String, Any>(
                            "menuId" to day, "dayOfWeek" to day, "hostelId" to hostelId,
                            "breakfast" to breakfast.trim(), "lunch" to lunch.trim(), "dinner" to dinner.trim(),
                            "specialNote" to note.trim(), "isPublished" to published,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        if (!snap.exists()) {
                            data["createdAt"] = FieldValue.serverTimestamp()
                            data["createdBy"] = uid
                        }
                        tx.set(ref, data, SetOptions.merge())
                    }
                }.await()
                editing = false
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { error = "Could not save. Check your connection or ask the warden to verify your access." }
            finally { busy = false; confirmDelete = false }
        }
    }
    AlertDialog(
        onDismissRequest = { if (!busy) editing = false },
        title = { Text("Weekly mess menu") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    days.forEach { value ->
                        FilterChip(selected = day == value, enabled = !busy, onClick = { day = value }, label = { Text(value.take(3)) })
                    }
                }
                if (!ready && error.isBlank()) LinearProgressIndicator(Modifier.fillMaxWidth())
                OutlinedTextField(breakfast, { breakfast = it.take(2000) }, enabled = ready && !busy, label = { Text("Breakfast") })
                OutlinedTextField(lunch, { lunch = it.take(2000) }, enabled = ready && !busy, label = { Text("Lunch") })
                OutlinedTextField(dinner, { dinner = it.take(2000) }, enabled = ready && !busy, label = { Text("Dinner") })
                OutlinedTextField(note, { note = it.take(2000) }, enabled = ready && !busy, label = { Text("Special note") })
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Switch(published, { published = it }, enabled = ready && !busy)
                    Text(if (published) "Published" else "Draft")
                }
                if (exists) TextButton(enabled = ready && !busy, onClick = { confirmDelete = true }) {
                    Text("Delete this day's menu", color = MaterialTheme.colorScheme.error)
                }
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(enabled = ready && !busy, onClick = { save(false) }) { Text("Save menu") } },
        dismissButton = { TextButton(enabled = !busy, onClick = { editing = false }) { Text("Close") } }
    )
    if (confirmDelete) AlertDialog(
        onDismissRequest = { if (!busy) confirmDelete = false },
        title = { Text("Delete menu?") },
        text = { Text("This removes the menu for ${day.lowercase()}.") },
        confirmButton = { TextButton(enabled = !busy, onClick = { save(true) }) { Text("Delete") } },
        dismissButton = { TextButton(enabled = !busy, onClick = { confirmDelete = false }) { Text("Cancel") } }
    )
}
