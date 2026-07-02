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
import com.davideccia.myvehicles.data.VehicleService
import com.davideccia.myvehicles.data.VehicleServiceType
import com.davideccia.myvehicles.ui.theme.MyVehiclesTheme
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class VehicleServiceFormDialogTest {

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
    private val serviceType = VehicleServiceType(id = "st1", icon = "build", label = "Oil Change")

    private val existingService = VehicleService(
        id = "s1", vehicleId = "v1", vehicleServiceTypeId = "st1",
        date = LocalDate.of(2024, 3, 10), amount = 89.50, odometer = 20000L
    )

    @Test
    fun addMode_showsAddTitle() {
        composeTestRule.setContent {
            MyVehiclesTheme {
                VehicleServiceFormDialog(
                    service = null,
                    vehicles = listOf(vehicle),
                    serviceTypes = listOf(serviceType),
                    settings = AppSettings(),
                    onConfirm = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Add service").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add").assertIsDisplayed()
    }

    @Test
    fun editMode_prePopulatesFields() {
        composeTestRule.setContent {
            MyVehiclesTheme {
                VehicleServiceFormDialog(
                    service = existingService,
                    vehicles = listOf(vehicle),
                    serviceTypes = listOf(serviceType),
                    settings = AppSettings(),
                    onConfirm = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Edit service").assertIsDisplayed()
        composeTestRule.onNodeWithText("89.50").assertIsDisplayed()
        composeTestRule.onNodeWithText("Save").assertIsDisplayed()
    }

    @Test
    fun validSubmit_callsOnConfirm() {
        var confirmed: VehicleService? = null
        composeTestRule.setContent {
            MyVehiclesTheme {
                VehicleServiceFormDialog(
                    service = null,
                    vehicles = listOf(vehicle),
                    serviceTypes = listOf(serviceType),
                    settings = AppSettings(),
                    onConfirm = { confirmed = it },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Amount (€)").performTextInput("89.50")
        composeTestRule.onNodeWithText("Odometer (km)").performTextInput("20000")
        composeTestRule.onNodeWithText("Add").performClick()
        assertNotNull(confirmed)
        assert(confirmed!!.vehicleId == "v1")
    }

    @Test
    fun cancelButton_callsOnDismiss() {
        var dismissed = false
        composeTestRule.setContent {
            MyVehiclesTheme {
                VehicleServiceFormDialog(
                    service = null,
                    vehicles = listOf(vehicle),
                    serviceTypes = listOf(serviceType),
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
