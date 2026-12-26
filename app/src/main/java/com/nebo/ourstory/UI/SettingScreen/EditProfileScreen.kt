package com.nebo.ourstory.UI.SettingScreen

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nebo.ourstory.R
import com.nebo.ourstory.Resources.Font.Font
import com.nebo.ourstory.Services.LocalColors
import com.nebo.ourstory.Services.LocalL10n
import com.nebo.ourstory.UI.Components.ProfileForm
import com.nebo.ourstory.UI.SettingScreen.SettingScreenAction.*

@Composable
internal fun EditProfileScreen(store: SettingScreenStore) {
    val state = store.state
    val draft = state.draft ?: return
    val strings = LocalL10n.current
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            ProfileAction(strings.cancel, enabled = !state.saving, secondary = true) { store.send(Back) }
            ProfileAction(strings.save, enabled = state.canSave) { store.send(SaveUser) }
        }
        if (state.failed) Text(stringResource(R.string.profile_save_error), color = LocalColors.current.myAccentColor1)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 12.dp)) {
            ProfileForm(strings.editProfileTitle, draft.name, draft.color,
                onName = { store.send(SetName(it)) }, onColor = { store.send(PickColor(it)) }, personal = true)
        }
    }
}

@Composable
internal fun ProfileAction(title: String, enabled: Boolean = true, secondary: Boolean = false, onClick: () -> Unit) {
    val ink = LocalColors.current.textMulticolor
    Box(Modifier.heightIn(min = 48.dp).clickable(enabled = enabled, role = Role.Button,
        interactionSource = null, indication = null, onClick = onClick), contentAlignment = Alignment.Center) {
        Text(title, Modifier.border(1.dp, ink.copy(alpha = if (secondary || !enabled) 0.2f else 0.35f))
            .padding(vertical = 6.dp, horizontal = 10.dp), style = Font.mySemiBold(11), letterSpacing = 1.5.sp,
            color = ink.copy(alpha = if (!enabled) 0.3f else if (secondary) 0.6f else 0.85f))
    }
}
