package com.nebo.ourstory.Services

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import com.nebo.ourstory.MainActivity
import com.nebo.ourstory.R
import com.nebo.ourstory.Repositories.UserDefaultsManager
import com.nebo.ourstory.Resources.Localization.L10n
import com.nebo.ourstory.Models.MemoryReminder
import com.nebo.ourstory.Repositories.Room.Base.DatabaseManager
import java.time.*
import kotlinx.coroutines.*

private const val CHANNEL = "daily_story"
private const val REMIND = "com.nebo.ourstory.DAILY_REMINDER"
private const val TRIGGER = "trigger"
private const val ID = 21

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences("OurStory", Context.MODE_PRIVATE)
        val defaults = UserDefaultsManager(prefs)
        val service = NotificationService(context, defaults)
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val zone = ZoneId.systemDefault()
                val dates = if (defaults.isNotificationsEnabled && defaults.isMemoryReminderEnabled) {
                    try {
                        DatabaseManager.shared(context).stories().noteDates().mapTo(hashSetOf()) { it.atZone(zone).toLocalDate() }
                    } catch (error: Exception) {
                        if (error is CancellationException) throw error
                        android.util.Log.w("OurStory", "Could not read reminder dates", error)
                        emptySet()
                    }
                } else emptySet()
                withContext(Dispatchers.Main) {
                    service.receive(dates, if (intent.action == REMIND) intent.getLongExtra(TRIGGER, 0) else null)
                }
            } finally {
                result.finish()
            }
        }
    }
}

class NotificationService(context: Context, private val defaults: UserDefaultsManager) {
    private val app = context.applicationContext
    private val alarms = app.getSystemService(AlarmManager::class.java)!!
    private val manager = app.getSystemService(NotificationManager::class.java)!!
    private val alarmIntent get() = Intent(app, ReminderReceiver::class.java).setAction(REMIND)
    private val channelBlocked get() = manager.getNotificationChannel(CHANNEL)?.importance == NotificationManager.IMPORTANCE_NONE
    val allowed get() = manager.areNotificationsEnabled() && !channelBlocked
    val canRequest get() = Build.VERSION.SDK_INT >= 33 && !defaults.notificationPermissionRequested &&
        !channelBlocked && app.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

    fun settingsIntent(): Intent =
        (if (channelBlocked && manager.areNotificationsEnabled()) {
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_CHANNEL_ID, CHANNEL)
        } else Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS))
            .putExtra(Settings.EXTRA_APP_PACKAGE, app.packageName)

    private fun pending(): PendingIntent? = PendingIntent.getBroadcast(app, ID, alarmIntent,
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE)

    private var dates: Set<LocalDate>? = null

    fun updateDates(value: Set<LocalDate>) {
        dates = value
        refresh()
    }

    fun receive(value: Set<LocalDate>, trigger: Long?) {
        dates = value
        if (trigger == null) schedule() else deliver(trigger)
    }

    fun refresh() {
        if (dates == null || (!defaults.isNotificationsEnabled && defaults.scheduledReminder == 0L)) return
        val now = ZonedDateTime.now()
        val alarm = defaults.scheduledReminder
        // Do not move an inexact alarm to tomorrow while Android is still dispatching it.
        if (alarm > 0 && defaults.reminder.copy(dailyEnabled = true).due(now, alarm, alarm, defaults.lastReminderDay)
            && pending() != null && allowed) return
        schedule()
    }

    fun schedule() {
        val now = ZonedDateTime.now()
        val prefs = defaults.reminder
        val enabled = prefs.notificationsEnabled && allowed
        val memory = if (enabled && defaults.isMemoryReminderEnabled) {
            MemoryReminder.next(dates.orEmpty(), now, prefs.time, defaults.lastMemoryReminder,
                defaults.lastReminderDay, defaults.scheduledMemory)
        } else null
        defaults.scheduledMemory = memory?.toInstant()
        // One alarm for both kinds. A memory takes precedence on a shared day.
        val next = listOfNotNull(memory, prefs.next(now, defaults.lastReminderDay)).minOrNull()
        if (!enabled || next == null) {
            pending()?.let { alarms.cancel(it); it.cancel() }
            defaults.scheduledReminder = 0L
            if (!enabled || (!prefs.dailyEnabled && !defaults.isMemoryReminderEnabled)) manager.cancel(ID)
            return
        }
        val trigger = next.toInstant().toEpochMilli()
        val operation = PendingIntent.getBroadcast(app, ID, alarmIntent.putExtra(TRIGGER, trigger),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_CANCEL_CURRENT)
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, operation)
        defaults.scheduledReminder = trigger
    }

    private fun deliver(trigger: Long) {
        val now = ZonedDateTime.now()
        if (trigger != defaults.scheduledReminder) return
        val kind = MemoryReminder.delivery(defaults.reminder, dates.orEmpty(), now, trigger,
            defaults.scheduledReminder, defaults.lastReminderDay,
            if (defaults.isMemoryReminderEnabled) defaults.scheduledMemory else null)
        if (kind != null && allowed) {
            val memory = kind == MemoryReminder.Kind.MEMORY
            val prefs = app.getSharedPreferences("OurStory", Context.MODE_PRIVATE)
            val strings = L10n(LocaleManager(prefs).currentLanguage.localizedContext(app).resources)
            manager.createNotificationChannel(NotificationChannel(CHANNEL, strings.notifications,
                NotificationManager.IMPORTANCE_DEFAULT))
            val open = PendingIntent.getActivity(app, ID, Intent(app, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)
            val body = if (memory) strings.memoryNotificationBody else strings.notificationReminderBodies.filter { it.isNotBlank() }.random()
            val message = Notification.Builder(app, CHANNEL)
                .setSmallIcon(R.drawable.ic_story_reminder)
                .setContentTitle(if (memory) strings.memoryNotificationTitle else strings.notificationReminderTitles.filter { it.isNotBlank() }.random())
                .setContentText(body).setStyle(Notification.BigTextStyle().bigText(body))
                .setContentIntent(open).setAutoCancel(true).build()
            if (Build.VERSION.SDK_INT < 33 ||
                app.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                manager.notify(ID, message)
                defaults.lastReminderDay = now.toLocalDate()
                if (memory) defaults.lastMemoryReminder = Instant.ofEpochMilli(trigger)
            }
        }
        schedule()
    }
}
