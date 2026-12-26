package com.nebo.ourstory.Repositories

import android.content.SharedPreferences
import androidx.core.content.edit
import com.nebo.ourstory.Models.User
import com.nebo.ourstory.Models.DailyReminder
import java.time.LocalTime
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.UUID

enum class SupportEvent(val key: String) {
    ExchangeStory("exchangeStory"), WelcomeMessage("welcomeMessage"), AddFriend("addFriend")
}

class UserDefaultsManager(private val db: SharedPreferences) {
    fun getCurrentUser(): User = synchronized(db) {
        val stored = db.getString("userID", null)?.let {
            try { UUID.fromString(it) } catch (_: IllegalArgumentException) { null }
        }
        if (stored == null) {
            restoreUser(UUID.randomUUID(), "", "")
        } else {
            User(stored, db.getString("userName", "").orEmpty(), db.getString("userColor", "").orEmpty())
        }
    }

    fun editUser(name: String, color: String): User = synchronized(db) {
        restoreUser(getCurrentUser().id, name, color)
    }

    fun restoreUser(id: UUID, name: String, color: String): User = synchronized(db) {
        db.edit().putString("userID", id.toString()).putString("userName", name)
            .putString("userColor", color).apply()
        User(id, name, color)
    }

    fun isShowSupportEvent(event: SupportEvent) = db.getBoolean(event.key, false)

    fun setShowSupportEvent(event: SupportEvent) {
        db.edit().putBoolean(event.key, true).apply()
    }

    data class NoteDraft(
        val title: String?,
        val text: String,
        val date: Instant,
        val friendIDs: List<UUID>
    ) {
        val isEmpty: Boolean get() = title.isNullOrBlank() && text.isBlank() && friendIDs.isEmpty()
    }

    fun saveNoteDraft(draft: NoteDraft) {
        val data = JSONObject()
            .put("title", draft.title)
            .put("text", draft.text)
            .put("date", draft.date.toString())
            .put("friendIDs", JSONArray(draft.friendIDs.map(UUID::toString)))
        db.edit().putString("noteDraft", data.toString()).apply()
    }

    fun loadNoteDraft(): NoteDraft? {
        val json = db.getString("noteDraft", null) ?: return null
        return try {
            val data = JSONObject(json)
            val ids = data.getJSONArray("friendIDs")
            NoteDraft(
                title = if (data.isNull("title")) null else data.getString("title"),
                text = data.getString("text"),
                date = Instant.parse(data.getString("date")),
                friendIDs = List(ids.length()) { UUID.fromString(ids.getString(it)) }
            )
        } catch (_: JSONException) {
            null
        } catch (_: DateTimeParseException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    fun clearNoteDraft() {
        db.edit().remove("noteDraft").apply()
    }

    var memoriesLastViewedDate: Instant?
        get() = db.getString("memoriesLastViewedDate", null)?.let(Instant::parse)
        set(value) { db.edit().putString("memoriesLastViewedDate", value?.toString()).apply() }

    var reminder: DailyReminder
        get() = DailyReminder(
            isNotificationsEnabled, isDailyReminderEnabled, LocalTime.of(dailyReminderHour, dailyReminderMinute)
        )
        set(value) {
            db.edit {
                putBoolean("notificationsEnabled", value.notificationsEnabled)
                putBoolean("dailyReminderEnabled", value.dailyEnabled)
                putInt("dailyReminderHour", value.time.hour)
                putInt("dailyReminderMinute", value.time.minute)
            }
        }

    var notificationPermissionRequested: Boolean
        get() = db.getBoolean("notificationPermissionRequested", false)
        set(value) { db.edit { putBoolean("notificationPermissionRequested", value) } }

    var scheduledReminder: Long
        get() = db.getLong("scheduledReminder", 0L)
        set(value) { db.edit { putLong("scheduledReminder", value) } }

    var scheduledMemory: Instant?
        get() = db.getLong("scheduledMemory", 0L).takeIf { it > 0 }?.let(Instant::ofEpochMilli)
        set(value) { db.edit { putLong("scheduledMemory", value?.toEpochMilli() ?: 0L) } }

    var lastMemoryReminder: Instant?
        get() = db.getLong("lastMemoryReminder", 0L).takeIf { it > 0 }?.let(Instant::ofEpochMilli)
        set(value) { db.edit { putLong("lastMemoryReminder", value?.toEpochMilli() ?: 0L) } }

    var lastReminderDay: LocalDate?
        get() = db.getString("lastReminderDay", null)?.let(LocalDate::parse)
        set(value) { db.edit { putString("lastReminderDay", value?.toString()) } }

    var isNotificationsEnabled: Boolean
        get() = db.getBoolean("notificationsEnabled", false)
        set(value) { db.edit().putBoolean("notificationsEnabled", value).apply() }

    var isDailyReminderEnabled: Boolean
        get() = db.getBoolean("dailyReminderEnabled", false)
        set(value) { db.edit().putBoolean("dailyReminderEnabled", value).apply() }

    var isMemoryReminderEnabled: Boolean
        get() = db.getBoolean("memoryReminderEnabled", true)
        set(value) { db.edit().putBoolean("memoryReminderEnabled", value).apply() }

    var dailyReminderHour: Int
        get() = db.getInt("dailyReminderHour", 21)
        set(value) {
            require(value in 0..23)
            db.edit().putInt("dailyReminderHour", value).apply()
        }

    var dailyReminderMinute: Int
        get() = db.getInt("dailyReminderMinute", 0)
        set(value) {
            require(value in 0..59)
            db.edit().putInt("dailyReminderMinute", value).apply()
        }

    var isNotificationPromptShown: Boolean
        get() = db.getBoolean("notificationPromptShown", false)
        set(value) { db.edit().putBoolean("notificationPromptShown", value).apply() }
}
