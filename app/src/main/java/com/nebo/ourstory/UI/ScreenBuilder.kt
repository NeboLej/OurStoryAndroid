package com.nebo.ourstory.UI

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nebo.ourstory.R
import com.nebo.ourstory.Resources.Font.Font

sealed interface ScreenType {
    data object Home : ScreenType
}

@Composable
fun ScreenBuilder(screen: ScreenType) {
    when (screen) {
        ScreenType.Home -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.app_name), style = Font.mySemiBold(32))
        }
    }
}
