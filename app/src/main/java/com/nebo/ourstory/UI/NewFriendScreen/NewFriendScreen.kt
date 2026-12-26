package com.nebo.ourstory.UI.NewFriendScreen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.sp
import com.nebo.ourstory.Resources.Font.Font
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nebo.ourstory.R
import com.nebo.ourstory.Services.LocalColors
import com.nebo.ourstory.Services.LocalL10n
import com.nebo.ourstory.UI.Components.*
import com.nebo.ourstory.UI.NewFriendScreen.NewFriendScreenAction.*

@Composable
fun NewFriendScreen(store: NewFriendScreenStore) {
    val state = store.state
    val colors = LocalColors.current
    val strings = LocalL10n.current
    var manual by rememberSaveable { mutableStateOf(false) }
    val back: () -> Unit = {
        if (!state.saving) {
            if (manual) manual = false else store.send(Cancel)
        }
    }
    Dialog(onDismissRequest = back, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(colors.backgroundFill).safeDrawingPadding().padding(12.dp)) {
            BackButton(!state.saving, back)
            if (manual) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 16.dp)) {
                    FriendForm(strings.newFriend, state.name, state.color,
                        onName = { store.send(Name(it)) }, onColor = { store.send(PickColor(it)) })
                }
                if (state.failed) Text(stringResource(R.string.profile_save_error), color = colors.myAccentColor1)
                FriendButton(strings.save, enabled = state.canSave) { store.send(SaveNewFriend) }
            } else {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 16.dp)) {
                    FriendFormTitle(strings.newFriend)
                    Spacer(Modifier.weight(1f).heightIn(min = 32.dp))
                    ScenarioRow("✎", strings.createFriendProfile, strings.friendNotNearby) { manual = true }
                    Spacer(Modifier.height(16.dp))
                    ScenarioRow("⟳", strings.getFriendProfile, strings.friendNearbyStartSync, onClick = null)
                }
            }
        }
    }
}

@Composable
private fun ScenarioRow(icon: String, title: String, hint: String, onClick: (() -> Unit)?) {
    val colors = LocalColors.current
    val shape = RoundedCornerShape(8.dp)
    val ink = if (onClick == null) Color.Black else colors.textMulticolor
    val fill = if (onClick == null) colors.myPrimaryColor else ink.copy(alpha = 0.06f)
    val action = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick)
    else Modifier.alpha(0.55f).semantics(mergeDescendants = true) {
        role = Role.Button
        disabled()
    }
    Row(Modifier.fillMaxWidth().clip(shape).then(action).background(fill)
        .border(1.dp, ink.copy(alpha = 0.15f), shape).padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(icon, Modifier.clearAndSetSemantics {}, color = ink, fontSize = 20.sp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = Font.mySemiBold(13), letterSpacing = 1.5.sp, color = ink)
            Text(hint, style = Font.myRegular(12), color = ink.copy(alpha = 0.6f))
        }
        Text("›", Modifier.clearAndSetSemantics {}, color = ink.copy(alpha = 0.4f), fontSize = 20.sp)
    }
}
