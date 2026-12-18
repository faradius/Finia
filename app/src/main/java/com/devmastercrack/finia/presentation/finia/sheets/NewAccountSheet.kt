package com.devmastercrack.finia.presentation.finia.sheets

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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

/** Pink used across this sheet — it deliberately carries no green. */
val NewAccountPink = Color(0xFFD6457A)
private val PinkSoft = Color(0xFFFBE7EF)
private val PinkTrack = Color(0xFFF6DCE6)
private val RowBg = Color(0xFFF7F4F5)
private val ChipBorder = Color(0xFFE9E3E6)
private val HintColor = Color(0xFFB4B6B0)
private val HelpColor = Color(0xFF8A8D86)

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
 * The single "Nueva cuenta" sheet (pink, with Efectivo/Débito/Crédito tabs). Every entry
 * point — "Agregar cuenta", the empty state, the account picker and the first movement —
 * opens this one through [FiniaViewModel.openNewAccountSheet].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewAccountSheet(state: FiniaUiState, vm: FiniaViewModel, modifier: Modifier = Modifier) {
    val tipo = state.newAccountTipo
    val isCredit = tipo == AccountType.CREDIT
    val hasBank = tipo == AccountType.DEBIT || isCredit
    val limite = num(state.newAccountCapacidad)
    val usado = num(state.newAccountUsado)
    val usadoOver = isCredit && usado > limite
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
                SheetHandle(Modifier.padding(top = 4.dp))
                Text("Nueva cuenta", style = FiniaText.SheetTitle, color = FiniaColors.TextPrimary, modifier = Modifier.padding(top = 2.dp))

                TypeTabs(tipo, Modifier.padding(top = 14.dp)) { vm.setNewAccountTipo(it) }

                // Big amount: the limit for credit, today's balance otherwise.
                Text(
                    if (isCredit) "Límite de crédito" else "¿Cuánto tienes hoy?",
                    style = TextStyle(fontWeight = FontWeight.Medium, fontSize = 13.sp),
                    color = HelpColor,
                    modifier = Modifier.padding(top = 18.dp),
                )
                if (isCredit) {
                    BigAmount(state.newAccountCapacidad, { vm.onNewAccountCapacidadChange(cleanAmountInput(it)) }, 48.sp)
                } else {
                    BigAmount(state.newAccountSaldo, { vm.onNewAccountSaldoChange(cleanAmountInput(it)) }, 48.sp)
                }

                // Nickname, centered and large; optional because it falls back to the bank.
                NameField(
                    value = state.newAccountName,
                    onChange = vm::onNewAccountNameChange,
                    placeholder = if (hasBank && state.newAccountBanco.isNotBlank()) resolvedName else "Nombre de la cuenta",
                )
                Text(
                    when {
                        nombreRepetido -> "Ya tienes una cuenta con ese nombre."
                        hasBank -> "Opcional: si lo dejas vacío usamos el banco."
                        else -> "Opcional. Ej: Cartera, Alcancía."
                    },
                    style = TextStyle(fontSize = 12.5.sp),
                    color = if (nombreRepetido) FiniaColors.Danger else HelpColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 2.dp),
                )

                if (isCredit) {
                    UsedAmount(state.newAccountUsado, { vm.onNewAccountUsadoChange(cleanAmountInput(it)) }, usadoOver)
                    val progress = if (limite > 0) (usado / limite).toFloat().coerceIn(0f, 1f) else 0f
                    Box(
                        Modifier.fillMaxWidth().padding(top = 8.dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(PinkTrack),
                    ) {
                        Box(
                            Modifier.fillMaxWidth(progress).height(6.dp).clip(RoundedCornerShape(3.dp))
                                .background(if (usadoOver) FiniaColors.Danger else NewAccountPink),
                        )
                    }
                    Text(
                        if (usadoOver) "Lo usado no puede pasar del límite." else "Lo que ya debes en la tarjeta (opcional).",
                        style = TextStyle(fontSize = 12.5.sp),
                        color = if (usadoOver) FiniaColors.Danger else HelpColor,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }

                Spacer(Modifier.height(16.dp))
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (hasBank) {
                        BankRow(state.newAccountBanco, vm::onNewAccountBancoChange)
                        NetworkRow(state.newAccountNetwork, vm::setNewAccountNetwork)
                    }
                    ColorIconRow(state, vm)
                    if (isCredit) {
                        DayRow("✂️", "Día de corte", state.newAccountCorte, vm::onNewAccountCorteChange, "28")
                        DayRow("📅", "Día de pago", state.newAccountPago, vm::onNewAccountPagoChange, "15")
                        Text(
                            "Día del mes, del 1 al 31.",
                            style = TextStyle(fontSize = 12.5.sp),
                            color = HelpColor,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            // Guardar stays fixed at the bottom.
            Column(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (bancoFalta) {
                    Text(
                        "Elige el banco para poder guardar.",
                        style = TextStyle(fontSize = 12.5.sp),
                        color = HelpColor,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                Button(
                    onClick = vm::addNewAccount,
                    enabled = !disabled,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NewAccountPink,
                        disabledContainerColor = NewAccountPink.copy(alpha = 0.45f),
                        disabledContentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                ) {
                    Text("Guardar", style = FiniaText.Button.copy(fontSize = 16.sp), color = Color.White)
                }
            }
        }
    }
}

private fun networkLabel(n: CardNetwork) = when (n) {
    CardNetwork.VISA -> "Visa"
    CardNetwork.MASTERCARD -> "Mastercard"
    CardNetwork.OTHER -> "Amex"
}

@Composable
private fun TypeTabs(selected: AccountType, modifier: Modifier = Modifier, onSelect: (AccountType) -> Unit) {
    Row(
        modifier.widthIn(max = 320.dp).fillMaxWidth().background(FiniaColors.SurfaceNeutral2, RoundedCornerShape(22.dp)).padding(4.dp),
    ) {
        SheetTabs.forEach { (tp, label) ->
            val sel = tp == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (sel) Color.White else Color.Transparent)
                    .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onSelect(tp) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = FiniaText.ChipMedium.copy(fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium),
                    color = if (sel) NewAccountPink else FiniaColors.TextSecondary,
                )
            }
        }
    }
}

