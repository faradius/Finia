package com.devmastercrack.finia.presentation.finia.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devmastercrack.finia.core.theme.FiniaColors
import com.devmastercrack.finia.core.theme.FiniaText
import com.devmastercrack.finia.presentation.finia.FiniaUiState
import com.devmastercrack.finia.presentation.finia.FiniaViewModel
import com.devmastercrack.finia.presentation.finia.components.SheetHandle
import com.devmastercrack.finia.presentation.finia.model.AccountType
import com.devmastercrack.finia.presentation.finia.model.CardNetwork
import com.devmastercrack.finia.presentation.finia.model.NewAccountEmojiOptions
import com.devmastercrack.finia.presentation.finia.util.cleanAmountInput
import com.devmastercrack.finia.presentation.finia.util.num

/** Finia's green (buttons, FAB, tabs) — the accent of this whole sheet. */
private val SheetGreen = FiniaColors.Accent
private val GreenSoft = FiniaColors.AccentSoft
private val TabTextIdle = Color(0xFF5F6359)

/** Colors offered for the account's icon circle; Finia green comes first (default). */
private val SheetSwatches = listOf(
    SheetGreen, Color(0xFFE76F51), Color(0xFFF4A261), Color(0xFF2F6690),
    Color(0xFF7B4FBF), Color(0xFF1A1C19),
)

/** Banks offered in the dropdown; "Otro banco" lets the user type any name. */
private val SheetBanks = listOf(
    "BBVA", "Santander", "Banorte", "Banamex", "HSBC", "Scotiabank", "Nu", "Mercado Pago",
    "Inbursa", "Banco Azteca", "BanCoppel", "Hey Banco", "Stori", "Klar",
)
private const val OtherBank = "Otro banco…"

private val SheetTabs = listOf(AccountType.CASH to "Efectivo", AccountType.DEBIT to "Débito", AccountType.CREDIT to "Crédito")

/**
 * Name the new account will get: the nickname if there is one, otherwise the bank
 * (credit gets " Crédito" so it doesn't clash with the debit of the same bank),
 * and "Efectivo" for cash.
 */
fun FiniaUiState.newAccountResolvedName(): String {
    val apodo = newAccountName.trim()
    if (apodo.isNotEmpty()) return apodo
    val banco = newAccountBanco.trim()
    return when (newAccountTipo) {
        AccountType.CREDIT -> if (banco.isEmpty()) "" else "$banco Crédito"
        AccountType.DEBIT -> banco
        else -> "Efectivo"
    }
}

