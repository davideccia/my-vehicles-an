package com.davideccia.myvehicles.ui.dialog

import android.app.LocaleManager
import android.os.LocaleList
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.davideccia.myvehicles.ui.theme.MyVehiclesTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeleteConfirmationDialogTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun setEnglishLocale() {
        InstrumentationRegistry.getInstrumentation().targetContext
            .getSystemService(LocaleManager::class.java)
            .applicationLocales = LocaleList.forLanguageTags("en")
        composeTestRule.waitForIdle()
    }

    @Test
    fun confirmButton_callsOnConfirm() {
        var confirmed = false
        composeTestRule.setContent {
            MyVehiclesTheme {
                DeleteConfirmationDialog(onConfirm = { confirmed = true }, onDismiss = {})
            }
        }
        composeTestRule.onNodeWithText("Delete").performClick()
        assert(confirmed)
    }

    @Test
    fun cancelButton_callsOnDismiss() {
        var dismissed = false
        composeTestRule.setContent {
            MyVehiclesTheme {
                DeleteConfirmationDialog(onConfirm = {}, onDismiss = { dismissed = true })
            }
        }
        composeTestRule.onNodeWithText("Cancel").performClick()
        assert(dismissed)
    }
}
