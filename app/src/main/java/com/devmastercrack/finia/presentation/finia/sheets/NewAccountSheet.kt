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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Payments
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.devmastercrack.finia.presentation.finia.model.newAccountAccentFor
import com.devmastercrack.finia.presentation.finia.model.newAccountAccentSoftFor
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

/**
 * Accent of this whole sheet (tabs, buttons, chips): follows the selected tab
 * (cash green, debit amber, credit indigo) and fades between them.
 */
private val LocalSheetAccent = staticCompositionLocalOf { FiniaColors.Accent to FiniaColors.AccentSoft }
private val SheetGreen: Color @Composable get() = LocalSheetAccent.current.first
private val GreenSoft: Color @Composable get() = LocalSheetAccent.current.second
/** Same accent for sheets opened from this one (e.g. the bank picker). */
internal val SheetAccent: Color @Composable get() = LocalSheetAccent.current.first
internal val SheetAccentSoft: Color @Composable get() = LocalSheetAccent.current.second
private val FieldBorder = FiniaColors.BorderSubtle
private val HintColor = Color(0xFF9A9C96)
private val HelpColor = Color(0xFF7C7F78)

/** Colors offered for the account's icon circle; the tab's accent is prepended (default). */
private val SheetSwatches = listOf(
    Color(0xFFE76F51), Color(0xFFF4A261), Color(0xFF2F6690),
    Color(0xFF7B4FBF), Color(0xFF1A1C19),
)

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
    val accent by animateColorAsState(newAccountAccentFor(tipo), tween(350), label = "sheetAccent")
    val accentSoft by animateColorAsState(newAccountAccentSoftFor(tipo), tween(350), label = "sheetAccentSoft")

    CompositionLocalProvider(LocalSheetAccent provides (accent to accentSoft)) {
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

                // Icon circle (tap = color and icon) with the account name right beside it.
                Row(
                    Modifier.fillMaxWidth().padding(top = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    IconCircle(
                        emoji = state.newAccountEmoji,
                        color = state.newAccountColor,
                        open = state.newAccountEmojiPickerOpen,
                        onClick = vm::toggleNewAccountEmojiPicker,
                    )
                    Column(Modifier.weight(1f)) {
                        TextBox(
                            value = state.newAccountName,
                            onChange = vm::onNewAccountNameChange,
                            label = "Nombre",
                            capitalization = KeyboardCapitalization.Sentences,
                            isError = nombreRepetido,
                        )
                    }
                }
                if (nombreRepetido) {
                    HelpText("Ese nombre ya existe.", FiniaColors.Danger)
                }
                if (state.newAccountEmojiPickerOpen) {
                    ColorIconPicker(state, vm, Modifier.padding(top = 10.dp))
                }

                if (hasBank) {
                    FieldGap()
                    BankDropdown(state.newAccountBanco, vm::onNewAccountBancoChange)
                }

                if (hasBank) {
                    FieldGap()
                    NetworkPicker(state.newAccountNetwork, vm::setNewAccountNetwork)
                }

                if (isCredit) {
                    FieldGap()
                    AmountBox("Límite de crédito", state.newAccountCapacidad, { vm.onNewAccountCapacidadChange(cleanAmountInput(it)) })

                    FieldGap()
                    AmountBox("Monto usado", state.newAccountUsado, { vm.onNewAccountUsadoChange(cleanAmountInput(it)) }, isError = usadoOver)
                    if (usadoOver) {
                        HelpText("Supera el límite.", FiniaColors.Danger)
                    }

                    FieldGap()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f)) {
                            TextBox(state.newAccountCorte, vm::onNewAccountCorteChange, "Corte", keyboardType = KeyboardType.Number, leadingIcon = Icons.Filled.Event)
                        }
                        Column(Modifier.weight(1f)) {
                            TextBox(state.newAccountPago, vm::onNewAccountPagoChange, "Pago", keyboardType = KeyboardType.Number, leadingIcon = Icons.Filled.Event)
                        }
                    }
                } else {
                    FieldGap()
                    AmountBox("Saldo", state.newAccountSaldo, { vm.onNewAccountSaldoChange(cleanAmountInput(it)) })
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
                        containerColor = SheetGreen,
                        disabledContainerColor = SheetGreen.copy(alpha = 0.4f),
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
}

private val SmallLabel = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.5.sp, lineHeight = 14.sp)
private val FieldText = TextStyle(fontWeight = FontWeight.Medium, fontSize = 16.sp, color = FiniaColors.TextPrimary)

private fun networkLabel(n: CardNetwork) = when (n) {
    CardNetwork.VISA -> "Visa"
    CardNetwork.MASTERCARD -> "Mastercard"
    CardNetwork.OTHER -> "Amex"
}

@Composable
private fun FieldGap() = Spacer(Modifier.height(12.dp))

/**
 * One text per field: the label sits inside as a placeholder while the field is
 * empty, and shrinks to a small caption above the value once there is one.
 */
@Composable
private fun RowScope.LabeledContent(label: String, filled: Boolean, focused: Boolean, value: @Composable () -> Unit) {
    Column(Modifier.weight(1f).padding(vertical = 7.dp), verticalArrangement = Arrangement.Center) {
        if (filled || focused) {
            Text(label, style = SmallLabel, color = if (focused) SheetGreen else HelpColor)
            value()
        } else {
            Box(contentAlignment = Alignment.CenterStart) {
                Text(label, style = FieldText, color = HintColor)
                value()
            }
        }
    }
}

