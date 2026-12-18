package com.devmastercrack.finia.presentation.finia.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devmastercrack.finia.core.theme.FiniaColors
import com.devmastercrack.finia.core.theme.FiniaText
import com.devmastercrack.finia.presentation.finia.components.SheetHandle
import java.text.Normalizer

/**
 * A Mexican bank shown in the picker. No logos are bundled (no license), so each bank
 * gets a circle in its brand color with a short monogram.
 */
data class MxBank(val name: String, val mark: String, val color: Color, val ink: Color = Color.White)

/** Banks and fintechs available in Mexico, most common first. */
val MexicanBanks = listOf(
    MxBank("BBVA", "BBVA", Color(0xFF004481)),
    MxBank("Santander", "S", Color(0xFFEC0000)),
    MxBank("Banorte", "B", Color(0xFFEB0029)),
    MxBank("Banamex", "B", Color(0xFF00529B)),
    MxBank("HSBC", "H", Color(0xFFDB0011)),
    MxBank("Scotiabank", "S", Color(0xFFEC111A)),
    MxBank("Nu", "Nu", Color(0xFF820AD1)),
    MxBank("Mercado Pago", "MP", Color(0xFF00B1EA)),
    MxBank("Inbursa", "I", Color(0xFF003B71)),
    MxBank("Banco Azteca", "A", Color(0xFF00A650)),
    MxBank("BanCoppel", "C", Color(0xFFFFD100), ink = Color(0xFF00387B)),
    MxBank("Hey Banco", "Hey", Color(0xFF111111)),
    MxBank("Klar", "K", Color(0xFF1F1F1F)),
    MxBank("Stori", "S", Color(0xFF00B5AD)),
    MxBank("Ualá", "U", Color(0xFF3E6BFF)),
    MxBank("Spin by OXXO", "S", Color(0xFFE30613)),
    MxBank("Rappi Card", "R", Color(0xFFFF441F)),
    MxBank("American Express", "AX", Color(0xFF006FCF)),
    MxBank("Liverpool", "L", Color(0xFFE10098)),
    MxBank("Afirme", "A", Color(0xFF00843D)),
    MxBank("Banregio", "R", Color(0xFFFF6B00)),
    MxBank("BanBajío", "B", Color(0xFF5B2C83)),
    MxBank("Plata", "P", Color(0xFF6B6B6B)),
)

fun mexicanBank(name: String): MxBank? = MexicanBanks.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }

private fun String.plain(): String =
    Normalizer.normalize(lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

/** Round brand badge with the bank's monogram. */
@Composable
fun BankBadge(bank: MxBank, size: Dp = 40.dp) {
    Box(
        Modifier.size(size).clip(CircleShape).background(bank.color),
        contentAlignment = Alignment.Center,
    ) {
        val fs = when (bank.mark.length) {
            1 -> size.value * 0.42f
            2 -> size.value * 0.34f
            3 -> size.value * 0.28f
            else -> size.value * 0.24f
        }
        Text(
            bank.mark,
            style = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = fs.sp, letterSpacing = (-0.3).sp),
            color = bank.ink,
            maxLines = 1,
        )
    }
}

/**
 * "Elige tu banco": a sheet with a search box and the list of Mexican banks, each with
 * its badge. "Otro" (always last) lets the user type the name, prefilled with the search.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BankPickerSheet(selected: String, onPick: (MxBank) -> Unit, onOther: (String) -> Unit, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val q = query.trim().plain()
    val shown = if (q.isEmpty()) MexicanBanks else MexicanBanks.filter { it.name.plain().contains(q) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null,
    ) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.9f).imePadding().navigationBarsPadding()) {
            Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) { SheetHandle() }
            Text(
                "Elige tu banco",
                style = FiniaText.SheetTitle,
                color = FiniaColors.TextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            )

            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = TextStyle(fontWeight = FontWeight.Medium, fontSize = 16.sp, color = FiniaColors.TextPrimary),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(top = 16.dp),
                decorationBox = { inner ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(FiniaColors.SurfaceNeutral)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Search, null, tint = Color(0xFF7C7F78), modifier = Modifier.padding(end = 10.dp).size(22.dp))
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) Text("Buscar banco", fontSize = 16.sp, color = Color(0xFF9A9C96))
                            inner()
                        }
                    }
                },
            )

            Row(
                Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("🇲🇽", fontSize = 18.sp)
                Text(
                    "México",
                    style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                    color = FiniaColors.TextPrimary,
                    modifier = Modifier.padding(start = 8.dp).weight(1f),
                )
                Text("${shown.size}", fontSize = 13.sp, color = Color(0xFF7C7F78))
            }

            LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                items(shown, key = { it.name }) { bank ->
                    val sel = bank.name.equals(selected.trim(), ignoreCase = true)
                    BankRow(
                        badge = { BankBadge(bank) },
                        name = bank.name,
                        selected = sel,
                        onClick = { onPick(bank) },
                    )
                }
                item(key = "otro") {
                    BankRow(
                        badge = {
                            Box(
                                Modifier.size(40.dp).clip(CircleShape).background(FiniaColors.AccentSoft),
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Filled.Add, null, tint = FiniaColors.Accent, modifier = Modifier.size(22.dp)) }
                        },
                        name = "Otro",
                        selected = false,
                        onClick = { onOther(query.trim()) },
                    )
                }
            }
        }
    }
}

@Composable
private fun BankRow(badge: @Composable () -> Unit, name: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .then(if (selected) Modifier.background(FiniaColors.AccentSoft.copy(alpha = 0.5f)) else Modifier)
            .padding(horizontal = 22.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.border(1.dp, Color(0x14000000), CircleShape)) { badge() }
        Text(
            name,
            style = TextStyle(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, fontSize = 16.sp),
            color = if (selected) FiniaColors.Accent else FiniaColors.TextPrimary,
            modifier = Modifier.weight(1f),
        )
        Icon(
            if (selected) Icons.Filled.Check else Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = if (selected) FiniaColors.Accent else Color(0xFF9A9C96),
            modifier = Modifier.size(22.dp),
        )
    }
}
