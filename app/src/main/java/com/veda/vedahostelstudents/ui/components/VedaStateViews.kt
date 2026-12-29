package com.veda.vedahostelstudents.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.veda.vedahostelstudents.ui.theme.VedaError
import com.veda.vedahostelstudents.ui.theme.VedaInk
import com.veda.vedahostelstudents.ui.theme.VedaMuted
import com.veda.vedahostelstudents.ui.theme.VedaPrimary
import com.veda.vedahostelstudents.ui.theme.VedaSpacingInstance
import com.veda.vedahostelstudents.ui.theme.VedaTheme

@Composable
fun VedaLoadingState(
    modifier: Modifier = Modifier,
    message: String? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(VedaSpacingInstance.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            color = VedaPrimary,
            strokeWidth = 3.dp
        )
        if (message != null) {
            Spacer(modifier = Modifier.height(VedaSpacingInstance.md))
            Text(
                text = message,
                style = VedaTheme.typography.bodySecondary,
                color = VedaMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun VedaEmptyState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    icon: ImageVector = Icons.Default.Info,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(VedaSpacingInstance.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = VedaMuted,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(VedaSpacingInstance.md))
        Text(
            text = title,
            style = VedaTheme.typography.sectionTitle,
            fontWeight = FontWeight.SemiBold,
            color = VedaInk,
            textAlign = TextAlign.Center
        )
        if (message != null) {
            Spacer(modifier = Modifier.height(VedaSpacingInstance.xs))
            Text(
                text = message,
                style = VedaTheme.typography.bodySecondary,
                color = VedaMuted,
                textAlign = TextAlign.Center
            )
        }
        if (actionText != null && onActionClick != null) {
            Spacer(modifier = Modifier.height(VedaSpacingInstance.lg))
            VedaSecondaryButton(
                text = actionText,
                onClick = onActionClick,
                modifier = Modifier.fillMaxWidth(0.6f)
            )
        }
    }
}

@Composable
fun VedaErrorState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    icon: ImageVector = Icons.Default.ErrorOutline,
    retryText: String? = "Retry",
    onRetryClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(VedaSpacingInstance.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = VedaError,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(VedaSpacingInstance.md))
        Text(
            text = title,
            style = VedaTheme.typography.sectionTitle,
            fontWeight = FontWeight.SemiBold,
            color = VedaInk,
            textAlign = TextAlign.Center
        )
        if (message != null) {
            Spacer(modifier = Modifier.height(VedaSpacingInstance.xs))
            Text(
                text = message,
                style = VedaTheme.typography.bodySecondary,
                color = VedaMuted,
                textAlign = TextAlign.Center
            )
        }
        if (retryText != null && onRetryClick != null) {
            Spacer(modifier = Modifier.height(VedaSpacingInstance.lg))
            VedaOutlinedButton(
                text = retryText,
                onClick = onRetryClick,
                modifier = Modifier.fillMaxWidth(0.6f)
            )
        }
    }
}
