package com.devmastercrack.finia.presentation.finia.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devmastercrack.finia.core.theme.FiniaColors
import com.devmastercrack.finia.core.theme.FiniaText
import com.devmastercrack.finia.presentation.finia.FiniaUiState
import com.devmastercrack.finia.presentation.finia.FiniaViewModel
import com.devmastercrack.finia.presentation.finia.components.SegmentedControl
import com.devmastercrack.finia.presentation.finia.components.SheetHandle
import com.devmastercrack.finia.presentation.finia.deriveAccountView
import com.devmastercrack.finia.presentation.finia.model.AccCalField
import com.devmastercrack.finia.presentation.finia.model.Account
import com.devmastercrack.finia.presentation.finia.model.AccountType
import com.devmastercrack.finia.presentation.finia.model.CardBackground
import com.devmastercrack.finia.presentation.finia.model.CreditPrimaryView
import com.devmastercrack.finia.presentation.finia.util.fmt

/** Dark-ish gray for secondary text that still reads well (instead of the faded light gray). */
private val SoftInk = Color(0xFF5F6359)
private val FieldHint = Color(0xFF7C7F78)
private val Green = FiniaColors.Accent
private val GreenSoft = FiniaColors.AccentSoft

/**
 * Account detail sheet (tap a card in Mis cuentas). View mode: header with the account's icon tile,
 * name and type, the balance big in dark green, and the Gastos/Abonos/Transf. summary chips.
 * Edit mode (pencil) follows "Nueva cuenta": icon tile + name field, type and balance fields,
 * a green "Guardar" and a secondary "Cancelar" (deleting lives on the card's long-press).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountDetailSheet(state: FiniaUiState, vm: FiniaViewModel, modifier: Modifier = Modifier) {
    val acc = state.accounts.find { it.id == state.accountConfigOpen } ?: return
    val view = remember(acc, state.creditPrimaryView) { deriveAccountView(acc, state.creditPrimaryView) }
    val detailTx = remember(state.recentTx, acc.id) { state.recentTx.filter { it.cuentaId == acc.id } }
    val gastosCount = detailTx.count { it.monto < 0 }
    val ingresosCount = detailTx.count { it.monto > 0 }
    val transferCount = detailTx.count { it.categoria == "Transferencia" }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // Cap how tall the sheet can grow (credit cards show extra sections) while letting short
    // accounts wrap to their real content.
    val maxSheetHeight = LocalConfiguration.current.screenHeightDp.dp * 0.85f

    ModalBottomSheet(
        onDismissRequest = vm::closeAccountConfig,
        sheetState = sheetState,
        modifier = modifier,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null,
    ) {
        Column(Modifier.fillMaxWidth().heightIn(max = maxSheetHeight).imePadding()) {
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp),
            ) {
                Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) { SheetHandle() }
                if (state.accountEditMode) {
                    EditContent(state, vm, acc, view.saldoLabel)
                } else {
                    ViewContent(state, vm, acc, view, gastosCount, ingresosCount, transferCount)
                }
                if (acc.isCredit && state.accountEditMode) CreditEditSection(state, vm, acc, view)
                Spacer(Modifier.height(4.dp))
            }

            // Fixed footer: "Pagar tarjeta" in view mode (credit), Cancelar / Guardar in edit mode.
            if (state.accountEditMode) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(start = 12.dp, end = 22.dp, top = 14.dp, bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TextButton(onClick = vm::cancelAccountEdit, modifier = Modifier.weight(0.9f).height(54.dp)) {
                        Text("Cancelar", style = FiniaText.Button.copy(fontSize = 15.sp), color = FiniaColors.TextMuted)
                    }
                    Button(
                        onClick = vm::toggleAccountEditMode,
                        colors = ButtonDefaults.buttonColors(containerColor = Green),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.weight(1.4f).height(54.dp),
                    ) {
                        Text("Guardar", style = FiniaText.Button.copy(fontSize = 15.sp), color = Color.White)
                    }
                }
            } else if (acc.isCredit) {
                Button(
                    onClick = vm::openCardPayment,
                    colors = ButtonDefaults.buttonColors(containerColor = Green),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 16.dp)
                        .height(54.dp),
                ) {
                    Text("Pagar tarjeta", style = FiniaText.Button.copy(fontSize = 15.sp), color = Color.White)
                }
            } else {
                Spacer(Modifier.navigationBarsPadding().height(20.dp))
            }
        }
    }
}

@Composable
private fun ViewContent(
    state: FiniaUiState,
    vm: FiniaViewModel,
    acc: Account,
    view: com.devmastercrack.finia.presentation.finia.AccountView,
    gastos: Int,
    abonos: Int,
    transf: Int,
) {
    var swipeAccum by remember { mutableFloatStateOf(0f) }
    // Header: icon tile, name + type, then « » to switch accounts and the pencil.
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 14.dp)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (swipeAccum > 40) vm.switchAccountPrev() else if (swipeAccum < -40) vm.switchAccountNext()
                        swipeAccum = 0f
                    },
                    onHorizontalDrag = { change, dragAmount -> change.consume(); swipeAccum += dragAmount },
                )
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AccountTile(acc, size = 52)
        Column(Modifier.weight(1f).padding(start = 12.dp, end = 8.dp)) {
            Text(
                acc.nombre, style = FiniaText.RowTitleBold.copy(fontSize = 18.sp), color = FiniaColors.TextPrimary,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Row(Modifier.padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.CreditCard, contentDescription = null, tint = SoftInk, modifier = Modifier.size(14.dp))
                Text(acc.tipo.label, style = TextStyle(fontWeight = FontWeight.Medium, fontSize = 13.sp), color = SoftInk, modifier = Modifier.padding(start = 5.dp))
            }
        }
        // ‹ › share one quiet capsule so the header reads as name + one control group + pencil.
        Row(
            Modifier.height(36.dp).clip(CircleShape).background(FiniaColors.SurfaceNeutral),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NavArrow(Icons.Filled.KeyboardArrowLeft, "Cuenta anterior", vm::switchAccountPrev)
            NavArrow(Icons.Filled.KeyboardArrowRight, "Siguiente cuenta", vm::switchAccountNext)
        }
        Spacer(Modifier.size(8.dp))
        RoundIconButton(Icons.Outlined.Edit, "Editar cuenta", tint = Green, bg = GreenSoft, iconSize = 18, onClick = vm::toggleAccountEditMode)
    }

    if (acc.isCredit) {
        CreditView(state, vm, acc, view, gastos, abonos, transf)
        return
    }

    // Balance block: soft green panel, label and the amount in dark green.
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(GreenSoft)
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Text(view.saldoLabel, style = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp), color = Green)
        Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.Bottom) {
            Text("$", style = FiniaText.AmountMedium, color = Green, modifier = Modifier.padding(bottom = 4.dp, end = 2.dp))
            Text(fmt(view.available).removePrefix("$").removePrefix("-"), style = FiniaText.AmountXL.copy(fontSize = 38.sp), color = Green)
        }
    }

    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatChip(Modifier.weight(1f), Icons.Rounded.ArrowUpward, FiniaColors.Danger, FiniaColors.DangerSoft, gastos, "Gastos")
        StatChip(Modifier.weight(1f), Icons.Rounded.ArrowDownward, Green, GreenSoft, abonos, if (acc.isCredit) "Ingresos" else "Abonos")
        StatChip(Modifier.weight(1f), Icons.Rounded.SwapHoriz, SoftInk, FiniaColors.SegmentedTrack, transf, "Transf.")
    }
}

@Composable
private fun EditContent(state: FiniaUiState, vm: FiniaViewModel, acc: Account, saldoLabel: String) {
    Text(
        "Editar cuenta", style = FiniaText.SheetTitle, color = FiniaColors.TextPrimary,
        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
    )

    // Icon tile (tap = change icon) with the name field beside it, like "Nueva cuenta".
    Row(
        Modifier.fillMaxWidth().padding(top = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AccountTile(acc, size = 54, open = state.accountEmojiPickerOpen, onClick = vm::toggleEmojiPicker)
        Column(Modifier.weight(1f)) {
            EditField(state.accountConfigName, vm::onAccountConfigNameChange, "Nombre", capitalization = KeyboardCapitalization.Sentences)
        }
    }
    if (state.accountEmojiPickerOpen) {
        EmojiGrid(com.devmastercrack.finia.presentation.finia.model.AccountEmojiOptions, vm::selectAccountEmoji)
    }

    Spacer(Modifier.height(12.dp))
    val tipo = state.accountConfigTipo ?: acc.tipo
    FieldShell(focused = state.tipoPickerOpen, leadingIcon = Icons.Outlined.CreditCard, onClick = vm::toggleTipoPicker) {
        Column(Modifier.weight(1f).padding(vertical = 7.dp)) {
            Text("Tipo", style = SmallLabel, color = if (state.tipoPickerOpen) Green else FieldHint)
            Text(tipo.label, style = FieldText, color = FiniaColors.TextPrimary)
        }
        Icon(
            if (state.tipoPickerOpen) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowRight,
            contentDescription = null, tint = FieldHint, modifier = Modifier.size(22.dp),
        )
    }
    if (state.tipoPickerOpen) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .border(1.dp, FiniaColors.BorderSubtle, RoundedCornerShape(16.dp))
                .padding(6.dp),
        ) {
            AccountType.entries.forEach { tp ->
                val selected = tp == tipo
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) GreenSoft else Color.Transparent)
                        .clickable { vm.selectTipo(tp) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(tp.label, style = FieldText.copy(fontSize = 15.sp), color = if (selected) Green else FiniaColors.TextPrimary)
                    if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = Green, modifier = Modifier.size(18.dp))
                }
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    EditField(
        state.accountReajusteValue, vm::onReajusteChange, saldoLabel,
        keyboardType = KeyboardType.Decimal,
        leadingIcon = Icons.Filled.Payments,
        trailing = { Text("MXN", style = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp), color = Green) },
    )
}

/**
 * Credit card, view mode: one green panel (Tarjeta / Mi límite tabs, what's available big, the usage
 * bar with used vs. total under it), one compact Corte · Próximo pago row with days left, and the
 * movement counts as quiet inline pills.
 */
