package com.devmastercrack.finia.presentation.finia.sheets

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devmastercrack.finia.core.theme.FiniaColors
import com.devmastercrack.finia.core.theme.FiniaText
import com.devmastercrack.finia.presentation.finia.components.SheetHandle
import com.devmastercrack.finia.presentation.finia.model.accountCardBgFor
import com.devmastercrack.finia.presentation.finia.model.accountCardFgFor
import com.devmastercrack.finia.presentation.finia.model.NoColorCardBorder
import com.devmastercrack.finia.presentation.finia.model.NoColorCardSheen
import androidx.compose.ui.graphics.luminance

private const val IconsPerRow = 8
private const val ColorsPerRow = 9

/**
 * Mini account card painted with the picked card color ("Sin color" = neutral card),
 * with the icon in its corner — the same look the account gets in "Mis cuentas".
 */
@Composable
fun CardColorPreview(emoji: String, color: Color, modifier: Modifier = Modifier) {
    val bg by animateColorAsState(accountCardBgFor(color), tween(300), label = "previewCardBg")
    val fg by animateColorAsState(accountCardFgFor(color), tween(300), label = "previewCardFg")
    val light = fg.luminance() < 0.5f
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .size(width = 76.dp, height = 48.dp)
            .clip(shape)
            .background(bg)
            .then(if (color == Color.Transparent) Modifier.background(NoColorCardSheen) else Modifier)
            .border(
                1.dp,
                when {
                    color == Color.Transparent -> NoColorCardBorder
                    light -> FiniaColors.BorderSubtle
                    else -> Color.Transparent
                },
                shape,
            )
            .semantics { contentDescription = if (color == Color.Transparent) "Tarjeta sin color" else "Tarjeta con el color elegido" }
            .padding(7.dp),
    ) {
        // Name and balance hinted by two bars in the card's text color.
        Column(Modifier.align(Alignment.BottomStart), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(Modifier.size(width = 22.dp, height = 4.dp).clip(CircleShape).background(fg.copy(alpha = 0.55f)))
            Box(Modifier.size(width = 36.dp, height = 6.dp).clip(CircleShape).background(fg))
        }
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .size(22.dp)
                .clip(CircleShape)
                .background(if (light) Color.White else Color.White.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) { Text(emoji, fontSize = 12.sp) }
    }
}

/**
 * "Ícono y color": compact, content-height sheet — live card preview beside the title,
 * a dense icon grid and the card color swatches. Each pick applies right away; "Listo" closes it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconColorPickerSheet(
    emoji: String,
    color: Color,
    icons: List<String>,
    colors: List<Pair<Color, String>>,
    onPickEmoji: (String) -> Unit,
    onPickColor: (Color) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null,
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) { SheetHandle() }

                // Compact header: live preview next to the title instead of a big centered circle.
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CardColorPreview(emoji = emoji, color = color)
                    Text(
                        "Ícono y color",
                        style = FiniaText.SheetTitle,
                        color = FiniaColors.TextPrimary,
                        modifier = Modifier.padding(start = 12.dp),
                    )
                }

                Column(Modifier.fillMaxWidth().padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    icons.chunked(IconsPerRow).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { e ->
                                val sel = e == emoji
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (sel) SheetAccentSoft else FiniaColors.SurfaceNeutral)
                                        .border(2.dp, if (sel) SheetAccent else Color.Transparent, RoundedCornerShape(12.dp))
                                        .clickable(onClickLabel = "Elegir ícono") { onPickEmoji(e) },
                                    contentAlignment = Alignment.Center,
                                ) { Text(e, fontSize = 20.sp) }
                            }
                            // Keep cells the same size on an incomplete last row.
                            repeat(IconsPerRow - row.size) { Box(Modifier.weight(1f)) }
                        }
                    }
                }

                // Icons and colors are told apart by a subtle hairline, not by repeated labels.
                HorizontalDivider(
                    Modifier.padding(top = 14.dp),
                    thickness = 1.dp,
                    color = FiniaColors.BorderSubtle2,
                )
                // "Sin color", the bank suggestion and the Mexican card palette in two compact rows.
                Column(Modifier.fillMaxWidth().padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    colors.chunked(ColorsPerRow).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            row.forEach { (c, name) ->
                                val sel = c == color
                                val noColor = c == Color.Transparent
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    Box(
                                        Modifier
                                            .size(32.dp)
                                            .aspectRatio(1f)
                                            .clip(CircleShape)
                                            .background(c)
                                            .then(
                                                if (noColor) Modifier
                                                    .border(1.5.dp, if (sel) FiniaColors.TextMuted else FiniaColors.BorderDisabled, CircleShape)
                                                    .drawBehind {
                                                        if (!sel) drawLine(
                                                            color = FiniaColors.BorderDisabled,
                                                            start = Offset(size.width * 0.15f, size.height * 0.85f),
                                                            end = Offset(size.width * 0.85f, size.height * 0.15f),
                                                            strokeWidth = 1.5.dp.toPx(),
                                                        )
                                                    }
                                                else Modifier,
                                            )
                                            .semantics { contentDescription = name }
                                            .clickable(onClickLabel = if (noColor) "Tarjeta sin color" else "Elegir color de la tarjeta") { onPickColor(c) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (sel) Icon(Icons.Filled.Check, contentDescription = "Elegido", tint = if (noColor || c.luminance() > 0.5f) FiniaColors.TextPrimary else Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                            repeat(ColorsPerRow - row.size) { Box(Modifier.weight(1f)) }
                        }
                    }
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 10.dp).height(48.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SheetAccent),
            ) {
                Text("Listo", style = FiniaText.Button.copy(fontSize = 15.sp), color = Color.White)
            }
        }
    }
}
