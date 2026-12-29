package com.veda.vedahostelstudents.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.veda.vedahostelstudents.ui.theme.VedaBorder
import com.veda.vedahostelstudents.ui.theme.VedaError
import com.veda.vedahostelstudents.ui.theme.VedaInk
import com.veda.vedahostelstudents.ui.theme.VedaMuted
import com.veda.vedahostelstudents.ui.theme.VedaPrimary
import com.veda.vedahostelstudents.ui.theme.VedaShapesInstance
import com.veda.vedahostelstudents.ui.theme.VedaSpacingInstance
import com.veda.vedahostelstudents.ui.theme.VedaSurface
import com.veda.vedahostelstudents.ui.theme.VedaTheme

@Composable
fun VedaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    errorMessage: String? = null,
    isError: Boolean = errorMessage != null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (label != null) {
            Text(
                text = label,
                style = VedaTheme.typography.label,
                fontWeight = FontWeight.Medium,
                color = VedaInk
            )
            Spacer(modifier = Modifier.height(VedaSpacingInstance.xs))
        }

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            singleLine = singleLine,
            maxLines = maxLines,
            isError = isError,
            placeholder = placeholder?.let {
                {
                    Text(
                        text = it,
                        style = VedaTheme.typography.body,
                        color = VedaMuted
                    )
                }
            },
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            shape = VedaShapesInstance.input,
            textStyle = VedaTheme.typography.body.copy(color = VedaInk),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = VedaSurface,
                unfocusedContainerColor = VedaSurface,
                disabledContainerColor = VedaSurface,
                focusedBorderColor = VedaPrimary,
                unfocusedBorderColor = VedaBorder,
                errorBorderColor = VedaError,
                focusedTextColor = VedaInk,
                unfocusedTextColor = VedaInk,
                disabledTextColor = VedaMuted,
                focusedPlaceholderColor = VedaMuted,
                unfocusedPlaceholderColor = VedaMuted
            )
        )

        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(VedaSpacingInstance.xs))
            Text(
                text = errorMessage,
                style = VedaTheme.typography.caption,
                color = VedaError,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}
