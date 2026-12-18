package com.devmastercrack.finia.presentation.finia.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devmastercrack.finia.core.theme.FiniaColors
import com.devmastercrack.finia.core.theme.FiniaText
import com.devmastercrack.finia.presentation.finia.components.SheetHandle
import com.devmastercrack.finia.presentation.finia.model.Account
import com.devmastercrack.finia.presentation.finia.model.CardBackground
import kotlinx.coroutines.launch

/**
 * Confirmation for deleting an account/card from the Mis cuentas delete mode, as a bottom sheet
 * styled like the app's other sheets (same scrim, rounded top, handle). A mini preview of the card,
 * a short title, one gray line and two stacked wide buttons: soft-red "Eliminar" and gray "Cancelar".
 * Both buttons slide the sheet down before acting.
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
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) { SheetHandle() }
            Spacer(Modifier.height(24.dp))
            MiniCardPreview(account)
            Spacer(Modifier.height(20.dp))
            Text(
                "¿Eliminar esta $cosa?", style = FiniaText.SheetTitle, color = FiniaColors.TextPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                linea,
                fontSize = 14.sp, lineHeight = 19.sp, color = FiniaColors.TextMuted, textAlign = TextAlign.Center,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(26.dp))
            SheetButton("Eliminar", bg = FiniaColors.DangerSoft, fg = FiniaColors.Danger) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                close(onConfirm)
            }
            Spacer(Modifier.height(10.dp))
            SheetButton("Cancelar", bg = FiniaColors.SurfaceNeutral2, fg = FiniaColors.TextPrimary) { close(onDismiss) }
        }
    }
}

/** Small, flat version of the carousel card so it's obvious which one is going away. */
@Composable
private fun MiniCardPreview(account: Account) {
    val shape = RoundedCornerShape(18.dp)
    val bg = when (val b = account.cardBg) {
        is CardBackground.Solid -> Modifier.background(b.color)
        is CardBackground.Gradient -> Modifier.background(b.brush)
    }
    val lightCard = account.cardFg.luminance() < 0.5f
    Row(
        Modifier
            .width(240.dp)
            .height(72.dp)
            .clip(shape)
            .then(bg)
            .then(if (lightCard) Modifier.border(1.dp, FiniaColors.BorderSubtle, shape) else Modifier)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(if (lightCard) Color.White else Color.White.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(account.emoji, fontSize = 18.sp)
        }
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(
                account.nombre, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = account.cardFg,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                account.tipo.label + (account.digitos?.takeIf { it.isNotBlank() }?.let { " · •••• $it" } ?: ""),
                fontSize = 12.sp, color = account.cardFg.copy(alpha = 0.65f),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SheetButton(label: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = fg)
    }
}
