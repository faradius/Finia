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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.devmastercrack.finia.core.theme.FiniaColors
import com.devmastercrack.finia.core.theme.FiniaText
import kotlinx.coroutines.launch

/**
 * Confirmation for deleting an account/card from the Mis cuentas delete mode. The window dims the
 * screen behind it and the card pops in with a soft scale + fade; "Eliminar" is the only red thing
 * on screen (destructive action on the right, Material 3 order), "Cancelar" stays neutral.
 */
@Composable
fun DeleteAccountDialog(
    nombre: String,
    isCredit: Boolean,
    movimientos: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val enter = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(Unit) { enter.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)) }
    // Plays the exit (shrink + fade) before actually leaving.
    fun close(then: () -> Unit) {
        scope.launch {
            enter.animateTo(0f, tween(140))
            then()
        }
    }
    val cosa = if (isCredit) "tarjeta" else "cuenta"
    val movs = when (movimientos) {
        0 -> "No tiene movimientos registrados."
        1 -> "También se borrará su único movimiento."
        else -> "También se borrarán sus $movimientos movimientos."
    }
    Dialog(onDismissRequest = { close(onDismiss) }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .padding(horizontal = 32.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    val p = enter.value
                    alpha = p.coerceIn(0f, 1f)
                    scaleX = 0.86f + 0.14f * p
                    scaleY = 0.86f + 0.14f * p
                }
                .clip(RoundedCornerShape(28.dp))
                .background(FiniaColors.ScreenBg)
                .padding(start = 24.dp, end = 24.dp, top = 26.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(56.dp).clip(CircleShape).background(FiniaColors.SurfaceNeutral2),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Delete, contentDescription = null, tint = FiniaColors.Danger, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "¿Eliminar esta $cosa?", style = FiniaText.SheetTitle, color = FiniaColors.TextPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                nombre, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = FiniaColors.Accent,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Se quitará de Mis cuentas. $movs Esto no se puede deshacer.",
                fontSize = 14.sp, lineHeight = 20.sp, color = FiniaColors.TextMuted, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(22.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DialogButton(
                    "Cancelar", Modifier.weight(1f),
                    bg = FiniaColors.White, fg = FiniaColors.TextPrimary, bordered = true,
                ) { close(onDismiss) }
                DialogButton(
                    "Eliminar", Modifier.weight(1f),
                    bg = FiniaColors.Danger, fg = FiniaColors.White, bordered = false,
                ) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    close(onConfirm)
                }
            }
        }
    }
}

@Composable
private fun DialogButton(
    label: String,
    modifier: Modifier,
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color,
    bordered: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .then(if (bordered) Modifier.border(1.dp, FiniaColors.BorderSubtle, RoundedCornerShape(14.dp)) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = fg)
    }
}