/** Large centered amount, pink like the references ("$0" placeholder). */
@Composable
private fun BigAmount(value: String, onChange: (String) -> Unit, size: androidx.compose.ui.unit.TextUnit) {
    val style = TextStyle(fontWeight = FontWeight.Black, fontSize = size, color = NewAccountPink, textAlign = TextAlign.Center)
    BasicTextField(
        value = value,
        onValueChange = onChange,
        textStyle = style,
        singleLine = true,
        visualTransformation = CurrencyVisualTransformation,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (value.isEmpty()) Text("$0", style = style.copy(color = NewAccountPink.copy(alpha = 0.45f)))
                inner()
            }
        },
    )
}

@Composable
private fun NameField(value: String, onChange: (String) -> Unit, placeholder: String) {
    val style = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 26.sp, color = FiniaColors.TextPrimary, textAlign = TextAlign.Center)
    BasicTextField(
        value = value,
        onValueChange = onChange,
        textStyle = style,
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        decorationBox = { inner ->
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (value.isEmpty()) Text(placeholder, style = style.copy(color = HintColor), maxLines = 1)
                inner()
            }
        },
    )
}

/** "$0 usado" line under the name, credit only. */
@Composable
private fun UsedAmount(value: String, onChange: (String) -> Unit, isError: Boolean) {
    val color = if (isError) FiniaColors.Danger else NewAccountPink
    val style = TextStyle(fontWeight = FontWeight.Black, fontSize = 28.sp, color = color)
    Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.Bottom) {
        BasicTextField(
            value = value,
            onValueChange = onChange,
            textStyle = style,
            singleLine = true,
            visualTransformation = CurrencyVisualTransformation,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            modifier = Modifier.widthIn(min = 40.dp, max = 220.dp),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) Text("$0", style = style)
                    inner()
                }
            },
        )
        Text(
            "usado",
            style = TextStyle(fontWeight = FontWeight.Medium, fontSize = 15.sp),
            color = HelpColor,
            modifier = Modifier.padding(start = 8.dp, bottom = 5.dp),
        )
    }
}

/** Rounded gray row with an icon bubble, label and trailing content (the references' rows). */
@Composable
private fun SheetRow(
    icon: String,
    label: String,
    onClick: (() -> Unit)? = null,
    chevron: Boolean = onClick != null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(RowBg)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
            Text(icon, fontSize = 17.sp)
        }
        Text(
            label,
            style = TextStyle(fontWeight = FontWeight.Medium, fontSize = 16.sp),
            color = FiniaColors.TextPrimary,
            modifier = Modifier.padding(start = 12.dp),
        )
        Spacer(Modifier.weight(1f))
        trailing()
        if (chevron) {
            Text("›", fontSize = 20.sp, color = HelpColor, modifier = Modifier.padding(start = 8.dp, end = 4.dp))
        }
    }
}