/**
 * "Nueva cuenta" laid out like "Nuevo movimiento": pill tabs, a big centered amount
 * (saldo, or límite for credit), the icon circle with the name beside it, simple
 * rounded rows for the rest and one big Guardar at the bottom.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewAccountSheet(state: FiniaUiState, vm: FiniaViewModel, modifier: Modifier = Modifier) {
    val tipo = state.newAccountTipo
    val isCredit = tipo == AccountType.CREDIT
    val hasBank = tipo == AccountType.DEBIT || isCredit
    val usadoOver = isCredit && num(state.newAccountUsado) > num(state.newAccountCapacidad)
    val resolvedName = state.newAccountResolvedName()
    // Movements pick their account by name, so two accounts can't share one.
    val nombreRepetido = resolvedName.isNotEmpty() &&
        state.accounts.any { it.nombre.equals(resolvedName, ignoreCase = true) }
    val bancoFalta = hasBank && state.newAccountBanco.isBlank()
    val disabled = resolvedName.isEmpty() || bancoFalta || nombreRepetido || usadoOver
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = vm::closeNewAccountSheet,
        sheetState = sheetState,
        modifier = modifier,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null,
    ) {
        Column(Modifier.fillMaxWidth().imePadding()) {
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.padding(top = 8.dp)) { SheetHandle() }
                Text(
                    "Nueva cuenta",
                    style = FiniaText.SheetTitle,
                    color = FiniaColors.TextPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )

                TypeTabs(tipo, Modifier.padding(top = 8.dp)) { vm.setNewAccountTipo(it) }

                // Big centered amount: límite for credit, saldo for the rest.
                if (isCredit) {
                    BigAmount(state.newAccountCapacidad) { vm.onNewAccountCapacidadChange(cleanAmountInput(it)) }
                    AmountCaption("Límite")
                } else {
                    BigAmount(state.newAccountSaldo) { vm.onNewAccountSaldoChange(cleanAmountInput(it)) }
                    AmountCaption("Saldo")
                }

                // Icon circle (tap = color and icon) with the account name right beside it.
                Row(
                    Modifier.fillMaxWidth().padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    IconCircle(
                        emoji = state.newAccountEmoji,
                        color = state.newAccountColor,
                        open = state.newAccountEmojiPickerOpen,
                        onClick = vm::toggleNewAccountEmojiPicker,
                    )
                    NameField(
                        value = state.newAccountName,
                        onChange = vm::onNewAccountNameChange,
                        placeholder = when (tipo) {
                            AccountType.CREDIT -> "Ej. Oro"
                            AccountType.DEBIT -> "Ej. Nómina"
                            else -> "Nombre"
                        },
                        isError = nombreRepetido,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (nombreRepetido) ErrorText("Ese nombre ya existe.")
                if (state.newAccountEmojiPickerOpen) {
                    ColorIconPicker(state, vm, Modifier.padding(top = 10.dp))
                }

                Column(
                    Modifier.fillMaxWidth().padding(top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (hasBank) {
                        BankRow(state.newAccountBanco, vm::onNewAccountBancoChange)
                        NetworkRow(state.newAccountNetwork, vm::setNewAccountNetwork)
                    }
                    if (isCredit) {
                        InputRow(
                            emoji = "💸",
                            label = "Deuda",
                            value = state.newAccountUsado,
                            onChange = { vm.onNewAccountUsadoChange(cleanAmountInput(it)) },
                            placeholder = "$0",
                            keyboardType = KeyboardType.Decimal,
                            currency = true,
                            isError = usadoOver,
                        )
                        if (usadoOver) ErrorText("Supera el límite.")
                        InputRow("✂️", "Corte", state.newAccountCorte, vm::onNewAccountCorteChange, "Día", KeyboardType.Number)
                        InputRow("📅", "Pago", state.newAccountPago, vm::onNewAccountPagoChange, "Día", KeyboardType.Number)
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            // One big Guardar fixed at the bottom (swipe down to cancel).
            Button(
                onClick = vm::addNewAccount,
                enabled = !disabled,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SheetGreen,
                    disabledContainerColor = SheetGreen.copy(alpha = 0.45f),
                ),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .height(54.dp),
            ) {
                Text("Guardar", style = FiniaText.Button.copy(fontSize = 15.sp), color = Color.White)
            }
        }
    }
}

private val RowText = FiniaText.RowTitleSemibold.copy(fontSize = 14.sp)
private val BigAmountStyle = TextStyle(fontWeight = FontWeight.Black, fontSize = 54.sp, textAlign = TextAlign.Center)
private val NameStyle = TextStyle(fontWeight = FontWeight.Black, fontSize = 24.sp)

private fun networkLabel(n: CardNetwork) = when (n) {
    CardNetwork.VISA -> "Visa"
    CardNetwork.MASTERCARD -> "Mastercard"
    CardNetwork.OTHER -> "Amex"
}

@Composable
private fun BigAmount(value: String, onChange: (String) -> Unit) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        textStyle = BigAmountStyle.copy(color = SheetGreen),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
        visualTransformation = CurrencyVisualTransformation,
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.Center) {
                if (value.isEmpty()) Text("$0", style = BigAmountStyle, color = SheetGreen.copy(alpha = 0.4f))
                inner()
            }
        },
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
    )
}

@Composable
private fun AmountCaption(text: String) {
    Text(text, style = FiniaText.RowTitleSemibold.copy(fontSize = 13.sp), color = FiniaColors.TextSecondary)
}

@Composable
private fun ErrorText(text: String) {
    Text(
        text,
        style = TextStyle(fontSize = 12.5.sp),
        color = FiniaColors.Danger,
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, start = 4.dp),
    )
}

@Composable
private fun NameField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    isError: Boolean,
    modifier: Modifier = Modifier,
) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        textStyle = NameStyle.copy(color = if (isError) FiniaColors.Danger else FiniaColors.TextPrimary),
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(placeholder, style = NameStyle, color = FiniaColors.TextSecondary)
                inner()
            }
        },
        modifier = modifier,
    )
}

/** Rounded neutral row like the ones in "Nuevo movimiento": white emoji circle on the left. */
@Composable
private fun SheetRow(
    emoji: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(FiniaColors.SurfaceNeutral)
            .then(if (isError) Modifier.border(1.dp, FiniaColors.Danger, RoundedCornerShape(16.dp)) else Modifier)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
            Text(emoji, fontSize = 16.sp)
        }
        content()
    }
}

@Composable
private fun RowArrow() {
    Icon(
        Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = FiniaColors.TextSecondary,
        modifier = Modifier.size(16.dp),
    )
}

