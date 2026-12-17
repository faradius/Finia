package com.devmastercrack.finia.presentation.finia.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.devmastercrack.finia.core.theme.NewAccountSwatches
import com.devmastercrack.finia.presentation.finia.FiniaUiState
import com.devmastercrack.finia.presentation.finia.FiniaViewModel
import com.devmastercrack.finia.presentation.finia.components.MastercardMark
import com.devmastercrack.finia.presentation.finia.components.SheetHandle
import com.devmastercrack.finia.presentation.finia.components.VisaMark
import com.devmastercrack.finia.presentation.finia.model.AccountType
import com.devmastercrack.finia.presentation.finia.model.CardNetwork
import com.devmastercrack.finia.presentation.finia.model.NewAccountEmojiOptions
import com.devmastercrack.finia.presentation.finia.model.defaultEmojiFor
import com.devmastercrack.finia.presentation.finia.util.cleanAmountInput
import com.devmastercrack.finia.presentation.finia.util.fmt
import com.devmastercrack.finia.presentation.finia.util.formatThousands
import com.devmastercrack.finia.presentation.finia.util.num

private val LabelStyle = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
private val HelperStyle = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp)

private fun typeHint(tipo: AccountType): String = when (tipo) {
    AccountType.CASH -> "Dinero físico que traes contigo o guardas en casa."
    AccountType.SAVINGS -> "Una cuenta de banco donde guardas tu dinero."
    AccountType.DEBIT -> "Tarjeta ligada a tu cuenta: gastas tu propio dinero."
    AccountType.CREDIT -> "Tarjeta con límite del banco que pagas cada mes."
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewAccountSheet(state: FiniaUiState, vm: FiniaViewModel, modifier: Modifier = Modifier) {
    val isCredit = state.newAccountTipo == AccountType.CREDIT
    val isCardType = state.newAccountTipo == AccountType.DEBIT || isCredit
    val usadoOverCapacidad = isCredit && num(state.newAccountUsado) > num(state.newAccountCapacidad)
    // Movements pick their account by name, so two accounts can't share one.
    val nombreRepetido = state.accounts.any { it.nombre.equals(state.newAccountName.trim(), ignoreCase = true) }
    val nombreVacio = state.newAccountName.isBlank()
    val disabled = nombreVacio || usadoOverCapacidad || nombreRepetido
    // Tells the user exactly why "Crear cuenta" is still off.
    val missingHint = when {
        nombreVacio -> "Escribe un nombre para poder crear la cuenta."
        nombreRepetido -> "Ya tienes una cuenta con ese nombre. Elige otro."
        usadoOverCapacidad -> "Lo usado no puede ser mayor que el límite."
        else -> null
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = vm::closeNewAccountSheet,
        sheetState = sheetState,
        modifier = modifier,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null,
    ) {
        Column(Modifier.fillMaxWidth().imePadding()) {
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
            ) {
                Box(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp), contentAlignment = Alignment.Center) { SheetHandle() }
                Text("Nueva cuenta", style = FiniaText.SheetTitle, color = FiniaColors.TextPrimary)
                Text(
                    "Registra dónde tienes tu dinero para llevar su saldo.",
                    style = HelperStyle, color = FiniaColors.TextSecondary,
                    modifier = Modifier.padding(top = 2.dp, bottom = 16.dp),
                )

                AccountPreview(state, isCredit, isCardType)

                // 1. Type — 2×2 grid so every option is fully visible.
                SectionLabel("Tipo de cuenta", top = 20.dp)
                AccountType.entries.chunked(2).forEach { rowTypes ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                        rowTypes.forEach { tp ->
                            TypeTile(tp, tp == state.newAccountTipo, Modifier.weight(1f)) { vm.setNewAccountTipo(tp) }
                        }
                    }
                }
                Text(typeHint(state.newAccountTipo), style = HelperStyle, color = FiniaColors.TextSecondary)

                // 2. Name + icon
                SectionLabel("Nombre", top = 20.dp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(FiniaColors.SurfaceNeutral)
                            .border(
                                1.5.dp,
                                if (state.newAccountEmojiPickerOpen) FiniaColors.Accent else Color.Transparent,
                                RoundedCornerShape(14.dp),
                            )
                            .clickable(onClick = vm::toggleNewAccountEmojiPicker),
                        contentAlignment = Alignment.Center,
                    ) { Text(state.newAccountEmoji, fontSize = 20.sp) }
                    BasicTextField(
                        value = state.newAccountName,
                        onValueChange = vm::onNewAccountNameChange,
                        textStyle = TextStyle(fontWeight = FontWeight.Medium, fontSize = 15.sp, color = FiniaColors.TextPrimary),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                        decorationBox = { inner ->
                            Box(
                                Modifier
                                    .background(Color.White, RoundedCornerShape(14.dp))
                                    .border(
                                        1.dp,
                                        if (nombreRepetido) FiniaColors.Danger else FiniaColors.BorderSubtle,
                                        RoundedCornerShape(14.dp),
                                    )
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (state.newAccountName.isEmpty()) {
                                    Text(namePlaceholder(state.newAccountTipo), style = TextStyle(fontSize = 15.sp), color = FiniaColors.TextSecondary)
                                }
                                inner()
                            }
                        },
                        modifier = Modifier.weight(1f).padding(start = 10.dp).height(48.dp),
                    )
                }
                Text(
                    if (nombreRepetido) "Ya tienes una cuenta con ese nombre." else "Toca el icono para cambiarlo.",
                    style = HelperStyle,
                    color = if (nombreRepetido) FiniaColors.Danger else FiniaColors.TextSecondary,
                    modifier = Modifier.padding(top = 6.dp),
                )

                if (state.newAccountEmojiPickerOpen) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 10.dp)) {
                        NewAccountEmojiOptions.forEach { emoji ->
                            val sel = emoji == state.newAccountEmoji
                            Box(
                                Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (sel) FiniaColors.AccentSoft else FiniaColors.SurfaceNeutral)
                                    .clickable { vm.setNewAccountEmoji(emoji) },
                                contentAlignment = Alignment.Center,
                            ) { Text(emoji, fontSize = 16.sp) }
                        }
                    }
                }

                // 3. Color
                SectionLabel("Color", top = 20.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    NewAccountSwatches.forEach { color ->
                        val sel = state.newAccountColor == color
                        Box(
                            Modifier
                                .size(34.dp)
                                .border(2.dp, if (sel) color else Color.Transparent, CircleShape)
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(color)
                                .clickable { vm.setNewAccountColor(color) },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (sel) Text("✓", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // 4. Network — only for cards.
                if (isCardType) {
                    SectionLabel("Red de la tarjeta", top = 20.dp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        NetworkOption(Modifier.weight(1f), state.newAccountNetwork == CardNetwork.VISA, { vm.setNewAccountNetwork(CardNetwork.VISA) }) {
                            VisaMark(color = if (state.newAccountNetwork == CardNetwork.VISA) FiniaColors.Accent else FiniaColors.TextPrimary)
                        }
                        NetworkOption(Modifier.weight(1f), state.newAccountNetwork == CardNetwork.MASTERCARD, { vm.setNewAccountNetwork(CardNetwork.MASTERCARD) }) {
                            MastercardMark(size = 16.dp)
                        }
                        NetworkOption(Modifier.weight(1f), state.newAccountNetwork == CardNetwork.OTHER, { vm.setNewAccountNetwork(CardNetwork.OTHER) }) {
                            Text("AMEX", style = FiniaText.RowTitleBold.copy(fontSize = 13.sp), color = if (state.newAccountNetwork == CardNetwork.OTHER) FiniaColors.Accent else FiniaColors.TextPrimary)
                        }
                    }
                }

                // 5. Money
                if (!isCredit) {
                    SectionLabel("Saldo inicial", top = 20.dp)
                    FiniaTextInput(
                        value = state.newAccountSaldo,
                        onValueChange = { vm.onNewAccountSaldoChange(cleanAmountInput(it)) },
                        placeholder = "0.00",
                        keyboardType = KeyboardType.Decimal,
                        prefix = "$",
                        suffix = "MXN",
                    )
                    Text(
                        "¿Cuánto tienes hoy en esta cuenta? Si no sabes, déjalo en 0 y ajústalo después.",
                        style = HelperStyle, color = FiniaColors.TextSecondary, modifier = Modifier.padding(top = 6.dp),
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(top = 20.dp)) {
                        Column(Modifier.weight(1f)) {
                            SectionLabel("Día de corte")
                            FiniaTextInput(state.newAccountCorte, vm::onNewAccountCorteChange, "28", KeyboardType.Number)
                        }
                        Column(Modifier.weight(1f)) {
                            SectionLabel("Día de pago")
                            FiniaTextInput(state.newAccountPago, vm::onNewAccountPagoChange, "15", KeyboardType.Number)
                        }
                    }
                    Text("Día del mes (1 a 31).", style = HelperStyle, color = FiniaColors.TextSecondary, modifier = Modifier.padding(top = 6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                        Column(Modifier.weight(1f)) {
                            SectionLabel("Límite de crédito")
                            FiniaTextInput(formatThousands(num(state.newAccountCapacidad)), vm::onNewAccountCapacidadChange, "20,000", KeyboardType.Decimal, prefix = "$")
                        }
                        Column(Modifier.weight(1f)) {
                            SectionLabel("Ya usado")
                            FiniaTextInput(
                                formatThousands(num(state.newAccountUsado)), vm::onNewAccountUsadoChange, "0", KeyboardType.Decimal, prefix = "$",
                                borderColor = if (usadoOverCapacidad) FiniaColors.Danger else FiniaColors.BorderSubtle,
                            )
                        }
                    }
                    val disponible = maxOf(0.0, num(state.newAccountCapacidad) - num(state.newAccountUsado))
                    val pct = if (num(state.newAccountCapacidad) <= 0) 0f else (num(state.newAccountUsado) / num(state.newAccountCapacidad)).toFloat().coerceIn(0f, 1f)
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(FiniaColors.SurfaceNeutral)
                            .padding(12.dp),
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Crédito disponible", style = LabelStyle, color = FiniaColors.TextSecondary)
                            Text(fmt(disponible), style = FiniaText.AmountSmall, color = FiniaColors.TextPrimary)
                        }
                        Box(Modifier.fillMaxWidth().padding(top = 8.dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(FiniaColors.SegmentedTrack)) {
                            Box(Modifier.fillMaxWidth(pct).height(6.dp).clip(RoundedCornerShape(3.dp)).background(FiniaColors.Accent))
                        }
                        Text(
                            "${(pct * 100).toInt()}% usado", style = HelperStyle, color = FiniaColors.TextSecondary,
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp), textAlign = TextAlign.End,
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
            }

            // Footer: reason + actions
            Box(Modifier.fillMaxWidth().height(1.dp).background(FiniaColors.BorderSubtle))
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
                if (missingHint != null) {
                    Text(
                        missingHint, style = HelperStyle,
                        color = if (nombreRepetido || usadoOverCapacidad) FiniaColors.Danger else FiniaColors.TextSecondary,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, FiniaColors.BorderSubtle, RoundedCornerShape(14.dp))
                            .clickable(onClick = vm::closeNewAccountSheet),
                        contentAlignment = Alignment.Center,
                    ) { Text("Cancelar", style = FiniaText.ButtonSmall, color = FiniaColors.TextPrimary) }
                    Button(
                        onClick = vm::addNewAccount,
                        enabled = !disabled,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FiniaColors.Accent,
                            disabledContainerColor = FiniaColors.SurfaceNeutral,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.4f).height(48.dp),
                        contentPadding = PaddingValues(horizontal = 18.dp),
                    ) {
                        Text("Crear cuenta", style = FiniaText.ButtonSmall, color = if (disabled) FiniaColors.TextSecondary else Color.White)
                    }
                }
            }
        }
    }
}

