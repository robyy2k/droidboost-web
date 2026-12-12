package br.com.robyy2k.droidboost

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import rikka.shizuku.Shizuku
import java.util.Calendar
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Limpeza semanal de cache (domingo ~10h) via AlarmManager — sem
 * dependência extra (WorkManager). O alarme é inexato
 * (setAndAllowWhileIdle), então não exige permissão de alarme exato.
 * Exige Shizuku ativo e autorizado na hora de rodar: se não estiver,
 * avisa por notificação e reagenda para a semana seguinte.
 */
object CacheSchedule {
    private const val PREFS = "droidboost_schedule"
    private const val KEY_ENABLED = "weekly_cache_enabled"
    private const val REQUEST_CODE = 2001
    const val CHANNEL_ID = "droidboost_cache"

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ENABLED, enabled).apply()
        if (enabled) scheduleNext(context) else cancel(context)
    }

    /** Próximo domingo às 10:00 (hoje, se ainda não passou). */
    fun nextRunMillis(now: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        while (cal.get(Calendar.DAY_OF_WEEK) != Calendar.SUNDAY ||
            cal.timeInMillis <= now
        ) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, CacheCleanupReceiver::class.java)
        return PendingIntent.getBroadcast(
            context, REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun scheduleNext(context: Context) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarm.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP, nextRunMillis(), pendingIntent(context)
        )
    }

    fun cancel(context: Context) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarm.cancel(pendingIntent(context))
    }

    fun notify(context: Context, title: String, text: String, id: Int) {
        try {
            val manager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        Lang.t("Limpeza de cache", "Cache cleanup"),
                        NotificationManager.IMPORTANCE_DEFAULT
                    )
                )
            }
            val openIntent = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(context, CHANNEL_ID)
            } else {
                @Suppress("DEPRECATION") Notification.Builder(context)
            }
            val notification = builder
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(Notification.BigTextStyle().bigText(text))
                .setContentIntent(openIntent)
                .setAutoCancel(true)
                .build()
            manager.notify(id, notification)
        } catch (e: Exception) {
            // sem permissão de notificação (Android 13+): degrada em silêncio
        }
    }
}

class CacheCleanupReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pending = goAsync()
        Thread {
            try {
                runCleanup(context.applicationContext)
            } catch (e: Exception) {
                // nunca derruba o processo por causa do agendamento
            } finally {
                // Reagenda para a próxima semana (se ainda estiver ligado)
                if (CacheSchedule.isEnabled(context)) {
                    CacheSchedule.scheduleNext(context)
                }
                pending.finish()
            }
        }.start()
    }

    private fun runCleanup(context: Context) {
        val shizukuOk = try {
            Shizuku.pingBinder() &&
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (e: Exception) {
            false
        }
        if (!shizukuOk) {
            CacheSchedule.notify(
                context,
                Lang.t("🧹 Limpeza semanal não rodou", "🧹 Weekly cleanup did not run"),
                Lang.t(
                    "O Shizuku não está ativo/autorizado. Abra o Shizuku, toque em \"Iniciar\" " +
                        "e a limpeza tenta de novo no próximo domingo (~10h).",
                    "Shizuku is not running/authorized. Open Shizuku, tap \"Start\" " +
                        "and cleanup will try again next Sunday (~10am)."
                ),
                3001
            )
            return
        }

        var service: IShellService? = null
        val latch = CountDownLatch(1)
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                service = IShellService.Stub.asInterface(binder)
                latch.countDown()
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                service = null
            }
        }
        val args = Shizuku.UserServiceArgs(
            ComponentName(context.packageName, ShellUserService::class.java.name)
        ).daemon(false).processNameSuffix("shell").version(1)
        try {
            Shizuku.bindUserService(args, connection)
            if (!latch.await(20, TimeUnit.SECONDS) || service == null) {
                CacheSchedule.notify(
                    context,
                    Lang.t("🧹 Limpeza semanal não rodou", "🧹 Weekly cleanup did not run"),
                    Lang.t(
                        "Não consegui conectar no Shizuku. A limpeza tenta de novo no próximo domingo (~10h).",
                        "Could not connect to Shizuku. Cleanup will try again next Sunday (~10am)."
                    ),
                    3001
                )
                return
            }
            fun exec(cmd: String): String {
                val raw = service!!.exec(cmd)
                val nl = raw.indexOf('\n')
                return if (nl >= 0) raw.substring(nl + 1) else ""
            }
            fun freeMB(): Double {
                val cols = exec("df -k /data").trim().lines().lastOrNull()
                    ?.trim()?.split(Regex("\\s+")).orEmpty()
                return (cols.getOrNull(3)?.toDoubleOrNull() ?: 0.0) / 1024.0
            }
            val before = freeMB()
            exec("pm trim-caches 999999999999")
            val freed = maxOf(0.0, freeMB() - before)
            val freedText = if (freed >= 1024) {
                String.format(java.util.Locale.US, "%.1f GB", freed / 1024)
            } else {
                String.format(java.util.Locale.US, "%.0f MB", freed)
            }
            HistoryStore.add(
                context,
                HistoryStore.Entry(
                    atMillis = System.currentTimeMillis(),
                    profile = Lang.t("Agendamento (cache)", "Scheduled (cache)"),
                    removed = 0,
                    restricted = 0,
                    cacheFreedMB = freed,
                    spaceGainMB = freed
                )
            )
            CacheSchedule.notify(
                context,
                Lang.t("✅ Cache limpo!", "✅ Cache cleared!"),
                Lang.t(
                    "Limpeza semanal concluída: ~$freedText de espaço livre a mais. " +
                        "Dados e logins não foram apagados.",
                    "Weekly cleanup done: ~$freedText more free space. " +
                        "Data and logins were not deleted."
                ),
                3002
            )
        } finally {
            try {
                Shizuku.unbindUserService(args, connection, true)
            } catch (e: Exception) {
                // ignore
            }
        }
    }
}

/** Reagenda a limpeza semanal depois de reiniciar o celular. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED &&
            CacheSchedule.isEnabled(context)
        ) {
            CacheSchedule.scheduleNext(context)
        }
    }
}
