package com.devmastercrack.finia.data.capture

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.provider.Telephony
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.devmastercrack.finia.R
import com.devmastercrack.finia.data.finance.FinanceRepository
import com.devmastercrack.finia.presentation.MainActivity
import com.devmastercrack.finia.presentation.finia.BankDetection
import com.devmastercrack.finia.presentation.finia.BankParser
import com.devmastercrack.finia.presentation.finia.ReviewItem
import com.google.firebase.auth.FirebaseAuth
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface CaptureEntryPoint {
    fun store(): CaptureStore
    fun finance(): FinanceRepository
    fun auth(): FirebaseAuth
}

private fun Context.capture() = EntryPointAccessors.fromApplication(applicationContext, CaptureEntryPoint::class.java)

/** Punto único de entrada para lo detectado (aviso o SMS): lo guarda como pendiente y avisa. */
object BankCapture {
    const val ACTION_REVIEW = "com.devmastercrack.finia.REVISAR"
    private const val ACTION_SAVE = "com.devmastercrack.finia.GUARDAR"
    private const val EXTRA_ID = "id"
    private const val CHANNEL = "detecciones"

    fun listenerGranted(context: Context): Boolean {
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
        val me = ComponentName(context, BankNotificationListener::class.java)
        return flat.split(':').any { ComponentName.unflattenFromString(it) == me }
    }

    fun smsGranted(context: Context) =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED

    fun handle(context: Context, detection: BankDetection) {
        val store = context.capture().store()
        if (!store.add(detection)) return
        val item = store.reviewItem(detection.id) ?: return
        notify(context, item, item.summary(store.accounts))
    }

    /** [Guardar] desde la notificación: solo si se sabe a qué cuenta va; si no, pide revisarlo. */
    fun save(context: Context, id: String) {
        val entry = context.capture()
        val store = entry.store()
        val item = store.reviewItem(id) ?: return cancel(context, listOf(id))
        val uid = entry.auth().currentUser?.uid
        val txs = item.toTransactions(store.accounts)
        if (uid == null || txs == null) {
            notify(context, item, "No supe a qué cuenta va. Tócalo para revisarlo.", withSave = false)
            return
        }
        entry.finance().addTransactions(uid, txs, store.accounts)
        store.remove(item.ids)
    }

    fun cancel(context: Context, ids: Collection<String>) {
        val manager = NotificationManagerCompat.from(context)
        ids.forEach { manager.cancel(TAG, it.hashCode()) }
    }

    fun reviewIntent(context: Context) = Intent(context, MainActivity::class.java)
        .setAction(ACTION_REVIEW).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)

    private fun notify(context: Context, item: ReviewItem, text: String, withSave: Boolean = true) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val manager = NotificationManagerCompat.from(context)
        if (Build.VERSION.SDK_INT >= 26) {
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, "Movimientos detectados", NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = "Gastos e ingresos que Finia detectó en los avisos de tus bancos" },
            )
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val review = PendingIntent.getActivity(context, 0, reviewIntent(context), flags)
        val builder = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setColor(0xFF1B6C4B.toInt())
            .setContentTitle(if (item.isTransfer) "Traspaso entre tus cuentas" else "Movimiento por revisar")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setCategory(Notification.CATEGORY_RECOMMENDATION)
            .setContentIntent(review)
            .setAutoCancel(true)
        if (withSave) {
            val save = PendingIntent.getBroadcast(
                context, item.id.hashCode(),
                Intent(context, DetectionActionReceiver::class.java).setAction(ACTION_SAVE).putExtra(EXTRA_ID, item.id),
                flags,
            )
            builder.addAction(0, "Guardar", save)
        }
        builder.addAction(0, "Revisar", review)
        item.ids.filter { it != item.id }.forEach { manager.cancel(TAG, it.hashCode()) }
        try {
            manager.notify(TAG, item.id.hashCode(), builder.build())
        } catch (_: SecurityException) {
            // El usuario quitó el permiso de notificaciones: el movimiento sigue en "Por revisar".
        }
    }

    private const val TAG = "finia-deteccion"

    class DetectionActionReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == ACTION_SAVE) intent.getStringExtra(EXTRA_ID)?.let { save(context, it) }
        }
    }
}

/** Lee los avisos de las apps de bancos y de Google Wallet; ignora todo lo demás. */
class BankNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!applicationContext.capture().store().notifEnabled.value) return
        if (!BankParser.supported(sbn.packageName)) return
        val n = sbn.notification
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val extras = n.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val body = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: extras.getCharSequence(Notification.EXTRA_TEXT))
            ?.toString().orEmpty()
        val detection = BankParser.parse(sbn.packageName, title, body, sbn.postTime) ?: return
        BankCapture.handle(applicationContext, detection)
    }
}

/** SMS del banco: opcional, solo si el usuario lo encendió y dio el permiso. */
class BankSmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        if (!context.capture().store().smsEnabled.value || !BankCapture.smsGranted(context)) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        messages.groupBy { it.originatingAddress.orEmpty() }.forEach { (sender, parts) ->
            val body = parts.joinToString("") { it.messageBody.orEmpty() }
            val time = parts.first().timestampMillis
            BankParser.parse("sms", sender, body, time, sms = true)?.let { BankCapture.handle(context, it) }
        }
    }
}