@Composable
private fun CreditView(
    state: FiniaUiState,
    vm: FiniaViewModel,
    acc: Account,
    view: com.devmastercrack.finia.presentation.finia.AccountView,
    gastos: Int,
    abonos: Int,
    transf: Int,
) {
    val isCapacidad = state.creditPrimaryView == CreditPrimaryView.CAPACIDAD
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(GreenSoft)
            .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 16.dp),
    ) {
        Row(
            Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.6f)).padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PanelTab("Tarjeta", isCapacidad) { vm.setCreditPrimaryView(CreditPrimaryView.CAPACIDAD) }
            PanelTab("Mi límite", !isCapacidad) { vm.setCreditPrimaryView(CreditPrimaryView.LIMITE) }
        }
        Text(
            if (isCapacidad) "Disponible" else "Te queda de tu límite",
            style = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp), color = Green,
            modifier = Modifier.padding(top = 14.dp),
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text("$", style = FiniaText.AmountMedium, color = Green, modifier = Modifier.padding(bottom = 4.dp, end = 2.dp))
            Text(fmt(view.available).removePrefix("$").removePrefix("-"), style = FiniaText.AmountXL.copy(fontSize = 38.sp), color = Green)
        }
        Box(
            Modifier.fillMaxWidth().padding(top = 12.dp).height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color.White),
        ) {
            Box(Modifier.fillMaxWidth(view.pct / 100f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(view.pctColor))
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Usado ${fmt(view.usedAmount)}", style = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                color = FiniaColors.TextPrimary, modifier = Modifier.weight(1f),
            )
            Text(
                "de ${fmt(view.denomAmount)}", style = TextStyle(fontWeight = FontWeight.Medium, fontSize = 13.sp),
                color = SoftInk,
            )
        }
    }

    // Corte · Próximo pago in one row, each with its icon and the days left.
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, FiniaColors.BorderSubtle, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DateCell(Modifier.weight(1f), Icons.Outlined.Event, "Corte", acc.corte)
        Box(Modifier.size(width = 1.dp, height = 34.dp).background(FiniaColors.BorderSubtle))
        DateCell(Modifier.weight(1f).padding(start = 14.dp), Icons.Filled.Payments, "Próximo pago", acc.pago)
    }

    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
    ) {
        CountPill(Icons.Rounded.ArrowUpward, FiniaColors.Danger, gastos, "gastos")
        CountPill(Icons.Rounded.ArrowDownward, Green, abonos, "ingresos")
        CountPill(Icons.Rounded.SwapHoriz, SoftInk, transf, "transf.")
    }
}