private fun namePlaceholder(tipo: AccountType): String = when (tipo) {
    AccountType.CASH -> "Ej. Cartera"
    AccountType.SAVINGS -> "Ej. Ahorro BBVA"
    AccountType.DEBIT -> "Ej. Débito Nu"
    AccountType.CREDIT -> "Ej. Crédito Banamex"
}

@Composable
private fun SectionLabel(text: String, top: androidx.compose.ui.unit.Dp = 0.dp) {
    Text(text, style = LabelStyle, color = FiniaColors.TextPrimary, modifier = Modifier.padding(top = top, bottom = 8.dp))
}

/** Live preview of the account using the chosen color, icon, type and amount. */
@Composable
private fun AccountPreview(state: FiniaUiState, isCredit: Boolean, isCardType: Boolean) {
    val amount = if (isCredit) maxOf(0.0, num(state.newAccountCapacidad) - num(state.newAccountUsado)) else num(state.newAccountSaldo)
    val name = state.newAccountName.trim().ifEmpty { "Mi cuenta" }
    val onColor = Color.White
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(state.newAccountColor)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(onColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) { Text(state.newAccountEmoji, fontSize = 18.sp) }
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(
                    name, color = onColor, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(state.newAccountTipo.label, color = onColor.copy(alpha = 0.8f), fontSize = 12.sp)
            }
            if (isCardType) {
                when (state.newAccountNetwork) {
                    CardNetwork.VISA -> VisaMark(color = onColor)
                    CardNetwork.MASTERCARD -> MastercardMark(size = 16.dp)
                    CardNetwork.OTHER -> Text("AMEX", color = onColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text(
            if (isCredit) "Disponible" else "Saldo",
            color = onColor.copy(alpha = 0.8f), fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp),
        )
        Text(fmt(amount), color = onColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TypeTile(tp: AccountType, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) FiniaColors.AccentSoft else FiniaColors.SurfaceNeutral)
            .border(1.5.dp, if (selected) FiniaColors.Accent else Color.Transparent, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(defaultEmojiFor(tp), fontSize = 16.sp)
        Text(
            tp.label, style = FiniaText.Chip.copy(fontSize = 13.sp),
            color = if (selected) FiniaColors.Accent else FiniaColors.TextPrimary,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun NetworkOption(modifier: Modifier, selected: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) FiniaColors.AccentSoft else FiniaColors.SurfaceNeutral)
            .border(1.5.dp, if (selected) FiniaColors.Accent else Color.Transparent, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun FiniaTextInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    modifier: Modifier = Modifier,
    borderColor: Color = FiniaColors.BorderSubtle,
    prefix: String? = null,
    suffix: String? = null,
) {
    val style = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = FiniaColors.TextPrimary)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        textStyle = style,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
        decorationBox = { inner ->
            Row(
                Modifier
                    .height(48.dp)
                    .background(Color.White, RoundedCornerShape(14.dp))
                    .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (prefix != null) {
                    Text(prefix, style = style, color = FiniaColors.TextSecondary, modifier = Modifier.padding(end = 6.dp))
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(placeholder, style = style, color = FiniaColors.TextSecondary)
                    inner()
                }
                if (suffix != null) {
                    Text(suffix, style = HelperStyle, color = FiniaColors.TextSecondary, modifier = Modifier.padding(start = 6.dp))
                }
            }
        },
        modifier = modifier.fillMaxWidth(),
    )
}