/** Row whose value is typed right there (deuda, corte, pago). */
@Composable
private fun InputRow(
    emoji: String,
    label: String,
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    currency: Boolean = false,
    isError: Boolean = false,
) {
    SheetRow(emoji, isError = isError) {
        Text(label, style = RowText, color = FiniaColors.TextPrimary)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            textStyle = RowText.copy(color = if (isError) FiniaColors.Danger else SheetGreen, textAlign = TextAlign.End),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Next),
            visualTransformation = if (currency) CurrencyVisualTransformation else VisualTransformation.None,
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterEnd) {
                    if (value.isEmpty()) {
                        Text(placeholder, style = RowText.copy(textAlign = TextAlign.End), color = FiniaColors.TextSecondary)
                    }
                    inner()
                }
            },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun BankRow(banco: String, onChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    // Free text when the bank isn't in the list (or the user chose "Otro banco").
    var custom by rememberSaveable { mutableStateOf(banco.isNotBlank() && banco !in SheetBanks) }

    if (custom) {
        SheetRow("🏦") {
            BasicTextField(
                value = banco,
                onValueChange = onChange,
                textStyle = RowText.copy(color = FiniaColors.TextPrimary),
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (banco.isEmpty()) Text("Banco", style = RowText, color = FiniaColors.TextSecondary)
                        inner()
                    }
                },
                modifier = Modifier.weight(1f),
            )
            Text(
                "Lista",
                style = RowText.copy(fontSize = 13.sp),
                color = SheetGreen,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                    custom = false
                    onChange("")
                    expanded = true
                }.padding(4.dp),
            )
        }
        return
    }

    Box {
        SheetRow("🏦", onClick = { expanded = true }) {
            Text(
                banco.ifBlank { "Banco" },
                style = RowText,
                color = if (banco.isBlank()) FiniaColors.TextSecondary else FiniaColors.TextPrimary,
                modifier = Modifier.weight(1f),
            )
            RowArrow()
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.heightIn(max = 320.dp),
        ) {
            (SheetBanks + OtherBank).forEach { b ->
                val sel = b == banco
                DropdownMenuItem(
                    text = {
                        Text(
                            b,
                            style = RowText.copy(fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium),
                            color = if (b == OtherBank || sel) SheetGreen else FiniaColors.TextPrimary,
                        )
                    },
                    onClick = {
                        expanded = false
                        if (b == OtherBank) {
                            custom = true
                            onChange("")
                        } else {
                            onChange(b)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun NetworkRow(selected: CardNetwork, onSelect: (CardNetwork) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        SheetRow("💳", onClick = { expanded = true }) {
            Text(networkLabel(selected), style = RowText, color = FiniaColors.TextPrimary, modifier = Modifier.weight(1f))
            RowArrow()
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(16.dp),
        ) {
            CardNetwork.entries.forEach { n ->
                val sel = n == selected
                DropdownMenuItem(
                    text = {
                        Text(
                            networkLabel(n),
                            style = RowText.copy(fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium),
                            color = if (sel) SheetGreen else FiniaColors.TextPrimary,
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(n)
                    },
                )
            }
        }
    }
}

/** Pill tabs like Gasto/Ingreso/Transferir: neutral track, white pill on the chosen one. */
@Composable
private fun TypeTabs(selected: AccountType, modifier: Modifier = Modifier, onSelect: (AccountType) -> Unit) {
    Row(modifier.background(FiniaColors.SurfaceNeutral2, RoundedCornerShape(20.dp)).padding(3.dp)) {
        SheetTabs.forEach { (tp, label) ->
            val sel = tp == selected
            Box(
                Modifier
                    .clip(RoundedCornerShape(17.dp))
                    .background(if (sel) Color.White else Color.Transparent)
                    .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onSelect(tp) }
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = FiniaText.ChipMedium, color = if (sel) SheetGreen else TabTextIdle)
            }
        }
    }
}

/**
 * Round icon in the account's color, beside the name.
 * Tapping it opens (or closes) the color and icon picker.
 */
@Composable
private fun IconCircle(emoji: String, color: Color, open: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(color)
            .border(if (open) 3.dp else 0.dp, if (open) GreenSoft else Color.Transparent, CircleShape)
            .clickable(onClickLabel = "Cambiar color e ícono", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(emoji, fontSize = 22.sp)
    }
}

@Composable
private fun ColorIconPicker(state: FiniaUiState, vm: FiniaViewModel, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(FiniaColors.SurfaceNeutral).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            SheetSwatches.forEach { c ->
                val sel = c == state.newAccountColor
                Box(
                    Modifier.size(38.dp).clip(CircleShape)
                        .border(2.dp, if (sel) c else Color.Transparent, CircleShape)
                        .clickable { vm.setNewAccountColor(c) }
                        .padding(5.dp).clip(CircleShape).background(c),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            NewAccountEmojiOptions.forEach { e ->
                val sel = e == state.newAccountEmoji
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(10.dp))
                        .background(if (sel) state.newAccountColor.copy(alpha = 0.18f) else Color.White)
                        .clickable { vm.setNewAccountEmoji(e) },
                    contentAlignment = Alignment.Center,
                ) { Text(e, fontSize = 18.sp) }
            }
        }
    }
}
