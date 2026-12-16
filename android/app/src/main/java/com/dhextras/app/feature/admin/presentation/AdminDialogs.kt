package com.dhextras.app.feature.admin.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.dhextras.app.R
import com.dhextras.app.core.ui.components.DhIcons
import com.dhextras.app.core.ui.components.ErrorAlertBox
import com.dhextras.app.core.ui.components.LabeledTextField
import com.dhextras.app.core.ui.components.OutlinedActionButton
import com.dhextras.app.core.ui.components.PrimaryActionButton
import com.dhextras.app.core.ui.components.toSpanishMessageRes
import com.dhextras.app.core.ui.theme.DhColors
import com.dhextras.app.core.ui.theme.DhTextStyles
import com.dhextras.app.core.ui.theme.LocalWorldPalette

@Composable
fun CreateWorkerDialog(
    state: CreateWorkerDialogState,
    onFullNameChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalWorldPalette.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(DhColors.SurfaceContainer)
                .border(2.dp, palette.outline, RoundedCornerShape(16.dp))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.create_worker_title),
                style = DhTextStyles.TitleLarge,
                color = palette.ink,
            )

            LabeledTextField(
                label = stringResource(R.string.create_worker_fullname_label),
                value = state.fullName,
                onValueChange = onFullNameChange,
                placeholder = stringResource(R.string.create_worker_fullname_placeholder),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
            )

            LabeledTextField(
                label = stringResource(R.string.create_worker_username_label),
                value = state.username,
                onValueChange = onUsernameChange,
                placeholder = stringResource(R.string.create_worker_username_placeholder),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Next,
                ),
            )

            LabeledTextField(
                label = stringResource(R.string.create_worker_password_label),
                value = state.password,
                onValueChange = onPasswordChange,
                placeholder = stringResource(R.string.create_worker_password_placeholder),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done,
                ),
            )

            if (state.error != null) {
                ErrorAlertBox(message = stringResource(state.error.toSpanishMessageRes()))
            }

            PrimaryActionButton(
                text = stringResource(R.string.create_worker_submit),
                icon = DhIcons.Check,
                onClick = onSubmit,
                enabled = !state.isSubmitting,
                height = 58.dp,
            )

            OutlinedActionButton(
                text = stringResource(R.string.action_cancel),
                icon = DhIcons.Cross,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun ResetPasswordDialog(
    state: ResetPasswordDialogState,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalWorldPalette.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(DhColors.SurfaceContainer)
                .border(2.dp, palette.outline, RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.reset_password_title),
                style = DhTextStyles.TitleLarge,
                color = palette.ink,
            )
            Text(
                text = stringResource(
                    R.string.reset_password_subtitle,
                    state.worker.fullName,
                    state.worker.username,
                ),
                style = DhTextStyles.Body,
                color = palette.inkVariant,
            )

            LabeledTextField(
                label = stringResource(R.string.reset_password_label),
                value = state.newPassword,
                onValueChange = onPasswordChange,
                placeholder = stringResource(R.string.reset_password_placeholder),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done,
                ),
            )

            if (state.error != null) {
                ErrorAlertBox(message = stringResource(state.error.toSpanishMessageRes()))
            }

            PrimaryActionButton(
                text = stringResource(R.string.reset_password_submit),
                icon = DhIcons.Key,
                onClick = onSubmit,
                enabled = !state.isSubmitting,
                height = 58.dp,
            )

            OutlinedActionButton(
                text = stringResource(R.string.action_cancel),
                icon = DhIcons.Cross,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
