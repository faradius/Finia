package com.devmastercrack.finia.presentation.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devmastercrack.finia.core.theme.FiniaColors
import com.devmastercrack.finia.core.theme.FiniaText

/** Acceso solo con Google: la misma cuenta entra y, si es la primera vez, se registra. */
@Composable
fun AuthScreen(state: AuthUiState, vm: AuthViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current

    Column(
        modifier
            .fillMaxSize()
            .background(FiniaColors.ScreenBg)
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 48.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Finia", style = FiniaText.AmountXL, color = FiniaColors.Accent)
        Text(
            "Entra con tu cuenta de Google. Tus cuentas y movimientos se guardan en la nube y te siguen a cualquier teléfono.",
            style = FiniaText.RowTitle, color = FiniaColors.TextMuted,
        )
        Spacer(Modifier.weight(1f))

        if (state.error != null) {
            Text(
                state.error, style = FiniaText.RowTitle, color = FiniaColors.Danger,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }

        OutlinedButton(
            onClick = { vm.entrarConGoogle(context) },
            enabled = !state.cargando,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, FiniaColors.BorderDisabled),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color.White, contentColor = FiniaColors.TextPrimary,
                disabledContainerColor = Color.White, disabledContentColor = FiniaColors.TextMuted,
            ),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            if (state.cargando) {
                CircularProgressIndicator(color = FiniaColors.Accent, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GoogleG()
                    Spacer(Modifier.width(10.dp))
                    Text("Continuar con Google", style = FiniaText.Button)
                }
            }
        }
    }
}

/** La "G" de Google con sus colores, sin depender de una imagen. */
@Composable
private fun GoogleG() {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = Color(0xFF4285F4), fontWeight = FontWeight.Bold, fontSize = 20.sp)) { append("G") }
        },
    )
}
