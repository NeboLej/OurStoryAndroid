package com.nebo.ourstory.UI.OnboardingScreen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nebo.ourstory.R
import com.nebo.ourstory.Resources.Font.Font
import com.nebo.ourstory.Services.LocalColors
import com.nebo.ourstory.Services.LocalL10n
import com.nebo.ourstory.UI.Components.CustomColorPicker

@Composable
fun OnboardingScreen(store: OnboardingScreenStore) {
    val state = store.state
    val colors = LocalColors.current
    val ink = colors.textMulticolor
    val strings = LocalL10n.current
    val focus = LocalFocusManager.current
    val nameField = remember { FocusRequester() }
    val labelStyle = Font.myMedium(12).copy(letterSpacing = 3.sp)

    LaunchedEffect(nameField) { nameField.requestFocus() }

    BoxWithConstraints(
        Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    stringResource(R.string.onboarding_logo),
                    style = Font.mySemiBold(25).copy(letterSpacing = 2.sp, lineHeight = 31.sp)
                )
                Spacer(Modifier.height(8.dp))
                Spacer(Modifier.fillMaxWidth().height(3.dp).background(ink))
                Spacer(Modifier.height(4.dp))
                Spacer(Modifier.fillMaxWidth().height(0.5.dp).background(ink))
                Spacer(Modifier.height(40.dp))

                Text(strings.nameLabel, style = labelStyle)
                Spacer(Modifier.height(12.dp))
                BasicTextField(
                    value = state.name,
                    onValueChange = { store.send(OnboardingScreenAction.SetName(it)) },
                    modifier = Modifier.fillMaxWidth().focusRequester(nameField).testTag("profileName")
                        .semantics { contentDescription = strings.nameLabel },
                    enabled = !state.saving,
                    textStyle = Font.myItalic(20).copy(color = ink),
                    cursorBrush = SolidColor(ink),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                    decorationBox = { input ->
                        Box(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                            if (state.name.isEmpty()) {
                                Text(strings.enterNamePlaceholder, color = ink.copy(alpha = 0.45f), style = Font.myItalic(20))
                            }
                            input()
                        }
                    }
                )
                Spacer(Modifier.fillMaxWidth().height(1.dp).background(colors.placeholder))
                Spacer(Modifier.height(40.dp))

                Text(strings.colorLabel, style = labelStyle)
                Spacer(Modifier.height(10.dp))
                CustomColorPicker(
                    selectedColor = state.selectedColor,
                    onSelect = { store.send(OnboardingScreenAction.SelectColor(it)) },
                    onOpenCustom = { focus.clearFocus() }
                )
                Spacer(Modifier.height(24.dp))
            }

            Column(Modifier.padding(bottom = 40.dp)) {
                if (state.saveFailed) {
                    Text(stringResource(R.string.profile_save_error), modifier = Modifier.padding(bottom = 12.dp))
                }
                Box(
                    modifier = Modifier.fillMaxWidth()
                        .border(1.dp, ink.copy(alpha = if (state.canSave) 0.5f else 0.2f))
                        .clickable(enabled = state.canSave, role = Role.Button) {
                            focus.clearFocus()
                            store.send(OnboardingScreenAction.SaveProfile)
                        }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        strings.continueAction,
                        style = Font.mySemiBold(14).copy(letterSpacing = 2.sp),
                        color = ink.copy(alpha = if (state.canSave) 1f else 0.3f)
                    )
                }
            }
        }
    }
}
