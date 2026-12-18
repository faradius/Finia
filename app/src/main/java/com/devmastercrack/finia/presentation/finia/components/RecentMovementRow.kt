package com.devmastercrack.finia.presentation.finia.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devmastercrack.finia.core.theme.FiniaColors
import com.devmastercrack.finia.core.theme.FiniaText
import com.devmastercrack.finia.presentation.finia.model.Transaction
import com.devmastercrack.finia.presentation.finia.util.fmt

/**
 * Short title for a movement: the user's own note when it says something, otherwise the
 * category name. Generic placeholders some clients save as the concept ("Movimiento
 * registrado"…) never reach the screen.
 */
fun movementTitle(tx: Transaction): String {
    val concepto = tx.concepto.trim()
    val generic = concepto.isBlank() || concepto.startsWith("Movimiento registrado", ignoreCase = true) ||
        concepto.equals("Movimiento", ignoreCase = true)
    return when {
        !generic -> concepto
        tx.categoria.isNotBlank() -> tx.categoria
        tx.monto > 0 -> "Ingreso"
        else -> "Gasto"
    }
}

/**
 * Inicio's "Movimientos recientes" row: category icon in a soft circle, a short title, one small
 * gray line (account · date) and the signed amount on the right — red for gastos, green for
 * ingresos, neutral for transfers.
 */
@Composable
fun RecentMovementRow(tx: Transaction, cuentaNombre: String, modifier: Modifier = Modifier) {
    val isTransfer = tx.categoria == "Transferencia"
    val isIngreso = tx.monto > 0
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIconCircle(
            emoji = tx.emoji.ifBlank { "💳" },
            bg = if (isIngreso && !isTransfer) FiniaColors.AccentSoft else FiniaColors.PastelNeutral,
            size = 42.dp,
        )
        Column(Modifier.weight(1f).padding(start = 14.dp, end = 10.dp)) {
            Text(
                movementTitle(tx), style = FiniaText.RowTitleSemibold.copy(fontSize = 15.sp),
                color = FiniaColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                listOf(cuentaNombre, tx.fechaLabel).filter { it.isNotBlank() }.joinToString(" · "),
                style = FiniaText.Secondary, color = FiniaColors.TextSecondary,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp),
            )
        }
        Text(
            (if (isIngreso) "+" else "-") + fmt(kotlin.math.abs(tx.monto)),
            style = FiniaText.RowTitleBold.copy(fontSize = 15.sp),
            color = when {
                isTransfer -> FiniaColors.TextPrimary
                isIngreso -> FiniaColors.Accent
                else -> FiniaColors.Danger
            },
        )
    }
}

/**
 * Light empty state for Inicio's movement list: soft green circle, one short title, one gray
 * line and (optionally) a small green pill to add the first movement.
 */
@Composable
fun MovementsEmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(56.dp).clip(CircleShape).background(FiniaColors.AccentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.ReceiptLong, contentDescription = null, tint = FiniaColors.Accent, modifier = Modifier.size(26.dp))
        }
        Text(
            title, style = FiniaText.SectionTitle.copy(fontSize = 16.sp), color = FiniaColors.TextPrimary,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 14.dp),
        )
        Text(
            body, style = FiniaText.Secondary.copy(fontSize = 13.sp, lineHeight = 18.sp), color = FiniaColors.TextSecondary,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp),
        )
        if (actionLabel != null) {
            Row(
                Modifier
                    .padding(top = 16.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(FiniaColors.AccentSoft)
                    .border(1.dp, FiniaColors.Accent.copy(alpha = 0.25f), RoundedCornerShape(percent = 50))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = FiniaColors.Accent, modifier = Modifier.size(16.dp))
                Text(actionLabel, style = FiniaText.RowTitleSemibold.copy(fontSize = 13.sp), color = FiniaColors.Accent)
            }
        }
    }
}
