package com.devmastercrack.finia.presentation.finia.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devmastercrack.finia.core.theme.FiniaColors
import com.devmastercrack.finia.core.theme.FiniaText
import com.devmastercrack.finia.presentation.finia.components.SheetHandle
import com.devmastercrack.finia.presentation.finia.model.Account
import kotlinx.coroutines.launch

/**
 * Confirmation for deleting an account/card from the Mis cuentas delete mode, as a compact bottom
 * sheet styled like the app's other sheets (same scrim, rounded top, handle): a short title, one gray
 * line and the same Cancelar / primary button row as NewAccountSheet (TextButton + filled 54dp button,
 * 18dp corners, 0.8/1.4 weights), with the primary action in red. No card preview — the card being
 * deleted is already on screen behind the sheet. Both buttons slide the sheet down before acting.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeleteAccountSheet(
    account: Account,
    movimientos: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    fun close(then: () -> Unit) {
        scope.launch { sheetState.hide() }.invokeOnCompletion { then() }
    }
    val cosa = if (account.isCredit) "tarjeta" else "cuenta"
    val linea = when (movimientos) {
        0 -> "Esta acción no se puede deshacer."
        1 -> "También se borrará su movimiento."
        else -> "También se borrarán sus $movimientos movimientos."
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null,
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) { SheetHandle() }
            Spacer(Modifier.height(22.dp))
            Text(
                "¿Eliminar esta $cosa?", style = FiniaText.SheetTitle, color = FiniaColors.TextPrimary,
                textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 22.dp),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                linea,
                fontSize = 14.sp, lineHeight = 19.sp, color = FiniaColors.TextMuted, textAlign = TextAlign.Center,
                maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 22.dp),
            )
            Spacer(Modifier.height(14.dp))
            // Same Cancelar / primary row as NewAccountSheet, primary in red.
            Row(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 12.dp, end = 22.dp, top = 12.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    onClick = { close(onDismiss) },
                    modifier = Modifier.weight(0.8f).height(54.dp),
                ) {
                    Text("Cancelar", style = FiniaText.Button.copy(fontSize = 15.sp), color = FiniaColors.TextPrimary)
                }
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        close(onConfirm)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FiniaColors.Danger),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1.4f).height(54.dp),
                ) {
                    Text("Eliminar", style = FiniaText.Button.copy(fontSize = 15.sp), color = Color.White)
                }
            }
        }
    }
}
