package com.devmastercrack.finia.presentation.finia.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.devmastercrack.finia.data.capture.BankCapture
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devmastercrack.finia.core.theme.FiniaColors
import com.devmastercrack.finia.core.theme.FiniaText
import com.devmastercrack.finia.presentation.finia.FiniaUiState
import com.devmastercrack.finia.presentation.finia.FiniaViewModel
import com.devmastercrack.finia.presentation.finia.components.BackButton
import com.devmastercrack.finia.presentation.finia.components.FiniaSwitch

private data class NotifPrefRow(val label: String, val sub: String, val checked: Boolean, val key: String)

@Composable
fun NotifSettingsScreen(state: FiniaUiState, vm: FiniaViewModel, modifier: Modifier = Modifier) {
    val rows = listOf(
        NotifPrefRow("Recordatorios de pago", "3 días antes de vencer", state.notifPrefs.pago, "pago"),
        NotifPrefRow("Cobrar a amigos", "Avisar si llevan +7 días pendientes", state.notifPrefs.cobrar, "cobrar"),
        NotifPrefRow("Límite de tarjeta", "Al llegar a 80%, 90% y 100%", state.notifPrefs.limite, "limite"),
        NotifPrefRow("Resumen semanal", "Domingos por la noche", state.notifPrefs.resumen, "resumen"),
    )

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // M3 small top app bar: nav icon and title share the same row instead of stacking.
        Row(
            Modifier.fillMaxWidth().padding(top = 14.dp, start = 12.dp, end = 12.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BackButton(vm::goBackFromNotifSettings)
            Text(
                "Gestionar notificaciones", style = FiniaText.ScreenTitle, color = FiniaColors.TextPrimary,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 22.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .border(1.dp, FiniaColors.BorderSubtle, RoundedCornerShape(20.dp)),
        ) {
            rows.forEachIndexed { index, row ->
                if (index > 0) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(FiniaColors.BorderSubtle2))
                }
                NotifPrefToggleRow(row, onToggle = { vm.toggleNotifPref(row.key) })
            }
        }
        AutoCaptureSection(state, vm)
    }
}

private enum class CaptureAsk { NOTIF, SMS }

/**
 * Registro automático: apagado por defecto. Antes de pedir cualquier permiso se explica qué lee
 * Finia y qué no, y nunca se guarda un movimiento sin que el usuario lo confirme.
 */
@Composable
private fun AutoCaptureSection(state: FiniaUiState, vm: FiniaViewModel) {
    val context = LocalContext.current
    var listenerOk by remember { mutableStateOf(BankCapture.listenerGranted(context)) }
    var smsOk by remember { mutableStateOf(BankCapture.smsGranted(context)) }
    LifecycleResumeEffect(Unit) {
        listenerOk = BankCapture.listenerGranted(context)
        smsOk = BankCapture.smsGranted(context)
        onPauseOrDispose { }
    }
    var ask by remember { mutableStateOf<CaptureAsk?>(null) }
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val smsPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        smsOk = granted
        if (granted) vm.setCaptureSms(true)
    }
    fun askPostNotifications() {
        if (Build.VERSION.SDK_INT >= 33) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    fun openListenerSettings() = context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))

    Text(
        "Registro automático", style = FiniaText.SectionTitle, color = FiniaColors.TextPrimary,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 4.dp),
    )
    Text(
        "Finia lee los avisos de pago de tus bancos y te pregunta antes de guardar. Nada se guarda solo.",
        style = FiniaText.Secondary, color = FiniaColors.TextSecondary,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 10.dp),
    )
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 100.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .border(1.dp, FiniaColors.BorderSubtle, RoundedCornerShape(20.dp)),
    ) {
        val notifMissing = state.captureNotif && !listenerOk
        NotifPrefToggleRow(
            NotifPrefRow(
                "Avisos de bancos y Google Wallet",
                if (notifMissing) "Falta el permiso: toca aquí para darlo" else "Santander, BBVA, Banorte, Nu, Mercado Pago y Wallet",
                state.captureNotif, "captura",
            ),
            warn = notifMissing,
            onRowClick = if (notifMissing) ::openListenerSettings else null,
            onToggle = { if (state.captureNotif) vm.setCaptureNotif(false) else ask = CaptureAsk.NOTIF },
        )
        Box(Modifier.fillMaxWidth().height(1.dp).background(FiniaColors.BorderSubtle2))
        val smsMissing = state.captureSms && !smsOk
        NotifPrefToggleRow(
            NotifPrefRow(
                "SMS del banco (opcional)",
                if (smsMissing) "Falta el permiso de SMS" else "Para bancos que avisan por mensaje",
                state.captureSms, "sms",
            ),
            warn = smsMissing,
            onToggle = { if (state.captureSms) vm.setCaptureSms(false) else ask = CaptureAsk.SMS },
        )
    }

    when (ask) {
        CaptureAsk.NOTIF -> CaptureExplainDialog(
            title = "Leer avisos de tus bancos",
            body = "Android te pedirá permitir que Finia lea notificaciones. Solo se revisan las de apps de bancos y " +
                "Google Wallet: de cada pago se toma monto, comercio y terminación de tarjeta; el texto del aviso no se guarda " +
                "ni sale de tu teléfono. Cada movimiento te llega como \"Detecté \$350 en OXXO\" para que lo guardes o lo revises.",
            confirm = "Dar permiso",
            onConfirm = {
                ask = null
                vm.setCaptureNotif(true)
                askPostNotifications()
                if (!listenerOk) openListenerSettings()
            },
            onDismiss = { ask = null },
        )
        CaptureAsk.SMS -> CaptureExplainDialog(
            title = "Leer SMS del banco",
            body = "Algunos bancos avisan por SMS. Finia solo procesa mensajes que vengan de un banco conocido y con un " +
                "cargo o abono; ignora códigos, promociones y mensajes personales. Igual que con los avisos, nada se guarda sin que lo confirmes.",
            confirm = "Permitir SMS",
            onConfirm = {
                ask = null
                askPostNotifications()
                if (smsOk) vm.setCaptureSms(true) else smsPermission.launch(Manifest.permission.RECEIVE_SMS)
            },
            onDismiss = { ask = null },
        )
        null -> Unit
    }
}

@Composable
private fun CaptureExplainDialog(title: String, body: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FiniaColors.ScreenBg,
        title = { Text(title, style = FiniaText.SheetTitle, color = FiniaColors.TextPrimary) },
        text = { Text(body, fontSize = 14.sp, color = FiniaColors.TextMuted) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(confirm, color = FiniaColors.Accent, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Ahora no", color = FiniaColors.TextSecondary) } },
    )
}

@Composable
private fun NotifPrefToggleRow(row: NotifPrefRow, warn: Boolean = false, onRowClick: (() -> Unit)? = null, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .then(if (onRowClick != null) Modifier.clickable(onClick = onRowClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(row.label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = FiniaColors.TextPrimary)
            Text(
                row.sub, style = FiniaText.Secondary,
                color = if (warn) FiniaColors.LowConfidenceWarn else FiniaColors.TextSecondary, modifier = Modifier.padding(top = 2.dp),
            )
        }
        FiniaSwitch(checked = row.checked, onCheckedChange = onToggle)
    }
}
