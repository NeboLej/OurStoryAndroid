package com.nebo.ourstory.UI.CalendarScreen

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nebo.ourstory.Extensions.fromHex
import com.nebo.ourstory.Models.BaseDate
import com.nebo.ourstory.Models.NoteFilter
import com.nebo.ourstory.Resources.Font.Font
import com.nebo.ourstory.Services.LocalColors
import com.nebo.ourstory.Services.LocalL10n
import com.nebo.ourstory.UI.CalendarScreen.CalendarScreenAction.*
import com.nebo.ourstory.UI.Components.BackButton
import com.nebo.ourstory.UI.Components.NoteListContent
import com.nebo.ourstory.UI.Components.StringSwipe.stringSwipe
import com.nebo.ourstory.UI.Components.WeekCalendar.rememberToday
import com.nebo.ourstory.UI.NoteListScreen.NoteListScreenStore
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import kotlinx.coroutines.launch

private const val collapsed = 0.58f
private const val expanded = 0.92f

@Composable
fun CalendarScreen(store: CalendarScreenStore) {
    val colors = LocalColors.current
    val state = store.state
    val notes = store.selectedNotes
    val date = state.selectedDate
    val panelDate = date?.takeIf { notes.isNotEmpty() }
    val today = rememberToday()
    val close = { store.send(CloseNotePanel) }
    val back = { store.send(Back) }
    BackHandler { if (date != null) close() else back() }
    Column(Modifier.fillMaxSize().background(colors.backgroundFill).safeDrawingPadding()) {
        BackButton(onBack = back)
        BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
            val height = maxHeight
            val density = LocalDensity.current
            val pixels = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            var target by rememberSaveable(date) { mutableFloatStateOf(collapsed) }
            var drag by remember { mutableStateOf<Float?>(null) }
            val animated by animateFloatAsState(
                drag ?: if (panelDate != null) target else 0f,
                animationSpec = tween(if (drag == null) 300 else 0), label = "Calendar panel"
            )
            val fraction = drag ?: animated
            val gap = 8.dp * (fraction / collapsed).coerceIn(0f, 1f)
            Column(Modifier.fillMaxSize().padding(bottom = height * fraction + gap)
                .clip(RoundedCornerShape(bottomStart = gap * 2.5f, bottomEnd = gap * 2.5f))
                .background(colors.backgroundFill)) {
                Weekdays()
                MonthList(store, today) {
                    target = collapsed
                    drag = null
                    store.send(SelectDate(it))
                }
            }
            AnimatedContent(
                targetState = panelDate, contentKey = { it != null },
                modifier = Modifier.align(Alignment.BottomCenter),
                transitionSpec = { (fadeIn(tween(160)) togetherWith fadeOut(tween(160))).using(null) },
                label = "Calendar notes"
            ) { selected ->
                if (selected == null) Spacer(Modifier.size(0.dp))
                else key(selected) {
                    val owner = rememberViewModelStoreOwner()
                    val list = viewModel<NoteListScreenStore>(viewModelStoreOwner = owner) {
                        store.createNoteListStore(NoteFilter.ByDate(BaseDate(selected)))
                    }
                    val handle = Modifier.draggable(
                        orientation = Orientation.Vertical,
                        state = rememberDraggableState { delta ->
                            drag = ((drag ?: fraction) - delta / pixels).coerceIn(0.05f, expanded)
                        },
                        onDragStarted = { drag = fraction },
                        onDragStopped = { velocity ->
                            val distance = ((drag ?: target) - target) * pixels / density.density
                            val speed = velocity / density.density
                            when {
                                distance > 40f || speed < -500f -> target = expanded
                                distance < -40f || speed > 500f ->
                                    if (target == expanded) target = collapsed else close()
                                else -> target = if ((drag ?: target) > 0.5f) expanded else collapsed
                            }
                            drag = null
                        }
                    )
                    Column(Modifier.fillMaxWidth().height(height * fraction)
                        .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                        .background(colors.backgroundFill).testTag("calendarPanel")) {
                        PanelHeader(selected, list.state.notes.size, handle, close)
                        HorizontalDivider(color = colors.textMulticolor.copy(alpha = 0.08f))
                        NoteListContent(list, isShowDate = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun Weekdays() {
    val locale = LocalConfiguration.current.locales[0]
    val ink = LocalColors.current.textMulticolor.copy(alpha = 0.5f)
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        DayOfWeek.entries.forEach { day ->
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text(day.getDisplayName(TextStyle.SHORT, locale), color = ink, style = Font.myMedium(12))
            }
        }
    }
}

@Composable
private fun MonthList(store: CalendarScreenStore, today: LocalDate, onSelect: (LocalDate) -> Unit) {
    val state = store.state
    val list = rememberLazyListState(state.indexOf(YearMonth.from(state.selectedDate ?: today)))
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val notes = store.notesByDate
    val profile = store.profileColor
    LaunchedEffect(state.selectedDate) {
        val selected = state.selectedDate ?: return@LaunchedEffect
        if (store.selectedNotes.isNotEmpty()) kotlinx.coroutines.delay(200)
        list.animateScrollToItem(store.state.indexOf(YearMonth.from(selected)))
    }
    val swipe = Modifier.stringSwipe(enabled = true, vertical = true, canPull = { offset ->
        if (offset < 0) !list.canScrollBackward && state.first > YearMonth.of(1, 1)
        else !list.canScrollForward && state.last < YearMonth.of(9999, 12)
    }) { offset ->
        if (offset > 0) store.send(LoadNextMonths)
        else {
            val previousFirst = state.first
            store.send(LoadPreviousMonths)
            // Anchor the previously visible month, then expose a small part of the one above it.
            list.requestScrollToItem(store.state.indexOf(previousFirst))
            scope.launch {
                withFrameNanos { }
                val info = list.layoutInfo
                val item = info.visibleItemsInfo.firstOrNull { it.key == previousFirst.toString() }
                if (item != null && item.size < info.viewportSize.height) {
                    val reveal = minOf(with(density) { 100.dp.toPx() }, (info.viewportSize.height - item.size).toFloat())
                    list.animateScrollBy(-reveal, tween(350))
                }
            }
        }
    }
    Box(Modifier.fillMaxSize().then(swipe).pointerInput(store) {
        detectTapGestures { store.send(CloseNotePanel) }
    }) {
        LazyColumn(Modifier.fillMaxSize().testTag("calendarMonths"), state = list,
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)) {
            items(state.count, key = { state.first.plusMonths(it.toLong()).toString() }) { index ->
                val month = state.first.plusMonths(index.toLong())
                val page = remember(month, notes, profile) { buildMonth(month, notes, profile) }
                MonthSection(page, today, state.selectedDate, onSelect)
            }
        }
    }
}

@Composable
private fun MonthSection(page: CalendarViewMonthData, today: LocalDate, selected: LocalDate?, select: (LocalDate) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) { DateTimeFormatter.ofPattern("LLLL yyyy", locale) }
    val ink = LocalColors.current.textMulticolor
    Column(Modifier.fillMaxWidth().testTag("month-${page.month}"), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 7.dp)) {
            Text(page.month.format(format).replaceFirstChar { it.titlecase(locale) },
                Modifier.weight(1f).alignByBaseline(), style = Font.mySemiBold(18), color = ink)
            if (page.totalNotes > 0) Text(LocalL10n.current.daysAndStories(page.activeDays, page.totalNotes),
                Modifier.alignByBaseline(), style = Font.myRegular(11), color = ink.copy(alpha = 0.4f))
        }
        page.weeks.forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                week.forEach { cell ->
                    val slot = Modifier.weight(1f).height(42.dp)
                    if (cell == null) Spacer(slot)
                    else CalendarDay(cell, cell.date == today, cell.date == selected, slot) { select(cell.date) }
                }
            }
        }
    }
}

