package com.nebo.ourstory

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.lifecycle.ViewModelProvider
import com.nebo.ourstory.App.AppStore
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class MainActivityTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun startsAndLoadsLocalData() {
        val store = compose.runOnIdle { ViewModelProvider(compose.activity)[AppStore::class.java] }
        compose.waitUntil(10_000) { store.isLoaded || store.storageError != null }
        assertNull(store.storageError)
        compose.waitUntil(15_000) {
            compose.onAllNodesWithTag("launch").fetchSemanticsNodes().isEmpty()
        }
        val title = if (store.user.name.isBlank() || store.user.color.isBlank()) {
            R.string.onboarding_logo
        } else R.string.app_name
        compose.onNodeWithText(compose.activity.getString(title)).assertExists()
    }
}
