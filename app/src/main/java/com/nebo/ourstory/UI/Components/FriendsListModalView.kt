package com.nebo.ourstory.UI.Components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nebo.ourstory.Extensions.fromHex
import com.nebo.ourstory.Models.Friend
import com.nebo.ourstory.Resources.Font.Font
import com.nebo.ourstory.Services.LocalColors
import com.nebo.ourstory.Services.LocalL10n

@Composable
fun FriendsListModalView(
    allFriends: List<Friend>, selectedFriends: List<Friend>,
    onSelect: (Friend) -> Unit, onExit: () -> Unit, onAddFriend: (() -> Unit)?
) {
    val strings = LocalL10n.current
    val colors = LocalColors.current
    val ink = colors.textMulticolor
    val selected = selectedFriends.mapTo(hashSetOf()) { it.id }
    val shape = RoundedCornerShape(20.dp)
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val height = (120 + 44 * allFriends.size).dp.coerceIn(180.dp,
        (windowHeight / 2).coerceAtLeast(180.dp))
    Column(Modifier.fillMaxWidth().height(height).shadow(6.dp, shape)
        .pointerInput(Unit) { detectTapGestures { /* Keep taps inside the panel. */ } }
        .background(colors.backgroundFill).background(ink.copy(alpha = 0.06f))
        .border(1.dp, ink.copy(alpha = 0.15f), shape)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(56.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(strings.friendsTitle, style = Font.mySemiBold(13), letterSpacing = 2.sp, color = ink)
                Text(strings.friendsCount(selected.size, allFriends.size),
                    style = Font.myRegular(11), color = ink.copy(alpha = 0.5f))
            }
            Box(Modifier.size(28.dp).background(ink.copy(alpha = 0.08f), CircleShape)
                .semantics { contentDescription = strings.close }
                .clickable(role = Role.Button, onClick = onExit), contentAlignment = Alignment.Center) {
                Text("×", color = ink)
            }
        }
        HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = ink.copy(alpha = 0.15f))
        if (allFriends.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(strings.noFriendsYet, style = Font.myRegular(14), color = ink.copy(alpha = 0.5f))
            }
        } else {
            LazyColumn(Modifier.weight(1f)) {
                items(allFriends, key = { it.id }) { friend ->
                    val checked = friend.id in selected
                    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp)
                        .toggleable(checked, role = Role.Checkbox) { onSelect(friend) }
                        .padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(18.dp).background(Color.fromHex(friend.color), CircleShape))
                        Text(friend.name, Modifier.weight(1f).padding(horizontal = 12.dp),
                            color = ink, style = Font.myRegular(14))
                        if (checked) Text("✓", color = ink)
                    }
                }
            }
        }
        HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = ink.copy(alpha = 0.15f))
        Box(Modifier.fillMaxWidth().height(48.dp)
            .clickable(enabled = onAddFriend != null, role = Role.Button) {
                onExit()
                onAddFriend?.invoke()
            }, contentAlignment = Alignment.Center) {
            Text("＋  ${strings.newFriend}", style = Font.mySemiBold(11),
                letterSpacing = 1.5.sp, color = ink.copy(alpha = 0.6f))
        }
    }
}
