package com.davideccia.myvehicles.ui.dialog

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.davideccia.myvehicles.ui.theme.MyVehiclesTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeleteConfirmationDialogTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun displaysTitle_andMessage() {
        composeTestRule.setContent {
            MyVehiclesTheme {
                DeleteConfirmationDialog(onConfirm = {}, onDismiss = {})
            }
        }
        composeTestRule.onNodeWithText("Confirm deletion").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "Are you sure you want to delete this item? This action cannot be undone.",
            substring = true
        ).assertIsDisplayed()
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
