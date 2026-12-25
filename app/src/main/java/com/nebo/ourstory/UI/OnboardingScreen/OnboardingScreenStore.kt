package com.nebo.ourstory.UI.OnboardingScreen

import android.icu.text.BreakIterator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.nebo.ourstory.App.AppAction
import com.nebo.ourstory.App.AppStoreProtocol
import com.nebo.ourstory.Extensions.fromHex
import com.nebo.ourstory.Extensions.pickerColors
import com.nebo.ourstory.Extensions.toHex
import com.nebo.ourstory.UI.Base.BaseStore
import kotlinx.coroutines.launch

class OnboardingScreenStore(
    appStore: AppStoreProtocol,
    private val saved: SavedStateHandle
) : BaseStore(appStore) {
    var state by mutableStateOf(
        OnboardingScreenState(
            name = saved["name"] ?: appStore.user.name,
            selectedColor = Color.fromHex(saved.get<String>("color") ?: appStore.user.color.ifBlank {
                Color.pickerColors.random().toHex().also { saved["color"] = it }
            })
        )
    )
        private set

    fun send(action: OnboardingScreenAction) {
        if (state.saving) return
        when (action) {
            is OnboardingScreenAction.SetName -> {
                val name = limitName(action.name)
                saved["name"] = name
                state = state.copy(name = name)
            }
            is OnboardingScreenAction.SelectColor -> {
                saved["color"] = action.color.toHex()
                state = state.copy(selectedColor = action.color)
            }
            OnboardingScreenAction.SaveProfile -> {
                if (!state.canSave) return
                state = state.copy(saving = true, saveFailed = false)
                viewModelScope.launch {
                    appStore.send(AppAction.EditProfile(state.name.trim(), state.selectedColor.toHex())).join()
                    state = state.copy(saving = false, saveFailed = appStore.storageError != null)
                }
            }
        }
    }

    private fun limitName(value: String): String {
        val singleLine = value.replace('\n', ' ').replace('\r', ' ')
        if (singleLine.length <= 100) return singleLine
        // Match Swift Character boundaries, including combined emoji.
        val iterator = BreakIterator.getCharacterInstance()
        iterator.setText(singleLine)
        val end = iterator.next(100)
        return if (end == BreakIterator.DONE) singleLine else singleLine.substring(0, end)
    }
}
