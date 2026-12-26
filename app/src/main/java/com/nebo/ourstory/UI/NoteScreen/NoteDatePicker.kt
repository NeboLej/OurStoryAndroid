package com.nebo.ourstory.UI.NoteScreen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.nebo.ourstory.Services.LocalL10n
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

// Material encodes a calendar day as UTC midnight, independent of the user's time zone.
internal fun pickerDay(date: LocalDate): Long = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

internal fun noteInstant(day: Long, hour: Int, minute: Int, zone: ZoneId): Instant =
    Instant.ofEpochMilli(day).atZone(ZoneOffset.UTC).toLocalDate()
        .atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteDatePicker(date: Instant, onDismiss: () -> Unit, onSelect: (Instant) -> Unit) {
    val strings = LocalL10n.current
    val local = date.atZone(ZoneId.systemDefault())
    val locale = LocalConfiguration.current.locales[0]
    val initialDay = pickerDay(local.toLocalDate())
    fun calendarState(day: Long, month: Long) = DatePickerState(
        locale = locale, initialSelectedDateMillis = day, initialDisplayedMonthMillis = month,
        yearRange = minOf(1900, local.year)..maxOf(2100, local.year)
    )
    val calendar = rememberSaveable(date, locale, saver = listSaver<DatePickerState, Long>(
        save = { listOf(it.selectedDateMillis ?: initialDay, it.displayedMonthMillis) },
        restore = { calendarState(it[0], it[1]) }
    )) { calendarState(initialDay, initialDay) }
    val time = rememberTimePickerState(local.hour, local.minute, is24Hour = true)
    var choosingTime by rememberSaveable { mutableStateOf(false) }
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(enabled = calendar.selectedDateMillis != null, onClick = {
                if (choosingTime) {
                    val day = calendar.selectedDateMillis ?: return@TextButton
                    onSelect(noteInstant(day, time.hour, time.minute, local.zone))
                } else choosingTime = true
            }) { Text(if (choosingTime) strings.save else strings.continueAction) }
        },
        dismissButton = {
            TextButton(onClick = { if (choosingTime) choosingTime = false else onDismiss() }) {
                Text(if (choosingTime) strings.calendar else strings.cancel)
            }
        }
    ) {
        Column(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally) {
            if (choosingTime) TimePicker(time, Modifier.padding(top = 20.dp), layoutType = TimePickerLayoutType.Vertical)
            else DatePicker(calendar, Modifier.heightIn(max = 480.dp), title = null, headline = null, showModeToggle = false)
        }
    }
}
