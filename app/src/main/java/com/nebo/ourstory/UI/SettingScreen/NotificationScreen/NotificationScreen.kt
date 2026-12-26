package com.nebo.ourstory.UI.SettingScreen.NotificationScreen

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nebo.ourstory.App.AppCoordinator
import com.nebo.ourstory.Resources.Font.Font
import com.nebo.ourstory.Services.LocalColors
import com.nebo.ourstory.Services.LocalL10n
import com.nebo.ourstory.UI.Components.BackButton
import com.nebo.ourstory.UI.SettingScreen.*
import com.nebo.ourstory.UI.SettingScreen.NotificationScreen.NotificationScreenAction.*
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
internal fun NotificationHost(store: NotificationScreenStore, coordinator: AppCoordinator) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, store) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) store.send(CheckSystemPermission)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    var launched by rememberSaveable { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        launched = false
        store.send(PermissionResult)
    }
    LaunchedEffect(store.state.requesting) {
        if (store.state.requesting && !launched && Build.VERSION.SDK_INT >= 33) {
            launched = true
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    if (coordinator.showNotificationPrompt && store.state.isSystemDenied) {
        LaunchedEffect(coordinator) { coordinator.showNotificationPrompt = false }
    } else if (coordinator.showNotificationPrompt) {
        val strings = LocalL10n.current
        val dismiss = { coordinator.showNotificationPrompt = false }
        AlertDialog(onDismissRequest = dismiss,
            title = { Text(strings.notificationPromptTitle, style = Font.mySemiBold(20)) },
            text = { Text(strings.notificationPromptMessage, style = Font.myRegular(16)) },
            confirmButton = {
                TextButton(onClick = {
                    dismiss()
                    store.send(AcceptPrompt)
                }) { Text(strings.enableNotifications) }
            },
            dismissButton = { TextButton(onClick = dismiss) { Text(strings.notNow) } })
    }
}

@Composable
fun NotificationScreen(store: NotificationScreenStore) {
    val state = store.state
    val reminder = state.reminder
    val colors = LocalColors.current
    val ink = colors.textMulticolor
    val strings = LocalL10n.current
    val context = LocalContext.current
    val back = { store.send(Back) }
    BackHandler(onBack = back)
    var choosing by rememberSaveable { mutableStateOf(false) }
    val use24 = DateFormat.is24HourFormat(context)
    if (choosing && reminder.active) {
        DisposableEffect(context, use24) {
            val dialog = TimePickerDialog(context, { _, h, m ->
                store.send(ChangeReminderTime(LocalTime.of(h, m)))
            }, reminder.time.hour, reminder.time.minute, use24)
            dialog.setOnDismissListener { choosing = false }
            dialog.show()
            onDispose {
                dialog.setOnDismissListener(null)
                dialog.dismiss()
            }
        }
    }
    Column(Modifier.fillMaxSize().background(colors.backgroundFill).safeDrawingPadding()) {
        BackButton(onBack = back)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(strings.notifications, Modifier.padding(horizontal = 8.dp), style = Font.mySemiBold(32), color = ink)
            if (state.isSystemDenied) {
                val shape = RoundedCornerShape(8.dp)
                val accent = colors.myAccentColor1
                Column(Modifier.fillMaxWidth().background(accent.copy(alpha = 0.1f), shape)
                    .border(0.5.dp, accent.copy(alpha = 0.7f), shape).padding(12.dp)) {
                    Row {
                        Text("!", Modifier.width(26.dp), color = accent, style = Font.mySemiBold(18))
                        Text(strings.notificationDeniedMessage, style = Font.myRegular(16), color = ink.copy(alpha = 0.85f))
                    }
                    Box(Modifier.padding(start = 26.dp, top = 12.dp)) {
                        ProfileAction(strings.notificationOpenSettings) { context.startActivity(store.settingsIntent) }
                    }
                }
            } else Spacer(Modifier.height(0.dp))
            ToggleRow(Glyph.Bell, strings.notificationsEnabled, reminder.notificationsEnabled,
                !state.requesting && !state.isSystemDenied, "notificationsEnabled") { store.send(ToggleNotifications(it)) }
            HorizontalDivider(Modifier.padding(start = 40.dp), 0.5.dp, ink.copy(alpha = 0.15f))
            ToggleRow(Glyph.Pencil, strings.dailyReminderEnabled, reminder.dailyEnabled,
                reminder.notificationsEnabled, "dailyReminderEnabled") { store.send(ToggleDailyReminder(it)) }
            val locale = LocalConfiguration.current.locales[0]
            val format = remember(locale, use24) { DateTimeFormatter.ofPattern(if (use24) "HH:mm" else "h:mm a", locale) }
            Row(Modifier.fillMaxWidth().testTag("reminderTime").alpha(if (reminder.active) 1f else 0.35f)
                .clickable(enabled = reminder.active, role = Role.Button) { choosing = true }
                .padding(start = 40.dp, end = 4.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(strings.reminderTime, Modifier.weight(1f), style = Font.myRegular(16), color = ink)
                Text(reminder.time.format(format), Modifier.background(colors.calendarCell, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp), style = Font.myMedium(16), color = ink)
            }
            HorizontalDivider(Modifier.padding(start = 40.dp), 0.5.dp, ink.copy(alpha = 0.15f))
            ToggleRow(Glyph.Sparkles, strings.memoryReminderEnabled, state.memoryEnabled,
                reminder.notificationsEnabled, "memoryReminderEnabled", strings.memoryReminderFrequency) {
                store.send(ToggleMemoryReminder(it))
            }
            HorizontalDivider(Modifier.padding(start = 40.dp), 0.5.dp, ink.copy(alpha = 0.15f))
        }
    }
}

@Composable
private fun ToggleRow(icon: Glyph, title: String, checked: Boolean, enabled: Boolean, tag: String, subtitle: String? = null, change: (Boolean) -> Unit) {
    val colors = LocalColors.current
    val ink = colors.textMulticolor
    Row(Modifier.fillMaxWidth().testTag(tag).toggleable(checked, enabled = enabled, role = Role.Switch,
        onValueChange = change).heightIn(min = 48.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(24.dp), contentAlignment = Alignment.Center) {
            Symbol(icon, ink.copy(alpha = if (enabled) 0.7f else 0.25f))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = Font.myRegular(16), color = ink.copy(alpha = if (enabled) 1f else 0.35f))
            if (subtitle != null) Text(subtitle, style = Font.myRegular(13), color = ink.copy(alpha = if (enabled) 0.6f else 0.25f))
        }
        Switch(checked, onCheckedChange = null, enabled = enabled,
            colors = SwitchDefaults.colors(checkedTrackColor = colors.myPrimaryColor, checkedThumbColor = colors.titleDarkColor))
    }
}