@Composable
private fun CalendarDay(cell: CalendarViewCellData, today: Boolean, selected: Boolean, modifier: Modifier, select: () -> Unit) {
    val colors = LocalColors.current
    val shape = RoundedCornerShape(8.dp)
    val fill by animateColorAsState(when {
        selected -> colors.myPrimaryColor
        today -> colors.myAccentColor1
        else -> colors.calendarCell
    }, label = "Calendar day")
    val border = remember(cell.colors) {
        val palette = cell.colors.map { Color.fromHex(it) }
        when (palette.size) {
            0 -> Modifier
            1 -> Modifier.border(1.5.dp, palette.first(), shape)
            else -> Modifier.border(1.5.dp, Brush.sweepGradient(palette + palette.first()), shape)
        }
    }
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) { DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale) }
    val strings = LocalL10n.current
    val label = remember(cell, format, strings) {
        cell.date.format(format) + ", " + strings.entriesCount(cell.noteCount)
    }
    Column(modifier.clip(shape).background(fill).then(border).testTag("calendarDay-${cell.date}")
        .semantics { contentDescription = label }
        .selectable(selected, interactionSource = null, indication = null, role = Role.Button, onClick = select),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically)) {
        val ink = when {
            today || selected -> Color.Black
            cell.noteCount > 0 -> colors.textMulticolor
            else -> colors.textMulticolor.copy(alpha = 0.6f)
        }
        Text(cell.date.dayOfMonth.toString(), style = Font.myMedium(12), color = ink)
        if (cell.dots.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            cell.dots.forEach { dot ->
                val color = if (selected) Color.Black.copy(alpha = 0.7f) else Color.fromHex(dot.color)
                val style = if (dot.outlined) Modifier.border(0.5.dp, color, CircleShape)
                    else Modifier.background(color, CircleShape)
                Spacer(Modifier.size(4.dp).then(style))
            }
        }
    }
}

@Composable
private fun PanelHeader(date: LocalDate, count: Int, modifier: Modifier, close: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) { DateTimeFormatter.ofPattern("d MMMM / EEEE", locale) }
    val ink = LocalColors.current.textMulticolor
    val strings = LocalL10n.current
    Column(modifier.fillMaxWidth().testTag("calendarHandle")) {
        Spacer(Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp, bottom = 8.dp)
            .size(32.dp, 4.dp).background(ink.copy(alpha = 0.15f), CircleShape))
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(date.format(format), style = Font.mySemiBold(15), color = ink)
                Text(strings.entriesCount(count), style = Font.myRegular(12), color = ink.copy(alpha = 0.4f))
            }
            IconButton(onClick = close, modifier = Modifier.size(36.dp)
                .semantics { contentDescription = strings.close }) {
                Box(Modifier.size(28.dp).background(ink.copy(alpha = 0.08f), CircleShape),
                    contentAlignment = Alignment.Center) {
                    Text("×", fontSize = 21.sp, color = ink)
                }
            }
        }
    }
}
