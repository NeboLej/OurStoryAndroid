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
import java.time.ZonedDateTime

private const val CHANNEL = "daily_story"
private const val REMIND = "com.nebo.ourstory.DAILY_REMINDER"
private const val TRIGGER = "trigger"
private const val ID = 21

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences("OurStory", Context.MODE_PRIVATE)
        val service = NotificationService(context, UserDefaultsManager(prefs))
        if (intent.action == REMIND) service.deliver(intent.getLongExtra(TRIGGER, 0))
        else service.schedule()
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

    fun refresh() {
        // An inexact alarm may be due but still waiting for Android to dispatch it.
        if (defaults.reminder.active && allowed && defaults.scheduledReminder != 0L && pending() != null) return
        if (defaults.reminder.active || defaults.scheduledReminder != 0L) schedule()
    }

    fun schedule() {
        val next = defaults.reminder.next(ZonedDateTime.now(), defaults.lastReminderDay)
        if (next == null || !allowed) {
            pending()?.let { alarms.cancel(it); it.cancel() }
            defaults.scheduledReminder = 0L
            manager.cancel(ID)
            return
        }
        val trigger = next.toInstant().toEpochMilli()
        val operation = PendingIntent.getBroadcast(app, ID, alarmIntent.putExtra(TRIGGER, trigger),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_CANCEL_CURRENT)
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, operation)
        defaults.scheduledReminder = trigger
    }

    fun deliver(trigger: Long) {
        val now = ZonedDateTime.now()
        if (trigger != defaults.scheduledReminder) return
        if (defaults.reminder.due(now, trigger, defaults.scheduledReminder, defaults.lastReminderDay) && allowed) {
            val prefs = app.getSharedPreferences("OurStory", Context.MODE_PRIVATE)
            val strings = L10n(LocaleManager(prefs).currentLanguage.localizedContext(app).resources)
            manager.createNotificationChannel(NotificationChannel(CHANNEL, strings.dailyReminderEnabled,
                NotificationManager.IMPORTANCE_DEFAULT))
            val open = PendingIntent.getActivity(app, ID, Intent(app, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)
            val body = strings.notificationReminderBodies.filter { it.isNotBlank() }.random()
            val message = Notification.Builder(app, CHANNEL)
                .setSmallIcon(R.drawable.ic_story_reminder)
                .setContentTitle(strings.notificationReminderTitles.filter { it.isNotBlank() }.random())
                .setContentText(body).setStyle(Notification.BigTextStyle().bigText(body))
                .setContentIntent(open).setAutoCancel(true).build()
            if (Build.VERSION.SDK_INT < 33 ||
                app.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                manager.notify(ID, message)
                defaults.lastReminderDay = now.toLocalDate()
            }
        }
        schedule()
    }
}
