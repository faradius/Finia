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
import com.devmastercrack.finia.presentation.finia.model.accountCardBgFor
import com.devmastercrack.finia.presentation.finia.model.accountCardFgFor
import com.devmastercrack.finia.presentation.finia.model.NoColorCardBorder
import com.devmastercrack.finia.presentation.finia.model.NoColorCardSheen
import androidx.compose.ui.graphics.luminance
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

/** Finia's green (tabs, amount, buttons, chips) — the accent of this whole sheet on every tab. */
private val SheetGreen = FiniaColors.Accent
private val GreenSoft = FiniaColors.AccentSoft
/** Same accent for sheets opened from this one (e.g. the bank and network pickers). */
internal val SheetAccent = FiniaColors.Accent
internal val SheetAccentSoft = FiniaColors.AccentSoft
private val FieldBorder = FiniaColors.BorderSubtle
private val HintColor = Color(0xFF9A9C96)
private val HelpColor = Color(0xFF7C7F78)

/**
 * Card colors guided by real cards in Mexico (brand tones, plus the classic gold, platinum and black
 * cards). Colors that match a bank in [MexicanBanks] use that bank's exact color, so picking the
 * bank and its suggested color stays consistent. "Sin color" (neutral card) always goes first.
 */
private val MxCardSwatches = listOf(
    Color(0xFF004481) to "Azul marino, tipo BBVA",
    Color(0xFF006FCF) to "Azul, tipo American Express",
    Color(0xFF00B1EA) to "Celeste, tipo Mercado Pago",
    Color(0xFF00B5AD) to "Turquesa, tipo Stori",
    FiniaColors.Accent to "Verde Finia",
    Color(0xFF00A650) to "Verde, tipo Banco Azteca",
    Color(0xFF820AD1) to "Morado, tipo Nu",
    Color(0xFFEC0000) to "Rojo, tipo Santander",
    Color(0xFFB0002A) to "Rojo carmín, tipo Banorte",
    Color(0xFFFF441F) to "Naranja, tipo Rappi",
    Color(0xFFFFD100) to "Amarillo, tipo BanCoppel",
    Color(0xFFC9A646) to "Oro",
    Color(0xFFC4C8CE) to "Platino",
    Color(0xFF6B6B6B) to "Gris plata, tipo HSBC o Plata",
    Color(0xFF111111) to "Negro, tipo Hey Banco o Klar",
)

/**
 * Swatches for the "Ícono y color" sheet: "Sin color" first, then the picked bank's color as the
 * first suggestion (moved up if it's already in the palette), then the rest of the palette.
 */
internal fun cardSwatchesFor(bankName: String?): List<Pair<Color, String>> {
    val bank = bankName?.takeIf { it.isNotBlank() }?.let(::mexicanBank)
    val suggested = bank?.let { b -> b.color to "Color de ${b.name}" }
    val rest = MxCardSwatches.filter { it.first != suggested?.first }
    return listOf(Color.Transparent to "Sin color") + listOfNotNull(suggested) + rest
}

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
                    ColorIconPicker(state, vm)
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

private val SmallLabel = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.5.sp, lineHeight = 14.sp)
private val FieldText = TextStyle(fontWeight = FontWeight.Medium, fontSize = 16.sp, color = FiniaColors.TextPrimary)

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
 * Row with the chosen network's badge and name ("Visa" by default); tapping it opens
 * the "Elige la red" sheet, styled like the bank picker.
 */
@Composable
private fun NetworkPicker(selected: CardNetwork, onSelect: (CardNetwork) -> Unit) {
    var open by remember { mutableStateOf(false) }
    if (open) {
        NetworkPickerSheet(
            selected = selected,
            onPick = {
                open = false
                onSelect(it)
            },
            onDismiss = { open = false },
        )
    }
    FieldShell(focused = open, onClick = { open = true }) {
        Box(Modifier.padding(end = 12.dp)) { NetworkBadge(selected, size = 28.dp) }
        LabeledContent("Red", filled = true, focused = false) {
            Text(selected.label(), style = FieldText, color = FiniaColors.TextPrimary)
        }
        RowArrow(open = open)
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
 * The account's icon on a swatch of its card color ("Sin color" = neutral card), same height
 * as the name field beside it. Tapping it opens (or closes) the icon and card color picker.
 */
@Composable
private fun IconCircle(emoji: String, color: Color, open: Boolean, onClick: () -> Unit) {
    val animatedColor by animateColorAsState(accountCardBgFor(color), tween(350), label = "cardColor")
    val lightCard = accountCardFgFor(color).luminance() < 0.5f
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier
            .size(54.dp)
            .clip(shape)
            .background(animatedColor)
            .then(if (color == Color.Transparent) Modifier.background(NoColorCardSheen) else Modifier)
            .border(
                if (open) 3.dp else 1.dp,
                when {
                    open -> GreenSoft
                    color == Color.Transparent -> NoColorCardBorder
                    lightCard -> FiniaColors.BorderSubtle
                    else -> Color.Transparent
                },
                shape,
            )
            .clickable(onClickLabel = "Cambiar ícono y color de la tarjeta", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(emoji, fontSize = 24.sp)
    }
}

@Composable
private fun ColorIconPicker(state: FiniaUiState, vm: FiniaViewModel) {
    IconColorPickerSheet(
        emoji = state.newAccountEmoji,
        color = state.newAccountColor,
        icons = NewAccountEmojiOptions,
        colors = cardSwatchesFor(if (state.newAccountTipo == AccountType.CASH) null else state.newAccountBanco).let { swatches ->
            // Keep an already picked color visible even if it's not in the palette (e.g. another bank's).
            val picked = state.newAccountColor
            if (swatches.any { it.first == picked }) swatches else swatches.take(1) + (picked to "Color elegido") + swatches.drop(1)
        },
        onPickEmoji = vm::setNewAccountEmoji,
        onPickColor = vm::setNewAccountColor,
        onDismiss = vm::toggleNewAccountEmojiPicker,
    )
}
