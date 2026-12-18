package com.devmastercrack.finia.presentation.finia.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devmastercrack.finia.core.theme.FiniaColors
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Empty state for screens whose only "add" entry point is the floating + button (Inicio, Mis
 * cuentas): a small icon-and-coins illustration, a short friendly title, one hint line and a
 * dashed arrow curving toward the FAB (bottom-end). No extra button, so it never repeats the FAB.
 */
@Composable
fun FabHintEmptyState(
    icon: ImageVector,
    title: String,
    hint: String,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "fabHintEmpty")
    val bob by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bob",
    )
    Box(modifier) {
        Column(
            Modifier.align(Alignment.Center).padding(start = 32.dp, end = 32.dp, bottom = 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(156.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(136.dp).clip(CircleShape).background(FiniaColors.AccentSoft))
                Box(
                    Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.dp, FiniaColors.BorderSubtle, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = FiniaColors.Accent, modifier = Modifier.size(42.dp))
                }
                // Coins float gently in opposite phase.
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-10).dp, y = (14 - 5 * bob).dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(FiniaColors.Accent)
                        .border(3.dp, FiniaColors.ScreenBg, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("$", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = 14.dp, y = (-18 + 4 * bob).dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(FiniaColors.Accent.copy(alpha = 0.35f))
                        .border(3.dp, FiniaColors.ScreenBg, CircleShape),
                )
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .offset(x = 22.dp, y = 22.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(FiniaColors.Accent.copy(alpha = 0.25f + 0.25f * bob)),
                )
            }
            Text(
                title,
                style = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 19.sp),
                color = FiniaColors.TextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 20.dp),
            )
            Text(
                hint,
                style = TextStyle(fontSize = 14.sp),
                color = FiniaColors.TextMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        // Dashed curve ending just above-left of the FAB (end-aligned, ~16dp margin, 56dp).
        val arrowColor = FiniaColors.Accent.copy(alpha = 0.55f)
        Canvas(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 58.dp, bottom = 80.dp)
                .offset(x = (3 * bob).dp, y = (3 * bob).dp)
                .size(width = 96.dp, height = 72.dp),
        ) {
            val stroke = 2.dp.toPx()
            val start = Offset(0f, 0f)
            val control = Offset(size.width * 0.2f, size.height * 0.95f)
            val end = Offset(size.width, size.height)
            val path = Path().apply {
                moveTo(start.x, start.y)
                quadraticTo(control.x, control.y, end.x, end.y)
            }
            drawPath(
                path, arrowColor,
                style = Stroke(width = stroke, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 6.dp.toPx()))),
            )
            val angle = atan2(end.y - control.y, end.x - control.x)
            val head = 9.dp.toPx()
            listOf(angle + 2.6f, angle - 2.6f).forEach { a ->
                drawLine(arrowColor, end, Offset(end.x + head * cos(a), end.y + head * sin(a)), strokeWidth = stroke, cap = StrokeCap.Round)
            }
        }
    }
}
