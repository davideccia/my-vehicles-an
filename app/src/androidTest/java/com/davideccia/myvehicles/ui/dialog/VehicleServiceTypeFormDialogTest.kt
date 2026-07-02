package com.davideccia.myvehicles.ui.dialog

import android.app.LocaleManager
import android.os.LocaleList
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.davideccia.myvehicles.data.VehicleServiceType
import com.davideccia.myvehicles.ui.theme.MyVehiclesTheme
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VehicleServiceTypeFormDialogTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun setEnglishLocale() {
        InstrumentationRegistry.getInstrumentation().targetContext
            .getSystemService(LocaleManager::class.java)
            .applicationLocales = LocaleList.forLanguageTags("en")
    }

    private val existingType = VehicleServiceType(id = "st1", icon = "build", label = "Oil Change")

    @Test
    fun addMode_showsAddTitle() {
        composeTestRule.setContent {
            MyVehiclesTheme {
                VehicleServiceTypeFormDialog(serviceType = null, onConfirm = {}, onDismiss = {})
            }
        }
        composeTestRule.onNodeWithText("Add type").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add").assertIsDisplayed()
    }

    @Test
    fun editMode_prePopulatesFields() {
        composeTestRule.setContent {
            MyVehiclesTheme {
                VehicleServiceTypeFormDialog(serviceType = existingType, onConfirm = {}, onDismiss = {})
            }
        }
        composeTestRule.onNodeWithText("Edit type").assertIsDisplayed()
        composeTestRule.onNodeWithText("Oil Change").assertIsDisplayed()
        composeTestRule.onNodeWithText("Save").assertIsDisplayed()
    }

    @Test
    fun validSubmit_callsOnConfirm() {
        var confirmed: VehicleServiceType? = null
        composeTestRule.setContent {
            MyVehiclesTheme {
                VehicleServiceTypeFormDialog(serviceType = null, onConfirm = { confirmed = it }, onDismiss = {})
            }
        }
        composeTestRule.onNodeWithText("Name").performTextInput("Tire Change")
        composeTestRule.onNodeWithText("Add").performClick()
        assertNotNull(confirmed)
        assert(confirmed!!.label == "Tire Change")
    }

    @Test
    fun cancelButton_callsOnDismiss() {
        var dismissed = false
        composeTestRule.setContent {
            MyVehiclesTheme {
                VehicleServiceTypeFormDialog(serviceType = null, onConfirm = {}, onDismiss = { dismissed = true })
            }
        }
        composeTestRule.onNodeWithText("Cancel").performClick()
        assert(dismissed)
    }
}
