package com.veda.vedahostelstudents.ui.screens.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CorporateFare
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.veda.vedahostelstudents.ui.components.VedaCard
import com.veda.vedahostelstudents.ui.components.VedaPrimaryButton
import com.veda.vedahostelstudents.ui.theme.VEDAHOSTELSTUDENTSTheme
import com.veda.vedahostelstudents.ui.theme.VedaAccentSoft
import com.veda.vedahostelstudents.ui.theme.VedaBorder
import com.veda.vedahostelstudents.ui.theme.VedaCanvas
import com.veda.vedahostelstudents.ui.theme.VedaInk
import com.veda.vedahostelstudents.ui.theme.VedaMuted
import com.veda.vedahostelstudents.ui.theme.VedaPrimary
import com.veda.vedahostelstudents.ui.theme.VedaShapesInstance
import com.veda.vedahostelstudents.ui.theme.VedaSpacingInstance
import com.veda.vedahostelstudents.ui.theme.VedaSurface
import com.veda.vedahostelstudents.ui.theme.VedaTheme

@Composable
fun OnboardingScreen(
    onGetStarted: () -> Unit,
    onSignIn: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VedaCanvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = VedaSpacingInstance.screenPaddingHorizontal),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(VedaSpacingInstance.md))

            // Header Visual Emblem Badge
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(VedaAccentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = "Welcome",
                    tint = VedaPrimary,
                    modifier = Modifier.size(40.dp)
                )
            }

            Spacer(modifier = Modifier.height(VedaSpacingInstance.md))

            Text(
                text = "Welcome to\nVeda Smart Student",
                style = VedaTheme.typography.display,
                color = VedaInk,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(VedaSpacingInstance.xs))

            Text(
                text = "Your hostel, made simpler.",
                style = VedaTheme.typography.bodySecondary,
                color = VedaMuted,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(VedaSpacingInstance.xl))

            // Feature Item Cards List
            Column(
                verticalArrangement = Arrangement.spacedBy(VedaSpacingInstance.sm)
            ) {
                FeatureCard(
                    icon = Icons.Filled.CheckCircle,
                    title = "Mark attendance easily",
                    subtitle = "One-tap attendance during active warden sessions"
                )
                FeatureCard(
                    icon = Icons.Filled.NotificationsActive,
                    title = "Stay updated with hostel notices",
                    subtitle = "Instant alerts for hostel maintenance & mess updates"
                )
                FeatureCard(
                    icon = Icons.Filled.CorporateFare,
                    title = "View your hostel information",
                    subtitle = "Room, floor, warden contacts, and mess menus"
                )
                FeatureCard(
                    icon = Icons.Filled.Dashboard,
                    title = "All in one place",
                    subtitle = "Your complete everyday hostel companion"
                )
            }
        }

        // Bottom Actions Column (Get Started Button + Sign In Link)
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(VedaSpacingInstance.xl))

            VedaPrimaryButton(
                text = "Get Started",
                onClick = onGetStarted,
                trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(VedaSpacingInstance.xs))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Already have an account?",
                    style = VedaTheme.typography.bodySecondary,
                    color = VedaMuted
                )
                Spacer(modifier = Modifier.width(4.dp))
                TextButton(onClick = onSignIn) {
                    Text(
                        text = "Sign In",
                        style = VedaTheme.typography.caption,
                        fontWeight = FontWeight.Bold,
                        color = VedaPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(VedaSpacingInstance.md))
        }
    }
}

@Composable
private fun FeatureCard(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    VedaCard(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = VedaSurface,
        borderColor = VedaBorder,
        shape = VedaShapesInstance.large,
        contentPadding = VedaSpacingInstance.cardPadding
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(VedaShapesInstance.small)
                    .background(VedaAccentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = VedaPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(VedaSpacingInstance.md))
            Column {
                Text(
                    text = title,
                    style = VedaTheme.typography.body,
                    fontWeight = FontWeight.Bold,
                    color = VedaInk
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = VedaTheme.typography.caption,
                    color = VedaMuted
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun OnboardingScreenPreview() {
    VEDAHOSTELSTUDENTSTheme {
        OnboardingScreen(onGetStarted = {})
    }
}
