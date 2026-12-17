package com.devmastercrack.finia.presentation.finia.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devmastercrack.finia.core.theme.FiniaColors
import com.devmastercrack.finia.core.theme.FiniaText
import com.devmastercrack.finia.presentation.finia.FiniaUiState
import com.devmastercrack.finia.presentation.finia.FiniaViewModel
import com.devmastercrack.finia.presentation.finia.ReviewItem
import com.devmastercrack.finia.presentation.finia.category
import com.devmastercrack.finia.presentation.finia.isoDate
import com.devmastercrack.finia.presentation.finia.components.SheetHandle
import com.devmastercrack.finia.presentation.finia.model.Account
import com.devmastercrack.finia.presentation.finia.reviewItems
import com.devmastercrack.finia.presentation.finia.util.fmt
import com.devmastercrack.finia.presentation.finia.util.shortDateLabel

/** Bandeja "Por revisar": lo que Finia detectó en los avisos del banco, esperando un toque. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewSheet(state: FiniaUiState, vm: FiniaViewModel, modifier: Modifier = Modifier) {
    val items = remember(state.pendingDetections, state.accounts) { reviewItems(state.pendingDetections, state.accounts) }
    if (items.isEmpty()) return
    ModalBottomSheet(
        onDismissRequest = vm::closeReview,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = modifier,
        containerColor = FiniaColors.ScreenBg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Box(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), contentAlignment = Alignment.Center) { SheetHandle() }
            Text("Por revisar", style = FiniaText.SheetTitle, color = FiniaColors.TextPrimary, modifier = Modifier.padding(top = 8.dp))
            Text(
                "Lo detecté en los avisos de tus bancos. Nada se guarda hasta que lo confirmes.",
                style = FiniaText.Secondary, color = FiniaColors.TextSecondary, modifier = Modifier.padding(top = 2.dp, bottom = 14.dp),
            )
            LazyColumn(Modifier.heightIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(items, key = { it.id }) { item -> ReviewCard(item, state.accounts, vm) }
            }
        }
    }
}

@Composable
private fun ReviewCard(item: ReviewItem, accounts: List<Account>, vm: FiniaViewModel) {
    val d = item.main
    val account = if (item.isTransfer) null else d.account(accounts)
    val title = when {
        item.isTransfer -> "Traspaso entre tus cuentas"
        d.merchant.isNotBlank() -> d.merchant
        d.incoming -> "Ingreso"
        else -> "Gasto"
    }
    val detail = when {
        item.isTransfer -> {
            val from = item.outgoing.account(accounts)?.nombre ?: item.outgoing.label
            val to = item.incoming?.account(accounts)?.nombre ?: item.incoming?.label.orEmpty()
            "$from → $to · no cuenta como gasto"
        }
        account != null -> "${account.nombre} · ${d.category().first}"
        else -> "${d.label} · elige la cuenta"
    }
    val amountColor = when {
        item.isTransfer -> FiniaColors.TextPrimary
        d.incoming -> FiniaColors.Accent
        else -> FiniaColors.Danger
    }
    val sign = if (item.isTransfer) "" else if (d.incoming) "+ " else "- "
    val needsAccount = !item.isTransfer && account == null
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(1.dp, FiniaColors.BorderSubtle, RoundedCornerShape(18.dp))
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).clip(CircleShape).background(FiniaColors.PastelNeutral), contentAlignment = Alignment.Center) {
                Text(if (item.isTransfer) "🔁" else d.category().second, fontSize = 18.sp)
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(title, style = FiniaText.RowTitleSemibold, color = FiniaColors.TextPrimary, maxLines = 1)
                Text(
                    "$detail · ${shortDateLabel(d.isoDate)}",
                    style = FiniaText.Secondary, color = if (needsAccount) FiniaColors.LowConfidenceWarn else FiniaColors.TextSecondary,
                    maxLines = 2,
                )
            }
            Text(sign + fmt(d.cents / 100.0), style = FiniaText.RowTitleSemibold, color = amountColor)
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { vm.discardDetection(item.id) }) {
                Text("Descartar", style = FiniaText.LabelSmall, color = FiniaColors.TextSecondary)
            }
            Box(Modifier.weight(1f))
            OutlinedButton(onClick = { vm.editDetection(item.id) }, shape = RoundedCornerShape(12.dp)) {
                Text("Revisar", style = FiniaText.LabelSmall, color = FiniaColors.TextPrimary)
            }
            Button(
                onClick = { vm.saveDetection(item.id) },
                colors = ButtonDefaults.buttonColors(containerColor = FiniaColors.Accent),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(if (needsAccount) "Elegir cuenta" else "Guardar", style = FiniaText.LabelSmall, color = Color.White)
            }
        }
    }
}
