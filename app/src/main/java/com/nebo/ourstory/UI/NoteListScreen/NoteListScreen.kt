package com.nebo.ourstory.UI.NoteListScreen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nebo.ourstory.Resources.Font.Font
import com.nebo.ourstory.Services.LocalColors
import com.nebo.ourstory.UI.Components.BackButton
import com.nebo.ourstory.UI.Components.NoteListContent

@Composable
fun NoteListScreen(title: String, store: NoteListScreenStore, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val colors = LocalColors.current
    Column(Modifier.fillMaxSize().background(colors.backgroundFill).safeDrawingPadding()) {
        Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack = onBack)
            Text(title, style = Font.mySemiBold(20), color = colors.textMulticolor)
        }
        NoteListContent(store, isShowDate = true)
    }
}
