package com.nebo.ourstory.UI.SettingScreen

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nebo.ourstory.Extensions.OurStoryColors
import com.nebo.ourstory.Extensions.fromHex
import com.nebo.ourstory.Resources.Font.Font
import com.nebo.ourstory.Services.*
import com.nebo.ourstory.UI.Components.BackButton
import com.nebo.ourstory.UI.SettingScreen.SettingScreenAction.*

@Composable
fun SettingScreen(store: SettingScreenStore, themes: ThemeManager, locales: LocaleManager) {
    val state = store.state
    val strings = LocalL10n.current
    val colors = LocalColors.current
    val ink = colors.textMulticolor
    val back = { store.send(Back) }
    BackHandler(onBack = back)
    val scroll = rememberScrollState()
    var languageOpen by rememberSaveable { mutableStateOf(false) }
    var themeOpen by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val version = remember(context) {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }
    Column(Modifier.fillMaxSize().background(colors.backgroundFill).safeDrawingPadding()) {
        if (state.draft != null) {
            EditProfileScreen(store)
            return@Column
        }
        BackButton(onBack = back)
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            Column(Modifier.fillMaxWidth().verticalScroll(scroll).heightIn(min = maxHeight).padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text(strings.settings, Modifier.fillMaxWidth(), style = Font.mySemiBold(32), color = ink)
                Spacer(Modifier.height(32.dp))
                Box(Modifier.size(64.dp).background(Color.fromHex(state.user.color), CircleShape)
                    .padding(1.5.dp).border(3.dp, colors.backgroundFill, CircleShape))
                Text(state.user.name.uppercase(), Modifier.padding(top = 12.dp, bottom = 2.dp),
                    style = Font.myMedium(22), letterSpacing = 1.sp, color = ink, textAlign = TextAlign.Center)
                ProfileAction(strings.edit) { store.send(ToEditProfile) }
                HorizontalDivider(Modifier.padding(top = 18.dp), color = ink.copy(alpha = 0.35f))

                SettingRow(Glyph.Globe, strings.languageLabel, locales.currentLanguage.title, languageOpen) {
                    languageOpen = !languageOpen
                }
                Picker(languageOpen) {
                    AppLanguage.entries.forEach { language ->
                        val selected = language == locales.currentLanguage
                        Row(Modifier.fillMaxWidth().selectable(selected, interactionSource = null,
                            indication = null, role = Role.RadioButton) { locales.currentLanguage = language }
                            .padding(start = 40.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text(language.title, Modifier.weight(1f), style = Font.myMedium(15), color = ink)
                            AnimatedVisibility(selected, enter = fadeIn(tween(200)), exit = fadeOut(tween(200))) {
                                Symbol(Glyph.Check, colors.myPrimatyMulticolor)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                SettingRow(Glyph.Brush, strings.theme, themes.currentTheme.title(strings), themeOpen) {
                    themeOpen = !themeOpen
                }
                Picker(themeOpen) { ThemePicker(themes) }
                SettingRow(Glyph.Bell, strings.notifications) { store.send(ToNotificationSettings) }
                SettingRow(Glyph.Drive, strings.backupsTitle) { store.send(ToCloudBackups) }
                SettingRow(Glyph.Help, strings.help) { store.send(ToHelpListScreen) }
                Spacer(Modifier.weight(1f))
                if (version != null) Text(version, Modifier.padding(vertical = 16.dp),
                    style = Font.myRegular(12), color = ink.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
private fun SettingRow(icon: Glyph, title: String, value: String? = null, expanded: Boolean = false,
                       toggle: (() -> Unit)? = null) {
    val ink = LocalColors.current.textMulticolor
    val angle by animateFloatAsState(if (expanded) 90f else 0f, tween(250), label = "Disclosure")
    val action = if (toggle == null) Modifier.semantics(mergeDescendants = true) { disabled() }
        else Modifier.clickable(interactionSource = null, indication = null, role = Role.Button, onClick = toggle)
    Row(Modifier.fillMaxWidth().then(action).padding(horizontal = 4.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(24.dp), contentAlignment = Alignment.Center) {
            Symbol(icon, ink.copy(alpha = if (toggle == null) 0.4f else 0.7f))
        }
        Text(title, Modifier.weight(1f), style = Font.myMedium(16),
            color = if (toggle == null) ink.copy(alpha = 0.5f) else ink)
        if (value != null) Text(value, style = Font.myRegular(14), color = ink.copy(alpha = 0.5f))
        Symbol(Glyph.Chevron, ink.copy(alpha = 0.4f), Modifier.size(14.dp).rotate(angle))
    }
    if (toggle == null) DividerLine()
}

@Composable
private fun Picker(open: Boolean, content: @Composable ColumnScope.() -> Unit) {
    AnimatedVisibility(open, enter = expandVertically(tween(250), Alignment.Top) + fadeIn(tween(200)),
        exit = shrinkVertically(tween(250), Alignment.Top) + fadeOut(tween(200))) {
        Column(Modifier.fillMaxWidth().selectableGroup(), content = content)
    }
    DividerLine()
}

@Composable
private fun DividerLine() {
    HorizontalDivider(thickness = 0.5.dp, color = LocalColors.current.textMulticolor.copy(alpha = 0.2f))
}

@Composable
private fun ThemePicker(themes: ThemeManager) {
    val ink = LocalColors.current.textMulticolor
    val dark = isSystemInDarkTheme()
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 4.dp)) {
        AppTheme.entries.forEach { theme ->
            val selected = theme == themes.currentTheme
            val outline by animateFloatAsState(if (selected) 1f else 0f, tween(200), label = "Theme selection")
            val preview = remember(theme, dark) { OurStoryColors(theme.isDark(dark)) }
            val shape = RoundedCornerShape(10.dp)
            val symbol = when (theme) {
                AppTheme.Dark -> Glyph.Moon
                AppTheme.Light -> Glyph.Sun
                AppTheme.System -> Glyph.System
            }
            Column(Modifier.weight(1f).selectable(selected, interactionSource = null, indication = null,
                role = Role.RadioButton) { themes.currentTheme = theme },
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(48.dp).background(preview.backgroundFill, shape)
                    .border((1f + outline).dp, ink.copy(alpha = 0.2f + 0.8f * outline), shape),
                    contentAlignment = Alignment.Center) {
                    Symbol(symbol, preview.myPrimatyMulticolor, Modifier.size(20.dp))
                }
                Text(theme.title(LocalL10n.current), style = Font.myMedium(12),
                    color = ink.copy(alpha = 0.5f + 0.5f * outline))
            }
        }
    }
}

internal enum class Glyph(val path: String) {
    Globe("M12 2 A10 10 0 1 1 12 22 A10 10 0 1 1 12 2 M2 12 H22 M12 2 C6 7 6 17 12 22 C18 17 18 7 12 2"),
    Brush("M8 14 Q9 10 20 2 Q22 1 22 4 Q16 14 11 16 M8 14 C2 14 6 19 2 21 Q11 23 11 16 Z"),
    Game("M7 6 H17 Q20 6 21 11 L23 18 Q22 22 18 18 L16 15 H8 L6 18 Q2 22 1 18 L3 10 Q4 6 7 6 M5 11 H10 M7.5 8.5 V13.5 M15 12 H15.4 M18 10 H18.4"),
    ListRows("M3 6 H4 M8 6 H22 M3 12 H4 M8 12 H22 M3 18 H4 M8 18 H22"),
    Sparkles("M10 5 Q11 13 18 14 Q11 15 10 23 Q9 15 2 14 Q9 13 10 5 Z M18 1 V9 M14 5 H22"),
    Pencil("M3 17 L3 21 L7 21 L21 7 L17 3 Z M14 6 L18 10 M11 21 H22"),
    Bell("M5 10 A7 7 0 0 1 19 10 V13 L21 17 H3 L5 13 Z M10 20 Q12 23 14 20 M12 3 V1"),
    Drive("M2 14 L5 5 H19 L22 14 V19 H2 Z M2 14 H22 M17 16.5 H18"),
    Bulb("M9 17 C9 14 5 13 5 9 A7 7 0 0 1 19 9 C19 13 15 14 15 17 Z M9 20 H15 M11 22 H13"),
    Warning("M10 4 Q12 1 14 4 L22 19 Q23 21 20 21 H4 Q1 21 2 19 Z M12 9 V14 M12 17 V17.4"),
    Help("M12 2 A10 10 0 1 1 12 22 A10 10 0 1 1 12 2 M9 9 C9 5 16 5 15 10 Q15 11 12 13 V14 M12 17 V17.4"),
    Chevron("M8 4 L16 12 L8 20"),
    Check("M4 13 L9 18 L20 6"),
    Moon("M20 15 A9 9 0 0 1 9 3 A9.5 9.5 0 1 0 20 15 Z"),
    Sun("M12 7 A5 5 0 1 1 12 17 A5 5 0 1 1 12 7 M12 1 V4 M12 20 V23 M1 12 H4 M20 12 H23 M4 4 L6 6 M18 18 L20 20 M4 20 L6 18 M18 6 L20 4"),
    System("M12 2 A10 10 0 1 1 12 22 A10 10 0 1 1 12 2 V22 M9 5 V19 M6 8 V16")
}

@Composable
internal fun Symbol(glyph: Glyph, tint: Color, modifier: Modifier = Modifier) {
    val path = remember(glyph) { PathParser().parsePathString(glyph.path).toPath() }
    Canvas(modifier.size(18.dp)) {
        scale(size.width / 24f, pivot = Offset.Zero) {
            drawPath(path, tint, style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
