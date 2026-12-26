package com.nebo.ourstory.UI.Components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import com.nebo.ourstory.Extensions.fromHex
import com.nebo.ourstory.Models.Note
import com.nebo.ourstory.Models.NoteFilter
import com.nebo.ourstory.Resources.Font.Font
import com.nebo.ourstory.Services.LocalColors
import com.nebo.ourstory.Services.LocalL10n
import com.nebo.ourstory.UI.NoteListScreen.NoteListScreenAction
import com.nebo.ourstory.UI.NoteListScreen.NoteListScreenAction.*
import com.nebo.ourstory.UI.NoteListScreen.NoteListScreenStore
import com.nebo.ourstory.UI.NoteListScreen.NoteSelection
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun NoteListContent(
    store: NoteListScreenStore,
    isShowDate: Boolean,
    modifier: Modifier = Modifier,
    filter: NoteFilter = store.filter,
    onEdit: ((Note) -> Unit)? = null,
    onAddFriend: (() -> Unit)? = null
) {
    // Keep the outgoing day visible until its transition ends, without sharing selection.
    val active = filter == store.filter
    val state = if (active) store.state else remember(store, filter) { store.stateFor(filter) }
    val selection = if (active) store.selection else null
    val colors = LocalColors.current
    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) { DateTimeFormatter.ofPattern("d MMMM / EEEE", locale) }
    val send: (NoteListScreenAction) -> Unit = if (active) store::send else { _ -> }
    BackHandler(enabled = selection != null) { send(Dismiss) }
    BoxWithConstraints(modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        val panelWidth = minOf(160.dp, maxWidth * 0.45f)
        key(filter) {
            LazyColumn(
                Modifier.fillMaxSize().pointerInput(store, selection) {
                    if (selection != null) detectTapGestures { send(Dismiss) }
                },
                contentPadding = PaddingValues(bottom = 200.dp)
            ) {
                state.groupedNotes.forEachIndexed { index, group ->
                    if (isShowDate) {
                        item(key = "date-$index-${group.date}") {
                            Text(group.date.format(dateFormat),
                                Modifier.padding(start = 4.dp, top = 20.dp, bottom = 4.dp),
                                color = colors.textMulticolor.copy(alpha = 0.5f), style = Font.myMedium(14))
                        }
                    }
                    itemsIndexed(group.notes, key = { position, note ->
                        if (filter.preservesOrder) "$index-$position-${note.id}" else note.id
                    }) { _, note ->
                        NoteRow(note, panelWidth, selection?.takeIf { it.id == note.id }, send, onEdit)
                    }
                }
            }
        }
        val note = if (active) store.friendsNote else null
        if (note != null) {
            Box(Modifier.matchParentSize().clickable(
                interactionSource = null, indication = null, onClick = { send(Dismiss) }
            ))
        }
        AnimatedContent(
            targetState = note, contentKey = { it?.id },
            modifier = Modifier.align(Alignment.BottomCenter),
            label = "Friend picker",
            transitionSpec = {
                (scaleIn(initialScale = 0.75f) + fadeIn()) togetherWith (scaleOut(targetScale = 0.75f) + fadeOut())
            }
        ) { current ->
            if (current == null) {
                Spacer(Modifier.size(0.dp))
                return@AnimatedContent
            }
            FriendsListModalView(
                state.allFriends, current.friends,
                onSelect = { send(UpdateFriendInNote(it.id)) },
                onExit = { send(Dismiss) }, onAddFriend = onAddFriend
            )
        }
    }
}