@Composable
private fun RowValue(text: String) {
    Text(
        text,
        style = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
        color = NewAccountPink,
        maxLines = 1,
        modifier = Modifier.widthIn(max = 170.dp),
    )
}

@Composable
private fun BankRow(banco: String, onChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    // Free text when the bank isn't in the list (or the user chose "Otro banco").
    var custom by rememberSaveable { mutableStateOf(banco.isNotBlank() && banco !in SheetBanks) }

    if (custom) {
        SheetRow("🏦", "Banco", chevron = false) {
            InlineInput(
                value = banco,
                onChange = onChange,
                placeholder = "Escríbelo",
                keyboardType = KeyboardType.Text,
                width = 140.dp,
            )
            Text(
                "Lista",
                style = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                color = NewAccountPink,
                modifier = Modifier.padding(start = 6.dp).clip(RoundedCornerShape(8.dp)).clickable {
                    custom = false
                    onChange("")
                    expanded = true
                }.padding(6.dp),
            )
        }
        return
    }

    Box {
        SheetRow("🏦", "Banco", onClick = { expanded = true }) {
            if (banco.isBlank()) {
                Text("Elegir", style = TextStyle(fontWeight = FontWeight.Medium, fontSize = 15.sp), color = HintColor)
            } else {
                RowValue(banco)
            }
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
                            style = TextStyle(fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, fontSize = 16.sp),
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

/** Card network as chips right inside the row: Visa · Mastercard · Amex. */
@Composable
private fun NetworkRow(selected: CardNetwork, onSelect: (CardNetwork) -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(RowBg).padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                Text("💳", fontSize = 17.sp)
            }
            Text(
                "Red de la tarjeta",
                style = TextStyle(fontWeight = FontWeight.Medium, fontSize = 16.sp),
                color = FiniaColors.TextPrimary,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CardNetwork.entries.forEach { n ->
                val sel = n == selected
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (sel) PinkSoft else Color.White)
                        .border(if (sel) 1.5.dp else 1.dp, if (sel) NewAccountPink else ChipBorder, RoundedCornerShape(14.dp))
                        .clickable { onSelect(n) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        networkLabel(n),
                        style = TextStyle(fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, fontSize = 14.sp),
                        color = if (sel) NewAccountPink else FiniaColors.TextPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorIconRow(state: FiniaUiState, vm: FiniaViewModel) {
    val open = state.newAccountEmojiPickerOpen
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(RowBg)) {
        SheetRow("🎨", "Color e ícono", onClick = vm::toggleNewAccountEmojiPicker, chevron = !open) {
            Box(
                Modifier.size(30.dp).clip(CircleShape).background(state.newAccountColor),
                contentAlignment = Alignment.Center,
            ) { Text(state.newAccountEmoji, fontSize = 15.sp) }
            if (open) {
                Text(
                    "Listo",
                    style = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                    color = NewAccountPink,
                    modifier = Modifier.padding(start = 10.dp, end = 4.dp),
                )
            }
        }
        AnimatedVisibility(open) {
            Column(
                Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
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
    }
}

@Composable
private fun DayRow(icon: String, label: String, value: String, onChange: (String) -> Unit, placeholder: String) {
    SheetRow(icon, label, chevron = false) {
        InlineInput(value, onChange, "Ej: $placeholder", KeyboardType.Number, width = 76.dp, center = true)
    }
}

/** Small white input that sits on the right side of a row. */
@Composable
private fun InlineInput(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    width: androidx.compose.ui.unit.Dp,
    center: Boolean = false,
) {
    val style = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        color = NewAccountPink,
        textAlign = if (center) TextAlign.Center else TextAlign.Start,
    )
    BasicTextField(
        value = value,
        onValueChange = onChange,
        textStyle = style,
        singleLine = true,
        visualTransformation = VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            capitalization = if (keyboardType == KeyboardType.Text) KeyboardCapitalization.Words else KeyboardCapitalization.None,
            imeAction = ImeAction.Next,
        ),
        modifier = Modifier.width(width),
        decorationBox = { inner ->
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White).padding(horizontal = 10.dp, vertical = 9.dp),
                contentAlignment = if (center) Alignment.Center else Alignment.CenterStart,
            ) {
                if (value.isEmpty()) Text(placeholder, style = style.copy(color = HintColor, fontWeight = FontWeight.Medium))
                inner()
            }
        },
    )
}
