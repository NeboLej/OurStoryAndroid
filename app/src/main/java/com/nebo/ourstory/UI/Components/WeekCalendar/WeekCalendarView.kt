package com.nebo.ourstory.UI.Components.WeekCalendar

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.nebo.ourstory.Resources.Font.Font
import com.nebo.ourstory.Services.LocalColors
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

@Composable
fun WeekCalendarView(
    selectedDate: LocalDate,
    today: LocalDate,
    onSelect: (LocalDate) -> Unit,
    trailing: @Composable () -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    val calendar = remember(locale) { WeekCalendar(locale) }
    val selectedPage = calendar.pageFor(selectedDate)
    key(locale) {
        val pager = rememberPagerState(initialPage = selectedPage) { calendar.pageCount }
        var previousSelection by rememberSaveable { mutableLongStateOf(selectedDate.toEpochDay()) }
        LaunchedEffect(selectedDate) {
            if (previousSelection != selectedDate.toEpochDay()) {
                previousSelection = selectedDate.toEpochDay()
                val distance = abs(pager.currentPage - selectedPage)
                if (distance > 2) pager.scrollToPage(selectedPage)
                else if (distance > 0) pager.animateScrollToPage(selectedPage, animationSpec = tween(300))
            }
        }

        Column(Modifier.fillMaxWidth().testTag("weekCalendar")) {
            Row(
                Modifier.fillMaxWidth().padding(start = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val title = remember(calendar, pager.currentPage) { calendar.monthTitle(pager.currentPage) }
                Crossfade(title, Modifier.weight(1f), tween(200), label = "Month") {
                    Text(it, style = Font.mySemiBold(22), color = LocalColors.current.textMulticolor)
                }
                trailing()
            }
            HorizontalPager(
                state = pager,
                modifier = Modifier.fillMaxWidth().testTag("weekPager")
            ) { page ->
                val start = calendar.startOfWeek(page)
                Row(Modifier.fillMaxWidth().selectableGroup()) {
                    repeat(7) { index ->
                        val date = start.plusDays(index.toLong())
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            DayCell(calendar, date, date == selectedDate, date == today) { onSelect(date) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    calendar: WeekCalendar,
    date: LocalDate,
    selected: Boolean,
    today: Boolean,
    onSelect: () -> Unit
) {
    val colors = LocalColors.current
    val shape = RoundedCornerShape(24.dp)
    val background by animateColorAsState(
        when {
            selected -> colors.myPrimaryColor
            today -> Color.Black.copy(alpha = 0.6f)
            else -> Color.Transparent
        },
        animationSpec = tween(400, easing = LinearEasing), label = "Day background"
    )
    val ink by animateColorAsState(
        when {
            selected -> Color.Black
            today -> Color.White
            else -> colors.textMulticolor
        },
        animationSpec = tween(400, easing = LinearEasing), label = "Day text"
    )
    val font = if (selected) Font.mySemiBold(14) else Font.myMedium(14)
    val weekday = remember(calendar, date) { calendar.weekday(date) }
    val description = remember(calendar, date) { calendar.description(date) }
    Column(
        modifier = Modifier.width(48.dp).heightIn(min = 65.dp).padding(0.5.dp)
            .clip(shape).background(background).border(1.dp, Color.Black, shape)
            .testTag("day-$date").semantics { contentDescription = description }
            .selectable(selected, role = Role.RadioButton, onClick = onSelect),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(date.dayOfMonth.toString(), style = font, color = ink, maxLines = 1)
        Text(weekday, style = font, color = ink, maxLines = 1)
    }
}

@Composable
internal fun rememberToday(): LocalDate = rememberLocalDay().first

@Composable
internal fun rememberLocalDay(): Pair<LocalDate, ZoneId> {
    val context = LocalContext.current
    var today by remember { mutableStateOf(LocalDate.now() to ZoneId.systemDefault()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        today = LocalDate.now() to ZoneId.systemDefault()
    }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                today = LocalDate.now() to ZoneId.systemDefault()
            }
        }
        val filter = IntentFilter(Intent.ACTION_DATE_CHANGED).apply {
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { context.unregisterReceiver(receiver) }
    }
    return today
}
