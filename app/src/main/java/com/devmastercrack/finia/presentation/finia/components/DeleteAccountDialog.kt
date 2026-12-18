package com.devmastercrack.finia.presentation.finia.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.devmastercrack.finia.core.theme.FiniaColors
import com.devmastercrack.finia.core.theme.FiniaText
import com.devmastercrack.finia.presentation.finia.model.Account
import com.devmastercrack.finia.presentation.finia.model.CardBackground
import kotlinx.coroutines.launch

/**
 * Confirmation for deleting an account/card from the Mis cuentas delete mode. Clean and short:
 * a big trash icon on a soft red circle, a mini preview of the card being deleted, a one-line
 * consequence and two wide buttons ("Eliminar" is the only red action). The platform dims the
 * screen behind it; the dialog pops in with a soft scale + fade and shrinks out on close.
 */
@Composable
fun DeleteAccountDialog(
    account: Account,
    movimientos: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val enter = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(Unit) { enter.animateTo(1f, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow)) }
    // Plays the exit (shrink + fade) before actually leaving.
    fun close(then: () -> Unit) {
        scope.launch {
            enter.animateTo(0f, tween(140))
            then()
        }
    }
    val cosa = if (account.isCredit) "tarjeta" else "cuenta"
    val linea = when (movimientos) {
        0 -> "${account.nombre} se borrará para siempre."
        1 -> "${account.nombre} y su movimiento se borrarán."
        else -> "${account.nombre} y sus $movimientos movimientos se borrarán."
    }
    Dialog(onDismissRequest = { close(onDismiss) }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .padding(horizontal = 28.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    val p = enter.value
                    alpha = p.coerceIn(0f, 1f)
                    val s = 0.88f + 0.12f * p
                    scaleX = s
                    scaleY = s
                }
                .clip(RoundedCornerShape(32.dp))
                .background(FiniaColors.White)
                .padding(start = 22.dp, end = 22.dp, top = 28.dp, bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(72.dp)
                    .graphicsLayer {
                        // The icon lands a beat after the card for a bit of life.
                        val p = enter.value.coerceIn(0f, 1f)
                        scaleX = 0.6f + 0.4f * p
                        scaleY = 0.6f + 0.4f * p
                    }
                    .clip(CircleShape)
                    .background(FiniaColors.DangerSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Delete, contentDescription = null, tint = FiniaColors.Danger, modifier = Modifier.size(34.dp))
            }
            Spacer(Modifier.height(18.dp))
            Text(
                "¿Eliminar esta $cosa?", style = FiniaText.SheetTitle, color = FiniaColors.TextPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            MiniCardPreview(account)
            Spacer(Modifier.height(14.dp))
            Text(
                linea,
                fontSize = 14.sp, lineHeight = 19.sp, color = FiniaColors.TextMuted, textAlign = TextAlign.Center,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(24.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DialogButton(
                    "Cancelar", Modifier.weight(1f),
                    bg = FiniaColors.SurfaceNeutral2, fg = FiniaColors.TextPrimary,
                ) { close(onDismiss) }
                DialogButton(
                    "Eliminar", Modifier.weight(1f),
                    bg = FiniaColors.Danger, fg = FiniaColors.White,
                ) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    close(onConfirm)
                }
            }
        }
    }
}

/** Small, flat version of the carousel card so it's obvious which one is going away. */
@Composable
private fun MiniCardPreview(account: Account) {
    val shape = RoundedCornerShape(16.dp)
    val bg = when (val b = account.cardBg) {
        is CardBackground.Solid -> Modifier.background(b.color)
        is CardBackground.Gradient -> Modifier.background(b.brush)
    }
    val lightCard = account.cardFg.luminance() < 0.5f
    Row(
        Modifier
            .width(220.dp)
            .height(64.dp)
            .clip(shape)
            .then(bg)
            .then(if (lightCard) Modifier.border(1.dp, FiniaColors.BorderSubtle, shape) else Modifier)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (lightCard) Color.White else Color.White.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(account.emoji, fontSize = 16.sp)
        }
        Column(Modifier.padding(start = 10.dp).weight(1f)) {
            Text(
                account.nombre, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = account.cardFg,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                account.tipo.label + (account.digitos?.takeIf { it.isNotBlank() }?.let { " · •••• $it" } ?: ""),
                fontSize = 12.sp, color = account.cardFg.copy(alpha = 0.65f),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DialogButton(
    label: String,
    modifier: Modifier,
    bg: Color,
    fg: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = fg)
    }
}
