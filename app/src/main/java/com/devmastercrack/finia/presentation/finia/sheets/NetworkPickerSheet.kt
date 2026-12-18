package com.devmastercrack.finia.presentation.finia.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devmastercrack.finia.core.theme.FiniaColors
import com.devmastercrack.finia.core.theme.FiniaText
import com.devmastercrack.finia.presentation.finia.components.MastercardMark
import com.devmastercrack.finia.presentation.finia.components.SheetHandle
import com.devmastercrack.finia.presentation.finia.model.CardNetwork

/** Short name shown for each card network. */
fun CardNetwork.label(): String = when (this) {
    CardNetwork.VISA -> "Visa"
    CardNetwork.MASTERCARD -> "Mastercard"
    CardNetwork.AMEX -> "American Express"
    CardNetwork.CARNET -> "Carnet"
    CardNetwork.OTHER -> "Otra"
}

/**
 * Round badge for a card network, same size and shape as the bank badges. No real
 * brand assets are bundled: brand color plus a simple wordmark or mark.
 */
@Composable
fun NetworkBadge(network: CardNetwork, size: Dp = 40.dp) {
    val bg = when (network) {
        CardNetwork.VISA -> Color(0xFF1A1F71)
        CardNetwork.MASTERCARD -> Color(0xFF1C1C1C)
        CardNetwork.AMEX -> Color(0xFF006FCF)
        CardNetwork.CARNET -> Color(0xFFE30613)
        CardNetwork.OTHER -> FiniaColors.AccentSoft
    }
    Box(Modifier.size(size).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        val s = size.value
        when (network) {
            CardNetwork.VISA -> Text(
                "VISA",
                style = TextStyle(fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic, fontSize = (s * 0.27f).sp, letterSpacing = (-0.3).sp),
                color = Color.White,
                maxLines = 1,
            )
            // The two circles overlap by 40%: total width = 1.6 × circle size.
            CardNetwork.MASTERCARD -> MastercardMark(
                size = size * 0.34f,
                modifier = Modifier.padding(end = size * 0.34f * 0.6f),
            )
            CardNetwork.AMEX -> Text(
                "AMEX",
                style = TextStyle(fontWeight = FontWeight.Black, fontSize = (s * 0.24f).sp, letterSpacing = (-0.2).sp),
                color = Color.White,
                maxLines = 1,
            )
            CardNetwork.CARNET -> Text(
                "C",
                style = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = (s * 0.42f).sp),
                color = Color.White,
                maxLines = 1,
            )
            CardNetwork.OTHER -> Icon(
                Icons.Filled.CreditCard,
                contentDescription = null,
                tint = FiniaColors.Accent,
                modifier = Modifier.size(size * 0.55f),
            )
        }
    }
}

/** "Elige la red": same look as the bank picker, a short list of networks with their badge. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworkPickerSheet(selected: CardNetwork, onPick: (CardNetwork) -> Unit, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null,
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 12.dp)) {
            Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) { SheetHandle() }
            Text(
                "Elige la red",
                style = FiniaText.SheetTitle,
                color = FiniaColors.TextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 12.dp),
            )
            CardNetwork.entries.forEach { n ->
                NetworkRow(n, selected = n == selected) { onPick(n) }
            }
        }
    }
}

@Composable
private fun NetworkRow(network: CardNetwork, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .then(if (selected) Modifier.background(FiniaColors.AccentSoft.copy(alpha = 0.5f)) else Modifier)
            .padding(horizontal = 22.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.border(1.dp, Color(0x14000000), CircleShape)) { NetworkBadge(network) }
        Text(
            network.label(),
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
