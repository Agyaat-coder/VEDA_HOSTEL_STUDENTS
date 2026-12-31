package com.veda.vedahostelstudents.ui.screens.activation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.veda.vedahostelstudents.ui.components.FluidAuthTheme
import com.veda.vedahostelstudents.ui.components.FluidAuthButton
import com.veda.vedahostelstudents.ui.components.fluidAuthBackground
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CorporateFare
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.veda.vedahostelstudents.data.model.Student
import com.veda.vedahostelstudents.ui.theme.VedaBrightBlue
import com.veda.vedahostelstudents.ui.theme.VedaDarkBackground
import com.veda.vedahostelstudents.ui.theme.VedaDarkSurface
import com.veda.vedahostelstudents.ui.theme.VedaSuccessGreen
import com.veda.vedahostelstudents.ui.theme.VedaTextMuted
import com.veda.vedahostelstudents.ui.theme.VedaTextPrimary

@Composable
fun ActivationSuccessScreen(
    student: Student,
    onContinueToHome: () -> Unit
) {
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }
    val checkScale by animateFloatAsState(if (revealed) 1f else .72f, tween(320), label = "activationSuccess")
    FluidAuthTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .fluidAuthBackground()
                .safeDrawingPadding()
                .padding(24.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Success Green Circle Checkmark
                    Box(
                        modifier = Modifier
                            .size(96.dp).graphicsLayer { scaleX = checkScale; scaleY = checkScale }
                            .clip(CircleShape)
                            .background(VedaSuccessGreen),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Success",
                            tint = VedaTextPrimary,
                            modifier = Modifier.size(56.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    Text(
                        text = "You're all set!",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = VedaTextPrimary
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Welcome to\n${student.hostelName}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = VedaTextMuted
                    )

                    Spacer(modifier = Modifier.height(40.dp))

                    // Assigned Hostel Card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = VedaDarkSurface
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(VedaBrightBlue.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CorporateFare,
                                    contentDescription = "Hostel",
                                    tint = VedaBrightBlue,
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Column {
                                Text(
                                    text = student.hostelName,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = VedaTextPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Room ${student.roomNumber}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = VedaBrightBlue
                                )
                                if (student.floorNumber.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    val floorText = student.floorNumber.trim()
                                    Text(
                                        text = if (floorText.startsWith("Floor", ignoreCase = true)) floorText else "Floor $floorText",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = VedaTextMuted
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
                FluidAuthButton(text = "Continue", onClick = onContinueToHome)
            }
        }
    }
}
