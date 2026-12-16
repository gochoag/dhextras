package com.dhextras.app.feature.auth.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
fun LoginScreen(
    viewModel: LoginViewModel,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LoginContent(
        state = state,
        onUsernameChange = viewModel::onUsernameChange,
        onPasswordChange = viewModel::onPasswordChange,
        onToggleShowPassword = viewModel::toggleShowPassword,
        onSubmit = viewModel::submit,
    )
}

@Composable
fun LoginContent(
    state: LoginUiState,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onToggleShowPassword: () -> Unit,
    onSubmit: () -> Unit,
) {
    val palette = LocalWorldPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.ground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.app_name),
                style = DhTextStyles.Display,
                color = palette.accent,
            )
            Text(
                text = stringResource(R.string.login_subtitle),
                style = DhTextStyles.TitleMedium,
                color = palette.inkVariant,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(DhColors.SurfaceContainer)
                .border(2.dp, palette.outlineSubtle, RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            LabeledTextField(
                label = stringResource(R.string.login_username_label),
                value = state.username,
                onValueChange = onUsernameChange,
                placeholder = stringResource(R.string.login_username_placeholder),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Next,
                ),
            )

            LabeledTextField(
                label = stringResource(R.string.login_password_label),
                value = state.password,
                onValueChange = onPasswordChange,
                placeholder = stringResource(R.string.login_password_placeholder),
                visualTransformation = if (state.showPassword) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            )

            OutlinedActionButton(
                text = stringResource(
                    if (state.showPassword) {
                        R.string.login_hide_password
                    } else {
                        R.string.login_show_password
                    },
                ),
                icon = if (state.showPassword) DhIcons.EyeOff else DhIcons.Eye,
                onClick = onToggleShowPassword,
                height = 52.dp,
                modifier = Modifier.fillMaxWidth(),
            )

            if (state.error != null) {
                ErrorAlertBox(message = stringResource(state.error.toSpanishMessageRes()))
            }

            PrimaryActionButton(
                text = stringResource(
                    if (state.isSubmitting) R.string.login_submitting else R.string.login_submit,
                ),
                icon = DhIcons.Check,
                onClick = onSubmit,
                enabled = !state.isSubmitting,
                height = 64.dp,
            )
        }

        Text(
            text = stringResource(R.string.login_help_note),
            style = DhTextStyles.Body,
            color = palette.inkVariant,
        )
    }
}
