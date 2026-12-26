package com.nebo.ourstory.UI.HelpScreen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.nebo.ourstory.Resources.Font.Font
import com.nebo.ourstory.Services.LocalColors
import com.nebo.ourstory.Services.LocalL10n
import com.nebo.ourstory.UI.Components.BackButton
import com.nebo.ourstory.UI.SettingScreen.Glyph
import com.nebo.ourstory.UI.SettingScreen.Symbol

@Composable
fun HelpListScreen(open: (HelpType) -> Unit, back: () -> Unit) {
    val strings = LocalL10n.current
    val colors = LocalColors.current
    val ink = colors.textMulticolor
    BackHandler(onBack = back)
    Column(Modifier.fillMaxSize().background(colors.backgroundFill).safeDrawingPadding()) {
        BackButton(onBack = back)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Text(strings.help, style = Font.mySemiBold(32), color = ink)
            Column(Modifier.padding(vertical = 32.dp).clip(RoundedCornerShape(16.dp))
                .background(ink.copy(alpha = 0.06f))) {
                HelpType.entries.forEachIndexed { index, type ->
                    if (index > 0) HorizontalDivider(Modifier.padding(start = 54.dp),
                        thickness = 0.5.dp, color = ink.copy(alpha = 0.2f))
                    Row(Modifier.fillMaxWidth().clickable(role = Role.Button, interactionSource = null,
                        indication = null) { open(type) }.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(26.dp).background(colors.myPrimaryColor.copy(alpha = 0.7f), CircleShape),
                            contentAlignment = Alignment.Center) {
                            Text(type.id.toString(), style = Font.mySemiBold(16), color = colors.titleDarkColor)
                        }
                        Text(type.title(strings), Modifier.weight(1f).padding(top = 2.dp),
                            style = Font.mySemiBold(16), color = ink)
                        Symbol(Glyph.Chevron, ink.copy(alpha = 0.4f), Modifier.align(Alignment.CenterVertically).size(14.dp))
                    }
                }
            }
        }
    }
}
