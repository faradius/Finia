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

private const val IconsPerRow = 8
private const val ColorsPerRow = 9

/**
 * "Ícono y color": compact, content-height sheet — small live preview beside the title,
 * a dense icon grid and a row of color swatches. Each pick applies right away; "Listo" closes it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconColorPickerSheet(
    emoji: String,
    color: Color,
    icons: List<String>,
    colors: List<Color>,
    onPickEmoji: (String) -> Unit,
    onPickColor: (Color) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // "Sin color" (transparent) previews as a light neutral circle so the icon stays legible.
    val previewColor by animateColorAsState(
        if (color == Color.Transparent) FiniaColors.SurfaceNeutral else color, tween(300), label = "previewColor",
    )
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
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(previewColor)
                            .border(1.dp, if (color == Color.Transparent) FiniaColors.BorderSubtle else Color.Transparent, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { Text(emoji, fontSize = 24.sp) }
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
                // Keep the transparent option and all 16 colors in two rows.
                Column(Modifier.fillMaxWidth().padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    colors.chunked(ColorsPerRow).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            row.forEach { c ->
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
                                                    .semantics { contentDescription = "Sin color" }
                                                else Modifier,
                                            )
                                            .clickable(onClickLabel = if (noColor) "Quitar color" else "Elegir color") { onPickColor(c) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (sel) Icon(Icons.Filled.Check, contentDescription = "Elegido", tint = if (noColor) FiniaColors.TextPrimary else Color.White, modifier = Modifier.size(16.dp))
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
