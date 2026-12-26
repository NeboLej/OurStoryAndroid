package com.nebo.ourstory.UI.NoteScreen

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nebo.ourstory.Extensions.fromHex
import com.nebo.ourstory.R
import com.nebo.ourstory.Resources.Font.Font
import com.nebo.ourstory.Services.LocalColors
import com.nebo.ourstory.Services.LocalL10n
import com.nebo.ourstory.UI.Components.FriendsListModalView
import com.nebo.ourstory.UI.Components.NewNoteToolbar
import com.nebo.ourstory.UI.NoteScreen.NoteScreenAction.*
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private enum class Panel { Friends, Calendar }

@Composable
fun NoteScreen(store: NoteScreenStore) {
    val state = store.state
    val send = store::send
    val strings = LocalL10n.current
    val colors = LocalColors.current
    val ink = colors.textMulticolor
    val focus = LocalFocusManager.current
    val story = remember { FocusRequester() }
    var panel by rememberSaveable { mutableStateOf<Panel?>(null) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, store) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) store.flushDraft()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(store) { if (panel == null) story.requestFocus() }
    BackHandler {
        if (panel != null) panel = null else send(Close)
    }
    val palette = remember(state.selectedFriends) { state.selectedFriends.map { Color.fromHex(it.color) } }
    Column(Modifier.fillMaxSize().background(colors.backgroundFill).safeDrawingPadding()
        .imePadding().padding(horizontal = 12.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { send(Close) },
                enabled = !state.saving,
                modifier = Modifier.size(48.dp).semantics { contentDescription = strings.back }
            ) {
                Canvas(Modifier.size(28.dp)) {
                    val tip = Offset(size.width * 0.30f, center.y)
                    val color = if (state.saving) ink.copy(alpha = 0.4f) else ink
                    drawLine(color, tip, Offset(size.width * 0.67f, size.height * 0.13f), 3.dp.toPx(), StrokeCap.Round)
                    drawLine(color, tip, Offset(size.width * 0.67f, size.height * 0.87f), 3.dp.toPx(), StrokeCap.Round)
                }
            }
            Column(Modifier.weight(1f).padding(end = 4.dp)) {
                Text(if (state.isEditing) strings.editStory else strings.newStory,
                    style = Font.mySemiBold(14), letterSpacing = 2.sp, color = ink)
                Text(state.date.atZone(ZoneId.systemDefault()).format(dateFormat),
                    style = Font.myRegular(12), letterSpacing = 2.sp, color = ink.copy(alpha = 0.7f))
            }
            Text(strings.save, Modifier.testTag("saveNote")
                .clickable(enabled = state.canSave, role = Role.Button) {
                    focus.clearFocus()
                    panel = null
                    send(SaveNote)
                }.border(1.dp, ink.copy(alpha = if (state.canSave) 0.35f else 0.12f), RoundedCornerShape(2.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp), style = Font.mySemiBold(11),
                letterSpacing = 1.5.sp, color = ink.copy(alpha = if (state.canSave) 0.85f else 0.25f))
        }
        HorizontalDivider(color = ink.copy(alpha = 0.15f))
        if (state.saveFailed) Text(stringResource(R.string.note_save_error), color = colors.myAccentColor1)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val textHeight = (maxHeight - 148.dp).coerceAtLeast(92.dp)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                val stripe = when (palette.size) {
                    0 -> Modifier
                    1 -> Modifier.background(palette.first())
                    else -> Modifier.background(Brush.horizontalGradient(palette))
                }
                Spacer(Modifier.fillMaxWidth().height(16.dp).then(stripe))
                BasicTextField(
                    state.title, { send(UpdateTitle(it)) },
                    Modifier.padding(top = 28.dp, bottom = 18.dp).fillMaxWidth().testTag("noteTitle")
                        .onFocusChanged { if (it.isFocused) panel = null },
                    enabled = !state.saving, maxLines = 4,
                    textStyle = Font.myMedium(20).copy(color = ink.copy(alpha = 0.88f)),
                    cursorBrush = SolidColor(colors.myPrimatyMulticolor),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { story.requestFocus() })
                ) { field ->
                    Box {
                        if (state.title.isEmpty()) Row(Modifier.fillMaxWidth()) {
                            Text(strings.storyTitlePlaceholder, Modifier.weight(1f),
                                style = Font.myRegular(17), color = ink.copy(alpha = 0.32f))
                            Text("✎", fontSize = 22.sp, color = ink.copy(alpha = 0.32f))
                        }
                        field()
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(strings.textLabel, Modifier.weight(1f), style = Font.mySemiBold(11),
                        letterSpacing = 2.sp, color = ink)
                    if (state.count > 0) Text(strings.charCount(state.count),
                        style = Font.myRegular(14), color = ink)
                }
                BasicTextField(
                    state.text, { send(UpdateStoryText(it)) },
                    Modifier.fillMaxWidth().heightIn(min = textHeight).testTag("noteText")
                        .focusRequester(story).onFocusChanged { if (it.isFocused) panel = null },
                    enabled = !state.saving,
                    textStyle = Font.myMedium(16).copy(color = ink.copy(alpha = 0.7f)),
                    cursorBrush = SolidColor(colors.myPrimatyMulticolor),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                ) { field ->
                    Box(Modifier.padding(top = 8.dp)) {
                        if (state.text.isEmpty()) Text(strings.storyPlaceholder,
                            style = Font.myRegular(17), color = ink.copy(alpha = 0.32f))
                        field()
                    }
                }
            }
            if (panel == Panel.Friends) {
                Box(Modifier.matchParentSize().clickable(indication = null, interactionSource = null) { panel = null })
                Box(Modifier.align(Alignment.BottomCenter)) {
                    FriendsListModalView(state.allFriends, state.selectedFriends,
                        onSelect = { send(SelectFriend(it)) }, onExit = { panel = null }, onAddFriend = null)
                }
            }
        }
        if (panel == null) EditorHint(state, send)
        NewNoteToolbar(palette, onAddFriend = {
            focus.clearFocus()
            panel = if (panel == Panel.Friends) null else Panel.Friends
        }, onCalendar = {
            focus.clearFocus()
            panel = Panel.Calendar
        })
    }
    if (panel == Panel.Calendar) {
        NoteDatePicker(state.date, onDismiss = { panel = null }) {
            send(SelectDate(it))
            panel = null
        }
    }
}

private val dateFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy")

@Composable
private fun ColumnScope.EditorHint(state: NoteScreenState, send: (NoteScreenAction) -> Unit) {
    val ink = LocalColors.current.textMulticolor
    val strings = LocalL10n.current
    val friend = state.suggestedFriend
    AnimatedVisibility(state.isShowDraftHint || friend != null, Modifier.align(Alignment.CenterHorizontally)) {
        Row(Modifier.background(ink.copy(alpha = 0.06f), CircleShape)
            .border(0.5.dp, ink.copy(alpha = 0.12f), CircleShape)
            .clickable { send(if (state.isShowDraftHint) ClearDraft else AcceptSuggestion) }
            .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            if (state.isShowDraftHint) {
                Text(strings.draftRestoredClear, style = Font.myMedium(13), color = ink)
            } else if (friend != null) {
                Box(Modifier.size(14.dp).background(Color.fromHex(friend.color), CircleShape))
                Text(strings.tagFriend(friend.name), Modifier.padding(start = 8.dp),
                    style = Font.myMedium(13), color = ink)
            }
        }
    }
}
