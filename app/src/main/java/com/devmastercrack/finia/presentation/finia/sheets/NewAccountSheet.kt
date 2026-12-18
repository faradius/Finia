package com.devmastercrack.finia.presentation.finia.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.focus.onFocusChanged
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

/** Pink used across this sheet — it deliberately carries no green. */
val NewAccountPink = Color(0xFFD6457A)
private val PinkSoft = Color(0xFFFBE7EF)
private val FieldBorder = Color(0xFFE9E3E6)
private val LabelColor = Color(0xFF3B3E38)
private val HintColor = Color(0xFF9A9C96)
private val HelpColor = Color(0xFF7C7F78)

/** Colors offered in "Color e ícono" (no green on this sheet). */
private val SheetSwatches = listOf(
    NewAccountPink, Color(0xFFE76F51), Color(0xFFF4A261), Color(0xFF2F6690),
    Color(0xFF7B4FBF), Color(0xFF1A1C19),
)

/** Banks offered in the dropdown; "Otro banco" lets the user type any name. */
private val SheetBanks = listOf(
    "BBVA", "Santander", "Banorte", "Banamex", "HSBC", "Scotiabank", "Nu", "Mercado Pago",
    "Inbursa", "Banco Azteca", "BanCoppel", "Hey Banco", "Stori", "Klar",
)
private const val OtherBank = "Otro banco…"

private val SheetTabs = listOf(AccountType.CASH to "Efectivo", AccountType.DEBIT to "Débito", AccountType.CREDIT to "Crédito")

private fun typeLabel(t: AccountType) = when (t) {
    AccountType.CREDIT -> "Tarjeta de crédito"
    AccountType.DEBIT -> "Débito"
    else -> "Efectivo"
}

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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
                    .padding(horizontal = 22.dp),
            ) {
                Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) { SheetHandle() }
                Text(
                    "Nueva cuenta",
                    style = FiniaText.SheetTitle,
                    color = FiniaColors.TextPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                )

                TypeTabs(tipo, Modifier.padding(top = 16.dp)) { vm.setNewAccountTipo(it) }

                // Type card: carries the chosen color and icon, tap to change them.
                TypeCard(
                    emoji = state.newAccountEmoji,
                    color = state.newAccountColor,
                    title = typeLabel(tipo),
                    open = state.newAccountEmojiPickerOpen,
                    onClick = vm::toggleNewAccountEmojiPicker,
                    modifier = Modifier.padding(top = 18.dp),
                )
                if (state.newAccountEmojiPickerOpen) {
                    ColorIconPicker(state, vm, Modifier.padding(top = 10.dp))
                }

                if (hasBank) {
                    FieldLabel("Banco")
                    BankDropdown(state.newAccountBanco, vm::onNewAccountBancoChange)
                }

                FieldLabel(if (hasBank) "Apodo (opcional)" else "Nombre (opcional)")
                TextBox(
                    value = state.newAccountName,
                    onChange = vm::onNewAccountNameChange,
                    placeholder = when (tipo) {
                        AccountType.CREDIT -> "Ej: Oro, Platino"
                        AccountType.DEBIT -> "Ej: Nómina, Ahorro"
                        else -> "Ej: Cartera, Alcancía"
                    },
                    capitalization = KeyboardCapitalization.Sentences,
                    isError = nombreRepetido,
                )
                if (nombreRepetido) {
                    HelpText("Ya tienes una cuenta con ese nombre. Ponle otro apodo.", FiniaColors.Danger)
                }

                if (hasBank) {
                    FieldLabel("Red de la tarjeta")
                    NetworkPicker(state.newAccountNetwork, vm::setNewAccountNetwork)
                }

                if (isCredit) {
                    FieldLabel("Cupo / Límite")
                    AmountBox(state.newAccountCapacidad, { vm.onNewAccountCapacidadChange(cleanAmountInput(it)) })
                    HelpText("Lo máximo que te presta el banco.")

                    FieldLabel("Deuda actual (opcional)")
                    AmountBox(state.newAccountUsado, { vm.onNewAccountUsadoChange(cleanAmountInput(it)) }, isError = usadoOver)
                    if (usadoOver) {
                        HelpText("No puede ser mayor que el cupo.", FiniaColors.Danger)
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f)) {
                            FieldLabel("Día de corte")
                            TextBox(state.newAccountCorte, vm::onNewAccountCorteChange, "Ej: 28", keyboardType = KeyboardType.Number)
                            HelpText("Cierra tu estado de cuenta.")
                        }
                        Column(Modifier.weight(1f)) {
                            FieldLabel("Día de pago")
                            TextBox(state.newAccountPago, vm::onNewAccountPagoChange, "Ej: 15", keyboardType = KeyboardType.Number)
                            HelpText("Pagas sin intereses.")
                        }
                    }
                } else {
                    FieldLabel(if (hasBank) "¿Cuánto tienes hoy? (opcional)" else "Saldo inicial (opcional)")
                    AmountBox(state.newAccountSaldo, { vm.onNewAccountSaldoChange(cleanAmountInput(it)) })
                }
                Spacer(Modifier.height(8.dp))
            }

            // Cancelar / Guardar stay fixed at the bottom.
            Row(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 12.dp, end = 22.dp, top = 12.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    onClick = vm::closeNewAccountSheet,
                    modifier = Modifier.weight(0.8f).height(54.dp),
                ) {
                    Text("Cancelar", style = FiniaText.Button.copy(fontSize = 15.sp), color = FiniaColors.TextPrimary)
                }
                Button(
                    onClick = vm::addNewAccount,
                    enabled = !disabled,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NewAccountPink,
                        disabledContainerColor = NewAccountPink.copy(alpha = 0.4f),
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1.4f).height(54.dp),
                ) {
                    Text("Guardar", style = FiniaText.Button.copy(fontSize = 15.sp), color = Color.White)
                }
            }
        }
    }
}