/** Credit card, edit mode: what the slider sets (card credit or personal limit) plus Corte / Próx. pago. */
@Composable
private fun CreditEditSection(state: FiniaUiState, vm: FiniaViewModel, acc: Account, view: com.devmastercrack.finia.presentation.finia.AccountView) {
    SegmentedControl(
        options = listOf("Crédito de la tarjeta", "Mi límite"),
        selectedIndex = if (state.creditPrimaryView == CreditPrimaryView.CAPACIDAD) 0 else 1,
        onSelect = { vm.setCreditPrimaryView(if (it == 0) CreditPrimaryView.CAPACIDAD else CreditPrimaryView.LIMITE) },
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
    )
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(view.denomLabel, style = FiniaText.LabelSmall, color = SoftInk)
        Text(fmt(state.accountConfigDenomValue), style = FiniaText.RowTitleBold.copy(fontSize = 15.sp), color = FiniaColors.TextPrimary)
    }
    Slider(
        value = state.accountConfigDenomValue.toFloat(),
        onValueChange = { vm.onDenomSliderChange(it.toDouble()) },
        valueRange = 500f..100000f,
        colors = SliderDefaults.colors(thumbColor = Green, activeTrackColor = Green),
    )
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MiniStatBox(Modifier.weight(1f), "Corte", state.accountConfigCorte, onClick = { vm.openAccCal(AccCalField.CORTE) })
        MiniStatBox(Modifier.weight(1f), "Próx. pago", state.accountConfigPago, onClick = { vm.openAccCal(AccCalField.PAGO) })
    }
}

