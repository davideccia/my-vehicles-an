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
import com.davideccia.myvehicles.data.FuelType
import com.davideccia.myvehicles.data.FuelUnit
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.ui.theme.MyVehiclesTheme
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VehicleFormDialogTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun setEnglishLocale() {
        InstrumentationRegistry.getInstrumentation().targetContext
            .getSystemService(LocaleManager::class.java)
            .applicationLocales = LocaleList.forLanguageTags("en")
    }

    private val existingVehicle = Vehicle(
        id = "v1",
        plateNumber = "AA000AA",
        brand = "Fiat",
        model = "500",
        year = 2020,
        fuelType = FuelType.PETROL,
        fuelUnit = FuelUnit.LITERS
    )

    @Test
    fun addMode_showsAddTitle() {
        composeTestRule.setContent {
            MyVehiclesTheme {
                VehicleFormDialog(vehicle = null, onConfirm = {}, onDismiss = {})
            }
        }
        composeTestRule.onNodeWithText("Add vehicle").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add").assertIsDisplayed()
    }

    @Test
    fun editMode_prePopulatesFields() {
        composeTestRule.setContent {
            MyVehiclesTheme {
                VehicleFormDialog(vehicle = existingVehicle, onConfirm = {}, onDismiss = {})
            }
        }
        composeTestRule.onNodeWithText("Edit vehicle").assertIsDisplayed()
        composeTestRule.onNodeWithText("AA000AA").assertIsDisplayed()
        composeTestRule.onNodeWithText("Fiat").assertIsDisplayed()
        composeTestRule.onNodeWithText("Save").assertIsDisplayed()
    }

    @Test
    fun validSubmit_callsOnConfirm() {
        var confirmed: Vehicle? = null
        composeTestRule.setContent {
            MyVehiclesTheme {
                VehicleFormDialog(vehicle = null, onConfirm = { confirmed = it }, onDismiss = {})
            }
        }
        composeTestRule.onNodeWithText("Plate number").performTextInput("BB111BB")
        composeTestRule.onNodeWithText("Brand").performTextInput("Alfa Romeo")
        composeTestRule.onNodeWithText("Model").performTextInput("Giulia")
        composeTestRule.onNodeWithText("Year").performTextInput("2021")
        composeTestRule.onNodeWithText("Purchase odometer (km)").performTextInput("5000")
        composeTestRule.onNodeWithText("Add").performClick()
        assertNotNull(confirmed)
        assert(confirmed!!.plateNumber == "BB111BB")
    }

    @Test
    fun cancelButton_callsOnDismiss() {
        var dismissed = false
        composeTestRule.setContent {
            MyVehiclesTheme {
                VehicleFormDialog(vehicle = null, onConfirm = {}, onDismiss = { dismissed = true })
            }
        }
        composeTestRule.onNodeWithText("Cancel").performClick()
        assert(dismissed)
    }
}
