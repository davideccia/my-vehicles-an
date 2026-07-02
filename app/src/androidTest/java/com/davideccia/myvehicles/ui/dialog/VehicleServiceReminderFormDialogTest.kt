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
import com.davideccia.myvehicles.data.VehicleServiceReminder
import com.davideccia.myvehicles.data.VehicleServiceType
import com.davideccia.myvehicles.ui.theme.MyVehiclesTheme
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VehicleServiceReminderFormDialogTest {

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

    private val existingReminder = VehicleServiceReminder(
        id = "rem1", vehicleId = "v1", vehicleServiceTypeId = "st1", every = 10000
    )

    @Test
    fun addMode_showsAddTitle() {
        composeTestRule.setContent {
            MyVehiclesTheme {
                VehicleServiceReminderFormDialog(
                    reminder = null,
                    vehicles = listOf(vehicle),
                    serviceTypes = listOf(serviceType),
                    onConfirm = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Add reminder").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add").assertIsDisplayed()
    }

    @Test
    fun editMode_prePopulatesFields() {
        composeTestRule.setContent {
            MyVehiclesTheme {
                VehicleServiceReminderFormDialog(
                    reminder = existingReminder,
                    vehicles = listOf(vehicle),
                    serviceTypes = listOf(serviceType),
                    onConfirm = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Edit reminder").assertIsDisplayed()
        composeTestRule.onNodeWithText("10000").assertIsDisplayed()
        composeTestRule.onNodeWithText("Save").assertIsDisplayed()
    }

    @Test
    fun validSubmit_callsOnConfirm() {
        var confirmed: VehicleServiceReminder? = null
        composeTestRule.setContent {
            MyVehiclesTheme {
                VehicleServiceReminderFormDialog(
                    reminder = null,
                    vehicles = listOf(vehicle),
                    serviceTypes = listOf(serviceType),
                    onConfirm = { confirmed = it },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Every (km)").performTextInput("10000")
        composeTestRule.onNodeWithText("Add").performClick()
        assertNotNull(confirmed)
        assert(confirmed!!.every == 10000)
    }

    @Test
    fun cancelButton_callsOnDismiss() {
        var dismissed = false
        composeTestRule.setContent {
            MyVehiclesTheme {
                VehicleServiceReminderFormDialog(
                    reminder = null,
                    vehicles = listOf(vehicle),
                    serviceTypes = listOf(serviceType),
                    onConfirm = {},
                    onDismiss = { dismissed = true }
                )
            }
        }
        composeTestRule.onNodeWithText("Cancel").performClick()
        assert(dismissed)
    }
}