@Composable
private fun HelpText(text: String, color: Color = HelpColor) {
    Text(text, style = TextStyle(fontSize = 12.5.sp), color = color, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
}

/**
 * Simple rounded row shared by every field (like the rows of "Nuevo movimiento"):
 * soft gray fill, optional icon on the left, border only when focused or wrong.
 */
@Composable
private fun FieldShell(
    modifier: Modifier = Modifier,
    focused: Boolean = false,
    isError: Boolean = false,
    leadingIcon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val borderColor = when {
        isError -> FiniaColors.Danger
        focused -> SheetGreen
        else -> Color.Transparent
    }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(FiniaColors.SurfaceNeutral)
            .border(1.5.dp, borderColor, RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(start = if (leadingIcon != null) 14.dp else 16.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                leadingIcon,
                contentDescription = null,
                tint = if (focused) SheetGreen else HelpColor,
                modifier = Modifier.padding(end = 12.dp).size(22.dp),
            )
        }
        content()
    }
}

@Composable
private fun RowArrow(open: Boolean = false) {
    Icon(
        if (open) Icons.Filled.KeyboardArrowDown else Icons.Filled.ChevronRight,
        contentDescription = null,
        tint = HintColor,
        modifier = Modifier.size(22.dp),
    )
}

@Composable
private fun TextBox(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.Words,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    leadingIcon: ImageVector? = null,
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
            FieldShell(focused = focused, isError = isError, leadingIcon = leadingIcon) {
                LabeledContent(label, filled = value.isNotEmpty(), focused = focused) { inner() }
                if (trailing != null) trailing()
            }
        },
    )
}

@Composable
private fun AmountBox(label: String, value: String, onChange: (String) -> Unit, isError: Boolean = false) {
    TextBox(
        value = value,
        onChange = onChange,
        label = label,
        keyboardType = KeyboardType.Decimal,
        isError = isError,
        visualTransformation = CurrencyVisualTransformation,
        leadingIcon = Icons.Filled.Payments,
        trailing = { Text("MXN", style = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp), color = SheetGreen) },
    )
}

@Composable
private fun BankDropdown(banco: String, onChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    // Free text when the bank isn't in the list (or the user chose "Otro").
    var custom by rememberSaveable { mutableStateOf(banco.isNotBlank() && mexicanBank(banco) == null) }

    if (expanded) {
        BankPickerSheet(
            selected = banco,
            onPick = {
                expanded = false
                custom = false
                onChange(it.name)
            },
            onOther = { typed ->
                expanded = false
                custom = true
                onChange(typed)
            },
            onDismiss = { expanded = false },
        )
    }

    if (custom) {
        TextBox(
            value = banco,
            onChange = onChange,
            label = "Banco",
            leadingIcon = Icons.Filled.AccountBalance,
            trailing = {
                Text(
                    "Lista",
                    style = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                    color = SheetGreen,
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

    val chosen = mexicanBank(banco)
    // The chosen bank's badge replaces the generic icon on the left.
    FieldShell(
        focused = expanded,
        leadingIcon = if (chosen == null) Icons.Filled.AccountBalance else null,
        onClick = { expanded = true },
    ) {
        if (chosen != null) {
            Box(Modifier.padding(end = 12.dp)) { BankBadge(chosen, size = 28.dp) }
        }
        LabeledContent("Banco", filled = banco.isNotBlank(), focused = false) {
            if (banco.isNotBlank()) Text(banco, style = FieldText, color = FiniaColors.TextPrimary)
        }
        RowArrow()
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
            FieldShell(leadingIcon = Icons.Filled.CreditCard, onClick = { open = true }) {
                LabeledContent("Red", filled = true, focused = false) {
                    Text(networkLabel(selected), style = FieldText, color = FiniaColors.TextPrimary)
                }
                RowArrow()
            }
        }
    }
}

@Composable
private fun SelectChip(label: String, selected: Boolean, trailingArrow: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) GreenSoft else Color.White)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) SheetGreen else FieldBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(start = 18.dp, end = if (trailingArrow) 10.dp else 18.dp, top = 11.dp, bottom = 11.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                style = TextStyle(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, fontSize = 15.sp),
                color = if (selected) SheetGreen else FiniaColors.TextPrimary,
            )
            if (trailingArrow) {
                Icon(
                    Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Cambiar red",
                    tint = SheetGreen,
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
                    color = if (sel) SheetGreen else FiniaColors.TextPrimary,
                )
            }
        }
    }
}

/**
 * Round icon in the account's color, same height as the name field beside it.
 * Tapping it opens (or closes) the color and icon picker.
 */
@Composable
private fun IconCircle(emoji: String, color: Color, open: Boolean, onClick: () -> Unit) {
    val animatedColor by animateColorAsState(color, tween(350), label = "iconColor")
    Box(
        Modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(animatedColor)
            .border(if (open) 3.dp else 0.dp, if (open) GreenSoft else Color.Transparent, CircleShape)
            .clickable(onClickLabel = "Cambiar color e ícono", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(emoji, fontSize = 24.sp)
    }
}

@Composable
private fun ColorIconPicker(state: FiniaUiState, vm: FiniaViewModel, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(FiniaColors.SurfaceNeutral).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            (listOf(newAccountAccentFor(state.newAccountTipo)) + SheetSwatches).forEach { c ->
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
