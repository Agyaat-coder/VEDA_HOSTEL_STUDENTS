package com.veda.vedahostelstudents.ui.screens.attendance

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.veda.vedahostelstudents.data.model.AttendanceStatus
import com.veda.vedahostelstudents.ui.components.*
import com.veda.vedahostelstudents.ui.theme.VedaTheme

@Composable
fun AttendanceSuccessScreen(
    sessionTitle: String,
    dateTimeText: String,
    status: AttendanceStatus?,
    onViewInActivity: () -> Unit,
    onBackToHome: () -> Unit
) {
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }
    val scale by animateFloatAsState(if (revealed) 1f else .74f, tween(280), label = "recorded")
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(44.dp).graphicsLayer { scaleX = scale; scaleY = scale }
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Text("Attendance recorded", style = VedaTheme.typography.screenTitle)
            }
            PremiumGroup(sessionTitle) {
                if (status != null) StatusChip(status)
                Text(dateTimeText, Modifier.padding(vertical = 12.dp))
            }
            Button(onClick = onViewInActivity, modifier = Modifier.fillMaxWidth()) { Text("View history") }
            TextButton(onClick = onBackToHome, modifier = Modifier.fillMaxWidth()) { Text("Back to Today") }
        }
    }
}
