package com.nebo.ourstory

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

class MainActivityTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun showsAppName() {
        compose.onNodeWithText(compose.activity.getString(R.string.app_name)).assertExists()
    }
}