@Composable
private fun NoteRow(
    note: Note, panelWidth: Dp, selection: NoteSelection?, send: (NoteListScreenAction) -> Unit,
    onEdit: ((Note) -> Unit)?
) {
    val menu = selection is NoteSelection.Menu
    val friends = selection is NoteSelection.Friends
    val colors = LocalColors.current
    val strings = LocalL10n.current
    val ink = colors.textMulticolor
    val owner = note.owner
    val menuProgress by animateFloatAsState(
        if (menu) 1f else 0f, tween(340), label = "Note menu"
    )
    val friendsProgress by animateFloatAsState(
        if (friends) 1f else 0f, tween(340), label = "Note friends"
    )
    // Keep both outlines outside the changing text width. Only the row height follows wrapping.
    val frame = if (owner == null) {
        Modifier.animatedSelectionBorder((menuProgress + friendsProgress).coerceIn(0f, 1f))
            .padding(vertical = 10.dp)
    } else {
        Modifier.padding(vertical = 10.dp)
            .animatedSelectionBorder(menuProgress, ink.copy(alpha = 0.5f))
            .wavyLine(Color.fromHex(owner.color), menuProgress)
    }
    Row(Modifier.fillMaxWidth().then(frame)
        .animateContentSize(spring(dampingRatio = 1f, stiffness = 650f))
        .height(IntrinsicSize.Min)) {
        if (owner == null && friendsProgress < 1f) {
            val palette = remember(note.friends) { note.friends.map { Color.fromHex(it.color) } }
            val bar = Modifier.width((16.dp - 12.dp * menuProgress) * (1f - friendsProgress))
                .fillMaxHeight().padding(vertical = 8.dp * menuProgress)
            if (palette.isEmpty()) Spacer(bar)
            else Box(bar.background(Brush.verticalGradient(if (palette.size == 1) palette + palette else palette))
                .semantics { contentDescription = strings.friends }
                .clickable { send(SelectFriendsNote(note.id)) })
        }
        if (friendsProgress > 0f) {
            Column(Modifier.revealPanel(panelWidth, friendsProgress).clickable { send(Dismiss) }.padding(8.dp)) {
                note.friends.forEach { friend ->
                    val color = Color.fromHex(friend.color)
                    Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(20.dp).border(2.dp, color, CircleShape)
                            .background(if (note.isSynced(friend)) color else Color.Transparent, CircleShape))
                        Text(friend.name, Modifier.padding(start = 8.dp), style = Font.myRegular(14), color = ink)
                    }
                }
            }
        }
        Row(Modifier.weight(1f).fillMaxHeight().testTag("note-${note.id}")
            .clickable(interactionSource = null, indication = null) { send(SelectMenuNote(note.id)) }
            .then(if (owner != null) Modifier.padding(
                start = 22.dp - 19.dp * menuProgress, top = 8.dp, bottom = 8.dp, end = 8.dp
            ) else Modifier)) {
            Column(Modifier.weight(1f).padding(horizontal = if (owner == null) 16.dp else 8.dp)) {
                note.title?.takeIf { it.isNotEmpty() }?.let {
                    Text(it, Modifier.padding(bottom = 8.dp), color = ink, style = Font.mySemiBold(16))
                }
                Text(note.text, color = ink, style = Font.myRegular(16))
                if (owner != null) {
                    Row(Modifier.align(Alignment.End).padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(16.dp).background(Color.fromHex(owner.color), CircleShape)
                            .border(1.dp, ink, CircleShape))
                        Text(owner.name, Modifier.padding(horizontal = 6.dp),
                            color = ink.copy(alpha = 0.6f), style = Font.myRegular(14))
                    }
                } else if (note.isSyncedWithAllFriends) {
                    if (menu) Spacer(Modifier.weight(1f))
                    Text("✓", Modifier.align(Alignment.End).padding(top = 8.dp),
                        color = colors.myPrimaryColor, style = Font.mySemiBold(11))
                }
            }
        }
        if (menuProgress > 0f) {
            Column(Modifier.revealPanel(panelWidth, menuProgress)
                .background(Color.Black.copy(alpha = 0.2f)).padding(start = 1.dp)
                .background(colors.backgroundFill).padding(8.dp)) {
                if (owner == null) {
                    MenuAction(MenuIcon.Edit, strings.editAction, onEdit?.let { { it(note) } })
                    MenuAction(MenuIcon.Tag, strings.tagFriendAction) { send(ToggleFriendsList) }
                }
                MenuAction(MenuIcon.Delete, strings.deleteAction) { send(DeleteNote(note.id)) }
                Spacer(Modifier.weight(1f))
                Text(note.date.atZone(ZoneId.systemDefault()).format(timeFormat),
                    Modifier.align(Alignment.End).padding(end = 12.dp),
                    color = ink.copy(alpha = 0.5f), style = Font.myItalic(12))
            }
        }
    }
}

// Reserve only the visible width, but keep the labels laid out at their full width.
private fun Modifier.revealPanel(width: Dp, progress: Float) =
    width(width * progress).clipToBounds()
        .wrapContentWidth(Alignment.Start, unbounded = true)
        .width(width).fillMaxHeight().graphicsLayer { alpha = progress }

private enum class MenuIcon { Edit, Tag, Delete }

private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

@Composable
private fun MenuAction(symbol: MenuIcon, title: String, onClick: (() -> Unit)?) {
    val ink = LocalColors.current.textMulticolor
    Row(Modifier.fillMaxWidth().clickable(enabled = onClick != null, role = Role.Button) { onClick?.invoke() }
        .padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.padding(end = 12.dp).size(14.dp)) {
            val color = ink.copy(alpha = 0.6f)
            scale(size.width / 16f, pivot = Offset.Zero) {
                fun line(x: Int, y: Int, endX: Int, endY: Int) = drawLine(
                    color, Offset(x.toFloat(), y.toFloat()), Offset(endX.toFloat(), endY.toFloat()),
                    1.4f, StrokeCap.Round
                )
                when (symbol) {
                    MenuIcon.Delete -> {
                        line(2, 4, 14, 4)
                        line(6, 2, 10, 2)
                        line(3, 5, 4, 14)
                        line(13, 5, 12, 14)
                        line(4, 14, 12, 14)
                        line(7, 7, 7, 11)
                        line(9, 7, 9, 11)
                    }
                    MenuIcon.Tag -> {
                        drawCircle(color, 2.8f, Offset(6f, 5f), style = Stroke(1.4f))
                        drawArc(color, 180f, 180f, false, Offset(1f, 10f),
                            androidx.compose.ui.geometry.Size(10f, 8f), style = Stroke(1.4f))
                        line(13, 6, 13, 10)
                        line(11, 8, 15, 8)
                    }
                    MenuIcon.Edit -> {
                        line(2, 14, 3, 10)
                        line(2, 14, 6, 13)
                        line(3, 10, 12, 1)
                        line(6, 13, 15, 4)
                        line(12, 1, 15, 4)
                        line(10, 3, 13, 6)
                    }
                }
            }
        }
        Text(title, color = ink.copy(alpha = if (onClick == null) 0.5f else 1f), style = Font.myMedium(13))
    }
}
