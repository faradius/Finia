package com.devmastercrack.finia.presentation.finia.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devmastercrack.finia.core.theme.FiniaColors
import com.devmastercrack.finia.core.theme.FiniaText
import com.devmastercrack.finia.presentation.finia.FiniaUiState
import com.devmastercrack.finia.presentation.finia.FiniaViewModel
import com.devmastercrack.finia.presentation.finia.components.CircleIconButton
import com.devmastercrack.finia.presentation.finia.components.FiniaEmptyCard
import com.devmastercrack.finia.presentation.finia.components.FlowFilterCard
import com.devmastercrack.finia.presentation.finia.components.MovementsEmptyState
import com.devmastercrack.finia.presentation.finia.components.RecentMovementRow
import com.devmastercrack.finia.presentation.finia.inMonth
import com.devmastercrack.finia.presentation.finia.model.TxFlow
import com.devmastercrack.finia.presentation.finia.netWorth
import com.devmastercrack.finia.presentation.finia.totalGastos
import com.devmastercrack.finia.presentation.finia.totalIngresos
import com.devmastercrack.finia.presentation.finia.util.MESES_FULL
import com.devmastercrack.finia.presentation.finia.util.fmt
import com.devmastercrack.finia.presentation.finia.util.monthAt

@Composable
fun HomeScreen(state: FiniaUiState, vm: FiniaViewModel, modifier: Modifier = Modifier) {
    val netWorth = remember(state.accounts, state.debts, state.settledDebtIds) {
        netWorth(state.accounts, state.debts, state.settledDebtIds)
    }
    val month = monthAt(state.homeScreenMonthOffset)
    val monthLabel = MESES_FULL[month.monthValue - 1]
    val monthTx = remember(state.recentTx, month) { inMonth(state.recentTx, month) }
    val ingresos = remember(monthTx) { totalIngresos(monthTx) }
    val gastos = remember(monthTx) { totalGastos(monthTx) }
    // Tapping Ingresos/Gastos filters "Movimientos recientes" by flow, same as AccountsScreen's
    // Gastado/Ingresos cards filter that screen's own transaction list.
    val filteredRecentTx = remember(monthTx, state.homeScreenFlowFilter) {
        when (state.homeScreenFlowFilter) {
            null -> monthTx
            TxFlow.GASTO -> monthTx.filter { it.monto < 0 }
            TxFlow.INGRESO -> monthTx.filter { it.monto > 0 }
            TxFlow.TRANSFERENCIA -> monthTx.filter { it.categoria == "Transferencia" }
        }
    }
    val unreadCount = state.notifItems.count { it.unread }
    val accountsById = remember(state.accounts) { state.accounts.associateBy { it.id } }
    val hasAccounts = state.accounts.isNotEmpty()
    // No movements ever recorded (not just this month): the Ingresos/Gastos cards would only
    // show $0, so they hide and the list shows a call to action instead.
    val hasAnyTx = state.recentTx.isNotEmpty()

    // Inicio is just the header, saldo, Ingresos/Gastos cards (pinned) and "Movimientos
    // recientes" (scrolling in its own LazyColumn) — same fixed-header pattern as AccountsScreen.
    Column(modifier = modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().padding(top = 18.dp, start = 20.dp, end = 20.dp)) {
            Box(modifier = Modifier.align(Alignment.CenterStart)) {
                CircleIconButton(onClick = vm::goProfile) {
                    Icon(Icons.Outlined.Person, contentDescription = "Perfil", modifier = Modifier.size(17.dp))
                }
                // Only shown for premium — absence of the badge already communicates "free",
                // no separate free-tier indicator needed.
                if (state.isPremiumUser) {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(FiniaColors.PastelGold)
                            .border(1.5.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("👑", fontSize = 8.sp)
                    }
                }
            }
            // No month to browse while there are no accounts yet.
            if (hasAccounts) Row(
                Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = vm::homePrevMonth, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "Mes anterior", tint = Color(0xFF5F6359), modifier = Modifier.size(18.dp))
                }
                // Tapping the month name itself opens the month/year picker — the arrows on
                // either side stay a quick ±1 month step. Kept the default ripple (unlike the
                // other custom-indicator toggles in the app) since there's no competing
                // selection animation here — without it, tapping showed no feedback at all.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = vm::toggleHomeMonthPicker)
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                ) {
                    Text(monthLabel, style = FiniaText.RowTitleBold, color = FiniaColors.TextPrimary)
                }
                val nextEnabled = state.homeScreenMonthOffset < 0
                IconButton(onClick = vm::homeNextMonth, enabled = nextEnabled, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Filled.KeyboardArrowRight, contentDescription = "Mes siguiente",
                        tint = if (nextEnabled) Color(0xFF5F6359) else Color(0xFFC9C6BC), modifier = Modifier.size(18.dp),
                    )
                }
            }
            Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                CircleIconButton(onClick = vm::goNotifications) {
                    Icon(Icons.Outlined.Notifications, contentDescription = "Notificaciones", modifier = Modifier.size(17.dp))
                }
                if (unreadCount > 0) {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .heightIn(min = 16.dp)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(FiniaColors.Danger)
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(if (unreadCount > 99) "99+" else "$unreadCount", style = FiniaText.LabelTiny, color = Color.White)
                    }
                }
            }
        }

        // Nothing to summarize yet: balance, cards, alerts and lists would all be zeros, so the
        // body collapses to a single centered call to action (same as the empty "Mis cuentas").
        if (!hasAccounts) {
            FiniaEmptyCard(
                icon = Icons.Outlined.AccountBalanceWallet,
                title = "Sin cuentas",
                body = "Agrega una para empezar.",
                buttonLabel = "Agregar cuenta",
                onClick = vm::openNewAccountSheet,
                modifier = Modifier.weight(1f).padding(start = 20.dp, end = 20.dp, bottom = 96.dp),
            )
            return@Column
        }

        Column(
            Modifier.fillMaxWidth().padding(top = 22.dp, start = 20.dp, end = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Saldo en las cuentas",
                    style = androidx.compose.ui.text.TextStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, fontSize = 13.sp),
                    color = FiniaColors.TextMuted,
                )
                IconButton(onClick = vm::toggleBalanceVisible, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Outlined.Visibility, contentDescription = "Mostrar/ocultar saldo", tint = FiniaColors.TextMuted, modifier = Modifier.size(15.dp))
                }
            }
            Text(
                if (state.showBalance) fmt(netWorth) else "••••••",
                style = FiniaText.AmountXL, color = FiniaColors.TextPrimary,
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        if (hasAnyTx) Row(Modifier.fillMaxWidth().padding(top = 18.dp, start = 20.dp, end = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FlowFilterCard(
                Modifier.weight(1f), "Ingresos", ingresos, Icons.Filled.ArrowUpward, FiniaColors.Accent,
                active = state.homeScreenFlowFilter == TxFlow.INGRESO,
                activeBg = FiniaColors.AccentSoft, activeBorder = FiniaColors.Accent,
                onClick = { vm.toggleHomeScreenFlowFilter(TxFlow.INGRESO) },
            )
            FlowFilterCard(
                Modifier.weight(1f), "Gastos", gastos, Icons.Filled.ArrowDownward, FiniaColors.Danger,
                active = state.homeScreenFlowFilter == TxFlow.GASTO,
                activeBg = FiniaColors.DangerSoft, activeBorder = FiniaColors.Danger,
                onClick = { vm.toggleHomeScreenFlowFilter(TxFlow.GASTO) },
            )
        }


        // No movements ever: no list header or in-list CTA (the FAB already adds) — just a
        // friendly illustration centered in the leftover space, pointing at the FAB.
        if (!hasAnyTx) {
            FirstMovementEmptyState(Modifier.weight(1f).fillMaxWidth())
            return@Column
        }

        // Only the movement list scrolls — its own LazyColumn under the fixed header/saldo/cards.
        // "Movimientos recientes" is a stickyHeader so the title stays visible while scrolling.
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
            stickyHeader {
                Text(
                    "Movimientos recientes", style = FiniaText.SectionTitle, color = FiniaColors.TextPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FiniaColors.ScreenBg)
                        .padding(top = 22.dp, bottom = 6.dp, start = 20.dp, end = 20.dp),
                )
            }
            if (filteredRecentTx.isEmpty()) {
                item {
                    MovementsEmptyState(
                        title = "Nada en $monthLabel",
                        body = when (state.homeScreenFlowFilter) {
                            TxFlow.INGRESO -> "Sin ingresos este mes."
                            TxFlow.GASTO -> "Sin gastos este mes."
                            else -> "Prueba con otro mes."
                        },
                    )
                }
            }
            items(filteredRecentTx, key = { it.id }) { tx ->
                val cuentaNombre = accountsById[tx.cuentaId]?.nombre ?: tx.cuentaId
                // Swiping left reveals a delete affordance; releasing past the threshold opens
                // the confirmation dialog instead of deleting outright, then always springs the
                // row back to Settled — actual removal only happens once the dialog is
                // confirmed (see DeleteTransactionDialog / vm.confirmDeleteTx).
                val dismissState = androidx.compose.material3.rememberSwipeToDismissBoxState(
                    confirmValueChange = { value ->
                        if (value == androidx.compose.material3.SwipeToDismissBoxValue.EndToStart) {
                            vm.requestDeleteTx(tx.id)
                        }
                        false
                    },
                )
                androidx.compose.material3.SwipeToDismissBox(
                    state = dismissState,
                    enableDismissFromStartToEnd = false,
                    backgroundContent = {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(FiniaColors.Danger)
                                .padding(horizontal = 24.dp),
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Eliminar", tint = Color.White)
                        }
                    },
                ) {
                    // background(ScreenBg) stays full-bleed so it fully occludes the red swipe
                    // panel behind it; padding goes before clip/clickable so the ripple matches
                    // the row's visible inset.
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .background(FiniaColors.ScreenBg)
                            .padding(horizontal = 12.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = { vm.openTxDetail(tx.id) })
                            .padding(horizontal = 8.dp),
                    ) {
                        RecentMovementRow(tx, cuentaNombre)
                    }
                }
            }
            item { Box(Modifier.size(1.dp, 100.dp)) }
        }
    }
}

/**
 * Inicio before the first movement: a small wallet-and-coins illustration, a short friendly
 * title, one hint line and a dashed arrow curving toward the FAB (bottom-end), which is the
 * only "add" entry point — no extra button here so it doesn't repeat the FAB.
 */
@Composable
private fun FirstMovementEmptyState(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "emptyHome")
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
                    Icon(
                        Icons.Outlined.AccountBalanceWallet, contentDescription = null,
                        tint = FiniaColors.Accent, modifier = Modifier.size(42.dp),
                    )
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
                "Todo listo para empezar",
                style = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 19.sp),
                color = FiniaColors.TextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 20.dp),
            )
            Text(
                "Toca + para registrar tu primer gasto",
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
