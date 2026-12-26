package com.nebo.ourstory.UI.Components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nebo.ourstory.Extensions.fromHex
import com.nebo.ourstory.Extensions.toHex
import com.nebo.ourstory.Resources.Font.Font
import com.nebo.ourstory.Services.LocalColors
import com.nebo.ourstory.Services.LocalL10n

@Composable
internal fun FriendFormTitle(title: String, size: Int = 22) {
    val ink = LocalColors.current.textMulticolor
    Column {
        Text(title, style = Font.mySemiBold(size), letterSpacing = 2.sp, color = ink)
        HorizontalDivider(Modifier.padding(top = 8.dp), thickness = 3.dp, color = ink)
        HorizontalDivider(Modifier.padding(top = 4.dp), thickness = 0.5.dp, color = ink)
    }
}

@Composable
internal fun FriendForm(title: String, name: String, color: String, onName: (String) -> Unit, onColor: (String) -> Unit) {
    ProfileForm(title, name, color, onName, onColor, personal = false)
}

@Composable
internal fun ProfileForm(
    title: String, name: String, color: String, onName: (String) -> Unit, onColor: (String) -> Unit,
    personal: Boolean
) {
    val strings = LocalL10n.current
    val colors = LocalColors.current
    val ink = colors.textMulticolor
    val focus = LocalFocusManager.current
    Column(Modifier.fillMaxWidth()) {
        FriendFormTitle(title, if (personal) 25 else 22)
        Text(if (personal) strings.nameLabel else strings.usernameLabel, Modifier.padding(top = if (personal) 40.dp else 32.dp), style = Font.myMedium(12),
            letterSpacing = 3.sp, color = ink)
        BasicTextField(
            name, onName, Modifier.fillMaxWidth().padding(top = 12.dp).testTag(if (personal) "profileName" else "friendName"),
            singleLine = true, textStyle = Font.myItalic(20).copy(color = ink),
            cursorBrush = SolidColor(ink),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() })
        ) { field ->
            Box(Modifier.padding(vertical = 8.dp)) {
                if (name.isEmpty()) Text(if (personal) strings.enterNamePlaceholder else strings.enterNameShortPlaceholder,
                    style = Font.myItalic(20), color = colors.placeholder)
                field()
            }
        }
        HorizontalDivider(color = colors.placeholder)
        Text(strings.colorLabel, Modifier.padding(top = 40.dp, bottom = 16.dp),
            style = Font.myMedium(12), letterSpacing = 3.sp, color = ink)
        CustomColorPicker(Color.fromHex(color), { onColor(it.toHex()) }, { focus.clearFocus() })
    }
}

@Composable
internal fun FriendAvatar(hex: String, size: Dp) {
    Box(Modifier.size(size).background(Color.fromHex(hex), CircleShape)
        .padding(1.5.dp).border(1.5.dp, LocalColors.current.backgroundFill, CircleShape))
}

@Composable
internal fun FriendButton(title: String, enabled: Boolean = true, destructive: Boolean = false, onClick: () -> Unit) {
    val colors = LocalColors.current
    val fill = if (destructive) colors.myAccentColor1 else colors.myPrimaryColor
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp))
        .background(fill.copy(alpha = if (enabled) 1f else 0.45f))
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
        .padding(4.dp).border(1.dp, Color.Black.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
        .padding(vertical = 12.dp, horizontal = 6.dp), contentAlignment = Alignment.Center) {
        Text(title, style = Font.mySemiBold(14), letterSpacing = 2.sp, textAlign = TextAlign.Center,
            color = Color.Black.copy(alpha = if (enabled) 1f else 0.5f))
    }
}
