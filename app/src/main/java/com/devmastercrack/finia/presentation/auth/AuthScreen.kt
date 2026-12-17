package com.devmastercrack.finia.presentation.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devmastercrack.finia.core.theme.FiniaColors
import com.devmastercrack.finia.core.theme.FiniaText
import com.devmastercrack.finia.presentation.finia.components.SegmentedControl

@Composable
fun AuthScreen(state: AuthUiState, vm: AuthViewModel, modifier: Modifier = Modifier) {
    var passwordVisible by remember { mutableStateOf(false) }

    Column(
        modifier
            .fillMaxSize()
            .background(FiniaColors.ScreenBg)
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 48.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Finia", style = FiniaText.AmountXL, color = FiniaColors.Accent)
        Text(
            if (state.registrando) "Crea tu cuenta para guardar tus movimientos" else "Entra para ver tus cuentas y movimientos",
            style = FiniaText.RowTitle, color = FiniaColors.TextMuted,
            modifier = Modifier.padding(bottom = 10.dp),
        )
        SegmentedControl(
            options = listOf("Iniciar sesión", "Crear cuenta"),
            selectedIndex = if (state.registrando) 1 else 0,
            onSelect = { vm.setRegistrando(it == 1) },
            modifier = Modifier.fillMaxWidth(),
        )

        if (state.registrando) {
            AuthField(
                value = state.nombre, onValueChange = vm::onNombreChange, label = "Nombre",
                tipo = ContentType.PersonFullName,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            )
        }
        AuthField(
            value = state.email, onValueChange = vm::onEmailChange, label = "Correo",
            tipo = ContentType.EmailAddress,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        )
        AuthField(
            value = state.password, onValueChange = vm::onPasswordChange,
            label = if (state.registrando) "Contraseña (mínimo $MIN_PASSWORD caracteres)" else "Contraseña",
            tipo = if (state.registrando) ContentType.NewPassword else ContentType.Password,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { vm.submit() }),
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (passwordVisible) "Ocultar contraseña" else "Mostrar contraseña",
                        tint = FiniaColors.TextMuted, modifier = Modifier.size(20.dp),
                    )
                }
            },
        )

        val mensaje = state.error ?: state.aviso
        if (mensaje != null) {
            Text(
                mensaje, style = FiniaText.RowTitle,
                color = if (state.error != null) FiniaColors.Danger else FiniaColors.Accent,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }

        Button(
            onClick = vm::submit,
            enabled = !state.cargando,
            colors = ButtonDefaults.buttonColors(
                containerColor = FiniaColors.Accent, contentColor = Color.White,
                disabledContainerColor = FiniaColors.Accent.copy(alpha = 0.5f), disabledContentColor = Color.White,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp),
        ) {
            if (state.cargando) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            } else {
                Text(if (state.registrando) "Crear cuenta" else "Iniciar sesión", style = FiniaText.Button)
            }
        }
        if (!state.registrando) {
            TextButton(
                onClick = vm::recuperarPassword, enabled = !state.cargando,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text("¿Olvidaste tu contraseña?", style = FiniaText.ButtonSmall, color = FiniaColors.Accent)
            }
        }
    }
}

@Composable
private fun AuthField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    tipo: ContentType,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        textStyle = TextStyle(fontSize = 15.sp, color = FiniaColors.TextPrimary),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        trailingIcon = trailingIcon,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = FiniaColors.Accent, unfocusedBorderColor = FiniaColors.BorderDisabled,
            focusedLabelColor = FiniaColors.Accent, unfocusedLabelColor = FiniaColors.TextMuted,
            cursorColor = FiniaColors.Accent,
            focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
        ),
        modifier = Modifier.fillMaxWidth().semantics { contentType = tipo },
    )
}
