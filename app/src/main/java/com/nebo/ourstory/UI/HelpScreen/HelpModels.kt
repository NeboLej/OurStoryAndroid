package com.nebo.ourstory.UI.HelpScreen

import androidx.annotation.RawRes
import com.nebo.ourstory.R
import com.nebo.ourstory.Resources.Localization.L10n

enum class HelpType(val id: Int, @param:RawRes @get:RawRes val animation: Int) {
    AddedFriend(1, R.raw.friends_guide),
    ExchangeStory(2, R.raw.phones_exchange);

    fun title(strings: L10n) = when (this) {
        AddedFriend -> strings.helpAddFriendTitle
        ExchangeStory -> strings.helpExchangeTitle
    }

    fun pages(strings: L10n): List<PlaybackHelpBlocks> = with(strings) {
        when (this@HelpType) {
            AddedFriend -> listOf(
                PlaybackHelpBlocks("storytellers", 1.4f, helpAddBlock1, note = helpAddNote1),
                PlaybackHelpBlocks("add_remote", 1f, helpAddBlock2, note = helpAddNote2),
                PlaybackHelpBlocks("add_nearby", 1f, helpAddBlock3, warning = helpAddWarning)
            )
            ExchangeStory -> listOf(
                PlaybackHelpBlocks("approach", 0.55f, helpExchangeBlock1, helpExchangeNote1, helpExchangeWarning1),
                PlaybackHelpBlocks("press", 0.6f, helpExchangeBlock2, note = helpExchangeNote2),
                PlaybackHelpBlocks("exchange", 0.7f, helpExchangeBlock3, note = helpExchangeNote3)
            )
        }
    }
}

data class PlaybackHelpBlocks(
    val playbackName: String,
    val animationSpeed: Float,
    val text: String,
    val note: String? = null,
    val warning: String? = null
)