@Composable
private fun PanelTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        label,
        style = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp),
        color = if (selected) Green else SoftInk,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) Color.White else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 5.dp),
    )
}

@Composable
private fun DateCell(modifier: Modifier, icon: ImageVector, label: String, value: String?) {
    val days = remember(value) { daysUntilDay(value) }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(GreenSoft), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Green, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.padding(start = 10.dp)) {
            Text(label, style = SmallLabel, color = SoftInk, maxLines = 1)
            val shown = value?.trim().orEmpty().let { if (it.all(Char::isDigit) && it.isNotEmpty()) "Día $it" else it.ifEmpty { "—" } }
            Text(shown, style = FiniaText.RowTitleBold.copy(fontSize = 15.sp, lineHeight = 18.sp), color = FiniaColors.TextPrimary, maxLines = 1)
            if (days != null) {
                Text(
                    when (days) { 0 -> "Hoy"; 1 -> "Mañana"; else -> "En $days días" },
                    style = SmallLabel.copy(fontWeight = FontWeight.SemiBold), color = Green, maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun CountPill(icon: ImageVector, color: Color, count: Int, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        Text(
            "$count $label", style = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.5.sp),
            color = SoftInk, modifier = Modifier.padding(start = 4.dp),
        )
    }
}

@Composable
private fun NavArrow(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = description, tint = FiniaColors.TextPrimary, modifier = Modifier.size(22.dp))
    }
}

/** Days from today to the next time the month reaches the label's day ("28", "15 dic" → 28 / 15). */
private fun daysUntilDay(label: String?): Int? {
    val day = label?.let { Regex("""^\s*(\d{1,2})""").find(it)?.groupValues?.get(1)?.toIntOrNull() } ?: return null
    if (day !in 1..31) return null
    val today = java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
    }
    val target = (today.clone() as java.util.Calendar).apply {
        set(java.util.Calendar.DAY_OF_MONTH, minOf(day, getActualMaximum(java.util.Calendar.DAY_OF_MONTH)))
        if (before(today)) {
            set(java.util.Calendar.DAY_OF_MONTH, 1)
            add(java.util.Calendar.MONTH, 1)
            set(java.util.Calendar.DAY_OF_MONTH, minOf(day, getActualMaximum(java.util.Calendar.DAY_OF_MONTH)))
        }
    }
    return ((target.timeInMillis - today.timeInMillis + 3_600_000L) / 86_400_000L).toInt()
}