private val FieldText = TextStyle(fontWeight = FontWeight.Medium, fontSize = 16.sp, color = FiniaColors.TextPrimary)

private fun networkLabel(n: CardNetwork) = when (n) {
    CardNetwork.VISA -> "Visa"
    CardNetwork.MASTERCARD -> "Mastercard"
    CardNetwork.OTHER -> "Amex"
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text,
        style = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
        color = LabelColor,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
    )
}

@Composable
private fun HelpText(text: String, color: Color = HelpColor) {
    Text(text, style = TextStyle(fontSize = 12.5.sp), color = color, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
}

/** Rounded, outlined box shared by every field so they all look the same. */
@Composable
private fun FieldShell(
    modifier: Modifier = Modifier,
    focused: Boolean = false,
    isError: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val borderColor = when {
        isError -> FiniaColors.Danger
        focused -> NewAccountPink
        else -> FieldBorder
    }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(if (focused || isError) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun TextBox(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.Words,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
) {
    var focused by remember { mutableStateOf(false) }
    BasicTextField(
        value = value,
        onValueChange = onChange,
        textStyle = FieldText,
        singleLine = true,
        visualTransformation = visualTransformation,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            capitalization = if (keyboardType == KeyboardType.Text) capitalization else KeyboardCapitalization.None,
            imeAction = ImeAction.Next,
        ),
        modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
        decorationBox = { inner ->
            FieldShell(focused = focused, isError = isError) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(placeholder, style = FieldText, color = HintColor)
                    inner()
                }
                if (trailing != null) trailing()
            }
        },
    )
}

@Composable
private fun AmountBox(value: String, onChange: (String) -> Unit, isError: Boolean = false) {
    TextBox(
        value = value,
        onChange = onChange,
        placeholder = "$0",
        keyboardType = KeyboardType.Decimal,
        isError = isError,
        visualTransformation = CurrencyVisualTransformation,
        trailing = { Text("MXN", style = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp), color = NewAccountPink) },
    )
}

@Composable
private fun BankDropdown(banco: String, onChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    // Free text when the bank isn't in the list (or the user chose "Otro banco").
    var custom by rememberSaveable { mutableStateOf(banco.isNotBlank() && banco !in SheetBanks) }

    if (custom) {
        TextBox(
            value = banco,
            onChange = onChange,
            placeholder = "Escribe el nombre del banco",
            trailing = {
                Text(
                    "Lista",
                    style = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                    color = NewAccountPink,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                        custom = false
                        onChange("")
                        expanded = true
                    }.padding(6.dp),
                )
            },
        )
        return
    }

    Box {
        FieldShell(focused = expanded, onClick = { expanded = true }) {
            Text(
                banco.ifBlank { "Selecciona tu banco" },
                style = FieldText,
                color = if (banco.isBlank()) HintColor else FiniaColors.TextPrimary,
                modifier = Modifier.weight(1f),
            )
            Icon(
                if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = NewAccountPink,
            )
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
                            style = FieldText.copy(fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium),
                            color = if (b == OtherBank || sel) NewAccountPink else FiniaColors.TextPrimary,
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

/**
 * Shows only the chosen network as a chip ("Visa" by default); tapping it opens the
 * chips to pick another one, and choosing closes them again.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NetworkPicker(selected: CardNetwork, onSelect: (CardNetwork) -> Unit) {
    var open by remember { mutableStateOf(false) }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (open) {
            CardNetwork.entries.forEach { n ->
                SelectChip(networkLabel(n), n == selected) {
                    onSelect(n)
                    open = false
                }
            }
        } else {
            SelectChip(networkLabel(selected), selected = true, trailingArrow = true) { open = true }
        }
    }
}

@Composable
private fun SelectChip(label: String, selected: Boolean, trailingArrow: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) PinkSoft else Color.White)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) NewAccountPink else FieldBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(start = 18.dp, end = if (trailingArrow) 10.dp else 18.dp, top = 11.dp, bottom = 11.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                style = TextStyle(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, fontSize = 15.sp),
                color = if (selected) NewAccountPink else FiniaColors.TextPrimary,
            )
            if (trailingArrow) {
                Icon(
                    Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Cambiar red",
                    tint = NewAccountPink,
                    modifier = Modifier.padding(start = 4.dp).size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun TypeTabs(selected: AccountType, modifier: Modifier = Modifier, onSelect: (AccountType) -> Unit) {
    Row(
        modifier.fillMaxWidth().background(FiniaColors.SurfaceNeutral2, RoundedCornerShape(16.dp)).padding(4.dp),
    ) {
        SheetTabs.forEach { (tp, label) ->
            val sel = tp == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (sel) Color.White else Color.Transparent)
                    .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onSelect(tp) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = FiniaText.ChipMedium.copy(fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium),
                    color = if (sel) NewAccountPink else FiniaColors.TextPrimary,
                )
            }
        }
    }
}

/** Card for the account type, tinted with the chosen color; tap to change color and icon. */
@Composable
private fun TypeCard(
    emoji: String,
    color: Color,
    title: String,
    open: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(color.copy(alpha = 0.09f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(color), contentAlignment = Alignment.Center) {
            Text(emoji, fontSize = 20.sp)
        }
        Text(
            title,
            style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp),
            color = FiniaColors.TextPrimary,
            modifier = Modifier.weight(1f),
        )
        Text(
            if (open) "Listo" else "Color e ícono",
            style = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
            color = NewAccountPink,
        )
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
