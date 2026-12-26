package com.nebo.ourstory.UI.FriendScreen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nebo.ourstory.R
import com.nebo.ourstory.Models.Friend
import com.nebo.ourstory.Resources.Font.Font
import com.nebo.ourstory.Services.LocalColors
import com.nebo.ourstory.Services.LocalL10n
import com.nebo.ourstory.UI.Components.*
import com.nebo.ourstory.UI.FriendScreen.FriendScreenAction.*
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun FriendScreen(store: FriendScreenStore) {
    val back = { store.send(Back) }
    BackHandler(onBack = back)
    val state = store.state ?: return
    val draft = state.editing
    val strings = LocalL10n.current
    val colors = LocalColors.current
    var deleting by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(colors.backgroundFill).safeDrawingPadding()
        .imePadding().padding(horizontal = 12.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
            if (draft == null) BackButton(onBack = back)
            else ProfileAction(strings.cancel, !state.saving, back)
            Spacer(Modifier.weight(1f))
            ProfileAction(if (draft == null) strings.edit else strings.save,
                !state.saving && (draft == null || draft.name.isNotBlank())) {
                store.send(if (draft == null) StartEditing else EditFriend)
            }
        }
        key(draft != null) {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 16.dp)) {
                if (draft == null) {
                    FriendDetails(state, store::send)
                } else {
                    FriendForm(strings.editProfileTitle, draft.name, draft.color,
                        onName = { store.send(Name(it)) }, onColor = { store.send(PickColor(it)) })
                    if (draft.user != null) LinkedProfile(draft, store::send)
                }
            }
        }
        if (state.failed) Text(stringResource(R.string.friend_change_error), color = colors.myAccentColor1)
        if (draft != null) Box(Modifier.padding(horizontal = 8.dp, vertical = 16.dp)) {
            FriendButton(strings.deleteFriend, enabled = !state.saving, destructive = true) { deleting = true }
        }
    }
    if (deleting) AlertDialog(
        onDismissRequest = { deleting = false },
        title = { Text(strings.deleteFriendAlertTitle, style = Font.mySemiBold(18)) },
        text = {
            Column {
                TextButton(onClick = { deleting = false; store.send(DeleteFriendWithNotes) }) {
                    Text(strings.deleteFriendAndStories, color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = { deleting = false; store.send(HideFriend) }) {
                    Text(strings.deleteFriendOnly, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = { TextButton(onClick = { deleting = false }) { Text(strings.cancel) } }
    )
}

@Composable
private fun ProfileAction(label: String, enabled: Boolean, click: () -> Unit) {
    val ink = LocalColors.current.textMulticolor
    Text(label, Modifier.clickable(enabled = enabled, role = Role.Button, onClick = click)
        .border(1.dp, ink.copy(alpha = 0.3f)).padding(horizontal = 10.dp, vertical = 7.dp),
        style = Font.mySemiBold(11), letterSpacing = 1.5.sp, color = ink.copy(alpha = if (enabled) 0.85f else 0.3f))
}

@Composable
private fun FriendDetails(state: FriendScreenState, send: (FriendScreenAction) -> Unit) {
    val strings = LocalL10n.current
    val ink = LocalColors.current.textMulticolor
    val friend = state.friend
    Column(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        FriendAvatar(friend.color, 48.dp)
        Text(friend.name.uppercase(), Modifier.padding(top = 12.dp),
            style = Font.myMedium(22), letterSpacing = 1.sp, color = ink,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        friend.user?.takeIf { it.name != friend.name }?.let {
            Text("(${it.name})", style = Font.myRegular(12), color = ink.copy(alpha = 0.5f))
        }
    }
    HorizontalDivider(color = ink.copy(alpha = 0.35f))
    Statistic(strings.sharedStories, state.allStoriesCount.toString(), state.allStoriesCount > 0) { send(ToAllNotes) }
    Statistic(strings.untoldStories, state.notSeenStoriesCount.toString(), state.notSeenStoriesCount > 0) { send(ToUnsentNotes) }
    val lastSync = friend.lastSyncDate?.atZone(ZoneId.systemDefault())?.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
    Statistic(strings.lastSync, lastSync ?: "—")
}

@Composable
private fun Statistic(label: String, value: String, enabled: Boolean = false, onClick: (() -> Unit)? = null) {
    val ink = LocalColors.current.textMulticolor
    val action = if (enabled && onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
    Row(Modifier.fillMaxWidth().then(action).padding(horizontal = 4.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label.uppercase(), Modifier.weight(1f), style = Font.mySemiBold(10),
            letterSpacing = 1.sp, color = ink.copy(alpha = 0.7f))
        Text(value, Modifier.padding(start = 8.dp), color = ink,
            style = if (onClick == null) Font.myMedium(14) else Font.mySemiBold(20))
        if (enabled) Text("›", Modifier.padding(start = 8.dp), color = ink.copy(alpha = 0.5f))
    }
    HorizontalDivider(thickness = 0.5.dp, color = ink.copy(alpha = 0.2f))
}

@Composable
private fun LinkedProfile(friend: Friend, send: (FriendScreenAction) -> Unit) {
    val user = friend.user ?: return
    val strings = LocalL10n.current
    val ink = LocalColors.current.textMulticolor
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FriendAvatar(user.color, 32.dp)
            Text(strings.friendLinkedTo(friend.name, user.name), color = ink, style = Font.myRegular(13))
        }
        if (expanded) ProfileAction(strings.unlink, true) { send(UnlinkFriend) }
        if (friend.name != user.name || friend.color != user.color) {
            Text(strings.friendProfileDiffHint, style = Font.myRegular(13), color = ink)
            ProfileAction(strings.apply, true) { send(ApplyUserProfile) }
        }
    }
}
