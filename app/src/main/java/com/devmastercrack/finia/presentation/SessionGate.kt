package com.devmastercrack.finia.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.devmastercrack.finia.core.theme.FiniaColors
import com.devmastercrack.finia.core.theme.FiniaText
import com.devmastercrack.finia.presentation.auth.AuthScreen
import com.devmastercrack.finia.presentation.auth.AuthViewModel
import com.devmastercrack.finia.presentation.finia.FiniaRoot
import com.devmastercrack.finia.presentation.finia.FiniaViewModel

/** Sin sesión muestra el inicio de sesión; con sesión, la app en cuanto llegan los datos. */
@Composable
fun SessionGate(
    modifier: Modifier = Modifier,
    authVm: AuthViewModel = viewModel(),
    finiaVm: FiniaViewModel = viewModel(),
) {
    val user by authVm.user.collectAsStateWithLifecycle()
    if (user == null) {
        val authState by authVm.state.collectAsStateWithLifecycle()
        AuthScreen(authState, authVm, modifier)
        return
    }

    val state by finiaVm.state.collectAsStateWithLifecycle()
    if (!state.dataLoading && !state.dataError) {
        FiniaRoot(modifier, finiaVm)
        return
    }
    Box(modifier.fillMaxSize().background(FiniaColors.ScreenBg), contentAlignment = Alignment.Center) {
        if (state.dataError) {
            Column(
                Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("No pudimos cargar tus datos", style = FiniaText.SheetTitle, color = FiniaColors.TextPrimary)
                TextButton(onClick = finiaVm::retryLoad) { Text("Reintentar", style = FiniaText.Button, color = FiniaColors.Accent) }
                TextButton(onClick = finiaVm::signOut) { Text("Cerrar sesión", style = FiniaText.ButtonSmall, color = FiniaColors.TextMuted) }
            }
        } else {
            CircularProgressIndicator(color = FiniaColors.Accent)
        }
    }
}