/** The account's icon on its card color (light cards get a thin border so they don't vanish on white). */
@Composable
private fun AccountTile(acc: Account, size: Int, open: Boolean = false, onClick: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(16.dp)
    val lightCard = acc.cardFg.luminance() < 0.5f
    val bg = when (val b = acc.cardBg) {
        is CardBackground.Solid -> Modifier.background(if (b.color == Color.Transparent) FiniaColors.NoColorCardBg else b.color, shape)
        is CardBackground.Gradient -> Modifier.background(b.brush, shape)
    }
    Box(
        Modifier
            .size(size.dp)
            .clip(shape)
            .then(bg)
            .border(
                if (open) 3.dp else 1.dp,
                when {
                    open -> GreenSoft
                    lightCard -> FiniaColors.BorderSubtle
                    else -> Color.Transparent
                },
                shape,
            )
            .then(if (onClick != null) Modifier.clickable(onClickLabel = "Cambiar ícono", onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(acc.emoji, fontSize = (size * 0.45f).sp)
    }
}

@Composable
private fun RoundIconButton(
    icon: ImageVector,
    description: String,
    tint: Color = FiniaColors.TextPrimary,
    bg: Color = FiniaColors.SurfaceNeutral,
    iconSize: Int = 22,
    onClick: () -> Unit,
) {
    Box(
        Modifier.size(36.dp).clip(CircleShape).background(bg).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(iconSize.dp))
    }
}

@Composable
private fun StatChip(modifier: Modifier, icon: ImageVector, color: Color, soft: Color, count: Int, label: String) {
    Row(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, FiniaColors.BorderSubtle, RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(soft), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(17.dp))
        }
        Column(Modifier.padding(start = 8.dp)) {
            Text(count.toString(), style = FiniaText.RowTitleBold.copy(fontSize = 16.sp, lineHeight = 18.sp), color = FiniaColors.TextPrimary)
            Text(label, style = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.5.sp, lineHeight = 14.sp), color = SoftInk, maxLines = 1)
        }
    }
}

@Composable
private fun EmojiGrid(options: List<String>, onSelect: (String) -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .background(FiniaColors.SurfaceNeutral, RoundedCornerShape(16.dp))
            .padding(10.dp),
    ) {
        options.chunked(6).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { emoji ->
                    Box(
                        Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).clickable { onSelect(emoji) },
                        contentAlignment = Alignment.Center,
                    ) { Text(emoji, fontSize = 19.sp) }
                }
            }
        }
    }
}

@Composable
private fun MiniStatBox(modifier: Modifier, label: String, value: String, onClick: (() -> Unit)? = null) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(FiniaColors.SurfaceNeutral)
            .then(if (onClick != null) Modifier.border(1.5.dp, Green, RoundedCornerShape(16.dp)).clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(label, style = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.5.sp), color = SoftInk)
        Text(value, style = FiniaText.RowTitleBold.copy(fontSize = 15.sp), color = FiniaColors.TextPrimary, modifier = Modifier.padding(top = 2.dp))
    }
}

private val SmallLabel = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.5.sp, lineHeight = 14.sp)
private val FieldText = TextStyle(fontWeight = FontWeight.Medium, fontSize = 16.sp, color = FiniaColors.TextPrimary)

/** Same rounded gray field as "Nueva cuenta": optional icon, green border only when focused. */
@Composable
private fun FieldShell(
    focused: Boolean,
    leadingIcon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(FiniaColors.SurfaceNeutral)
            .border(1.5.dp, if (focused) Green else Color.Transparent, RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(start = if (leadingIcon != null) 14.dp else 16.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, tint = if (focused) Green else FieldHint, modifier = Modifier.padding(end = 12.dp).size(22.dp))
        }
        content()
    }
}

@Composable
private fun EditField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.Words,
    leadingIcon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    var focused by remember { mutableStateOf(false) }
    BasicTextField(
        value = value,
        onValueChange = onChange,
        textStyle = FieldText,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            capitalization = if (keyboardType == KeyboardType.Text) capitalization else KeyboardCapitalization.None,
            imeAction = ImeAction.Next,
        ),
        modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
        decorationBox = { inner ->
            FieldShell(focused = focused, leadingIcon = leadingIcon) {
                Column(Modifier.weight(1f).padding(vertical = 7.dp)) {
                    Text(label, style = SmallLabel, color = if (focused) Green else FieldHint)
                    inner()
                }
                if (trailing != null) trailing()
            }
        },
    )
}
