package com.davideccia.myvehicles.ui.dialog

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.davideccia.myvehicles.data.FuelType
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.ui.theme.MyVehiclesTheme
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VehicleFormDialogTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val existingVehicle = Vehicle(
        id = "v1",
        plateNumber = "AA000AA",
        brand = "Fiat",
        model = "500",
        year = 2020,
        fuelType = FuelType.PETROL,
        purchaseOdometer = 12000L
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
    fun editMode_showsEditTitleAndPrePopulatesFields() {
        composeTestRule.setContent {
            MyVehiclesTheme {
                VehicleFormDialog(vehicle = existingVehicle, onConfirm = {}, onDismiss = {})
            }
        }
        composeTestRule.onNodeWithText("Edit vehicle").assertIsDisplayed()
        composeTestRule.onNodeWithText("AA000AA").assertIsDisplayed()
        composeTestRule.onNodeWithText("Fiat").assertIsDisplayed()
        composeTestRule.onNodeWithText("500").assertIsDisplayed()
        composeTestRule.onNodeWithText("2020").assertIsDisplayed()
        composeTestRule.onNodeWithText("Save").assertIsDisplayed()
    }

    @Test
    fun emptySubmit_showsValidationErrors() {
        composeTestRule.setContent {
            MyVehiclesTheme {
                VehicleFormDialog(vehicle = null, onConfirm = {}, onDismiss = {})
            }
        }
        composeTestRule.onNodeWithText("Add").performClick()
        composeTestRule.onAllNodes(hasText("Required field")).get(0).assertIsDisplayed()
    }

    @Test
    fun validSubmit_callsOnConfirmWithCorrectData() {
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
        assert(confirmed!!.brand == "Alfa Romeo")
        assert(confirmed!!.model == "Giulia")
        assert(confirmed!!.year == 2021)
        assert(confirmed!!.purchaseOdometer == 5000L)
        assert(confirmed!!.color == "#4CAF50")
    }

    @Test
    fun colorPicker_isDisplayed() {
        composeTestRule.setContent {
            MyVehiclesTheme {
                VehicleFormDialog(vehicle = null, onConfirm = {}, onDismiss = {})
            }
        }
        composeTestRule.onNodeWithText("Color").assertIsDisplayed()
    }

    @Test
    fun editMode_preservesVehicleColor() {
        val vehicleWithColor = existingVehicle.copy(color = "#2196F3")
        var confirmed: Vehicle? = null
        composeTestRule.setContent {
            MyVehiclesTheme {
                VehicleFormDialog(vehicle = vehicleWithColor, onConfirm = { confirmed = it }, onDismiss = {})
            }
        }
        composeTestRule.onNodeWithText("Save").performClick()
        assertNotNull(confirmed)
        assert(confirmed!!.color == "#2196F3")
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
