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
import com.davideccia.myvehicles.data.AppSettings
import com.davideccia.myvehicles.data.FuelType
import com.davideccia.myvehicles.data.FuelUnit
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.VehicleRefuel
import com.davideccia.myvehicles.ui.theme.MyVehiclesTheme
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class VehicleRefuelFormDialogTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun setEnglishLocale() {
        InstrumentationRegistry.getInstrumentation().targetContext
            .getSystemService(LocaleManager::class.java)
            .applicationLocales = LocaleList.forLanguageTags("en")
    }

    private val vehicle = Vehicle(
        id = "v1", plateNumber = "AA000AA", brand = "Fiat", model = "500",
        year = 2020, fuelType = FuelType.PETROL, fuelUnit = FuelUnit.LITERS
    )

    private val existingRefuel = VehicleRefuel(
        id = "r1", vehicleId = "v1", date = LocalDate.of(2024, 1, 15),
        unitPrice = 1.85, liters = 40.0, totalPrice = 74.0, tankStatus = 100, odometer = 10000L
    )

    @Test
    fun addMode_showsAddTitle() {
        composeTestRule.setContent {
            MyVehiclesTheme {
                VehicleRefuelFormDialog(
                    refuel = null,
                    vehicles = listOf(vehicle),
                    settings = AppSettings(),
                    onConfirm = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Add refuel").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add").assertIsDisplayed()
    }

    @Test
    fun editMode_prePopulatesFields() {
        composeTestRule.setContent {
            MyVehiclesTheme {
                VehicleRefuelFormDialog(
                    refuel = existingRefuel,
                    vehicles = listOf(vehicle),
                    settings = AppSettings(),
                    onConfirm = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Edit refuel").assertIsDisplayed()
        composeTestRule.onNodeWithText("40.00").assertIsDisplayed()
        composeTestRule.onNodeWithText("Save").assertIsDisplayed()
    }

    @Test
    fun validSubmit_callsOnConfirm() {
        var confirmed: VehicleRefuel? = null
        composeTestRule.setContent {
            MyVehiclesTheme {
                VehicleRefuelFormDialog(
                    refuel = null,
                    vehicles = listOf(vehicle),
                    settings = AppSettings(),
                    onConfirm = { confirmed = it },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Unit price (€/L)").performTextInput("1.850")
        composeTestRule.onNodeWithText("Total price (€)").performTextInput("74.00")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Odometer (km)").performTextInput("10000")
        composeTestRule.onNodeWithText("Add").performClick()
        assertNotNull(confirmed)
        assert(confirmed!!.vehicleId == "v1")
        assert(confirmed!!.liters == 40.0)
    }

    @Test
    fun cancelButton_callsOnDismiss() {
        var dismissed = false
        composeTestRule.setContent {
            MyVehiclesTheme {
                VehicleRefuelFormDialog(
                    refuel = null,
                    vehicles = listOf(vehicle),
                    settings = AppSettings(),
                    onConfirm = {},
                    onDismiss = { dismissed = true }
                )
            }
        }
        composeTestRule.onNodeWithText("Cancel").performClick()
        assert(dismissed)
    }
}
