package com.nebo.ourstory.UI.HomeScreen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.Crossfade
import com.nebo.ourstory.UI.Components.StringSwipe.stringSwipe
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nebo.ourstory.Models.BaseDate
import com.nebo.ourstory.Models.NoteFilter
import com.nebo.ourstory.UI.NoteListScreen.NoteListScreenAction
import com.nebo.ourstory.UI.NoteListScreen.NoteListScreenStore
import com.nebo.ourstory.UI.Components.NoteListContent
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.nebo.ourstory.R
import com.nebo.ourstory.Resources.Font.Font
import com.nebo.ourstory.Services.AppLanguage
import com.nebo.ourstory.Services.AppTheme
import com.nebo.ourstory.Services.LocalColors
import com.nebo.ourstory.Services.LocalL10n
import com.nebo.ourstory.Services.LocaleManager
import com.nebo.ourstory.Services.TextFactory
import com.nebo.ourstory.Services.ThemeManager
import com.nebo.ourstory.UI.Components.HomeScreenToolbar
import com.nebo.ourstory.UI.Components.WeekCalendar.WeekCalendarView
import com.nebo.ourstory.UI.Components.WeekCalendar.rememberToday
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(store: HomeScreenStore, themes: ThemeManager, locales: LocaleManager) {
    val state = store.state
    val filter = NoteFilter.ByDate(BaseDate(state.selectedDate))
    val listStore = viewModel<NoteListScreenStore>(key = "homeNotes") { store.createNoteListStore(filter) }
    LaunchedEffect(filter) { listStore.send(NoteListScreenAction.UpdateFilter(filter)) }
    val picking = listStore.filter == filter && listStore.friendsNote != null
    val today = rememberToday()
    val strings = LocalL10n.current
    val textFactory = remember(strings, today) { TextFactory(strings, today) }
    val colors = LocalColors.current
    Column(Modifier.fillMaxSize()) {
        Spacer(
            Modifier.fillMaxWidth().background(colors.myPrimaryColor)
                .windowInsetsTopHeight(WindowInsets.statusBars.union(WindowInsets(top = 70.dp)))
        )
        Box(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(top = 6.dp)) {
            WeekCalendarView(
                selectedDate = state.selectedDate,
                today = today,
                onSelect = { store.send(HomeScreenAction.SelectDate(it)) }
            ) {
                Box {
                    IconButton(onClick = { store.send(HomeScreenAction.ToSettings) }) {
                        Icon(
                            painterResource(R.drawable.ic_settings),
                            contentDescription = LocalL10n.current.settings,
                            tint = colors.myPrimatyMulticolor
                        )
                    }
                    HeaderSettings(state.settingsVisible, themes, locales) {
                        store.send(HomeScreenAction.DismissSettings)
                    }
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth().testTag("dayContent")
            .stringSwipe(enabled = !picking && !state.settingsVisible) {
                store.send(HomeScreenAction.SwipeDate(it))
            }) {
            AnimatedContent(
                targetState = state,
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
                contentKey = { if (it.showEmptyDay) null else it.selectedDate },
                label = "Day",
                transitionSpec = {
                    val days = if (initialState.selectedDate == targetState.selectedDate) 0 else targetState.swipeDays
                    if (days == 0) fadeIn(tween(150)) togetherWith fadeOut(tween(150))
                    else (slideInHorizontally(tween(300)) { it * days } + fadeIn(tween(250))) togetherWith
                        (slideOutHorizontally(tween(300)) { -it * days } + fadeOut(tween(250)))
                }
            ) { page ->
                if (page.showEmptyDay) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyDay(page.selectedDate, textFactory.getEmptyDayText(page.selectedDate))
                    }
                } else {
                    val locale = LocalConfiguration.current.locales[0]
                    val format = remember(locale) { DateTimeFormatter.ofPattern("d MMMM / EEEE", locale) }
                    Column(Modifier.fillMaxSize().windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                    )) {
                        Text(page.selectedDate.format(format),
                            Modifier.padding(start = 12.dp, top = 16.dp, bottom = 20.dp),
                            style = Font.myItalic(14), color = colors.textMulticolor.copy(alpha = 0.6f))
                        NoteListContent(listStore, isShowDate = false,
                            filter = NoteFilter.ByDate(BaseDate(page.selectedDate)),
                            onEdit = { note ->
                                listStore.send(NoteListScreenAction.Dismiss)
                                store.send(HomeScreenAction.ToNote(note))
                            })
                    }
                }
            }
        }
        if (picking) {
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.safeDrawing.union(WindowInsets(bottom = 16.dp))))
        } else HomeScreenToolbar { store.send(HomeScreenAction.ToNote()) }
    }
}

@Composable
private fun EmptyDay(date: LocalDate, caption: String) {
    val colors = LocalColors.current
    val locale = LocalConfiguration.current.locales[0]
    val month = remember(locale) { DateTimeFormatter.ofPattern("MMMM", locale) }
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.day_empty))
    Column(
        Modifier.testTag("emptyDay").verticalScroll(rememberScrollState())
            .padding(horizontal = 42.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.padding(start = 12.dp).size(150.dp), contentAlignment = Alignment.Center) {
            LottieAnimation(
                composition = composition,
                iterations = LottieConstants.IterateForever,
                modifier = Modifier.fillMaxSize().alpha(0.6f)
            )
            Crossfade(date, Modifier.padding(end = 12.dp, top = 20.dp), tween(200), label = "Empty day") {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(it.dayOfMonth.toString().padStart(2, '0'), style = Font.mySemiBold(20), color = colors.myPrimaryColor)
                    Text(it.format(month), style = Font.myRegular(14), color = colors.myPrimaryColor)
                }
            }
        }
        Text(
            caption, style = Font.myRegular(16), textAlign = TextAlign.Center,
            color = colors.textMulticolor.copy(alpha = 0.6f)
        )
    }
}

@Composable
private fun HeaderSettings(
    expanded: Boolean,
    themes: ThemeManager,
    locales: LocaleManager,
    dismiss: () -> Unit
) {
    val strings = LocalL10n.current
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = dismiss,
        containerColor = LocalColors.current.backgroundFill
    ) {
        Text(strings.theme, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = Font.mySemiBold(16))
        AppTheme.entries.forEach { theme ->
            DropdownMenuItem(
                text = { Text(theme.title(strings)) },
                leadingIcon = { RadioButton(selected = theme == themes.currentTheme, onClick = null) },
                onClick = { dismiss(); themes.currentTheme = theme }
            )
        }
        HorizontalDivider()
        Text(strings.languageLabel, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = Font.mySemiBold(16))
        AppLanguage.entries.forEach { language ->
            DropdownMenuItem(
                text = { Text(language.title) },
                leadingIcon = { RadioButton(selected = language == locales.currentLanguage, onClick = null) },
                onClick = { dismiss(); locales.currentLanguage = language }
            )
        }
    }
}
