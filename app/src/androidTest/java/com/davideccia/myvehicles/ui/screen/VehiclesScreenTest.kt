package com.davideccia.myvehicles.ui.screen

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.davideccia.myvehicles.data.FuelType
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.ui.theme.MyVehiclesTheme
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VehiclesScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val sampleVehicle = Vehicle(
        id = "v1",
        plateNumber = "AA000AA",
        brand = "Fiat",
        model = "500",
        year = 2020,
        fuelType = FuelType.PETROL,
        purchaseOdometer = 0L
    )

    @Test
    fun emptyState_displaysEmptyMessage() {
        composeTestRule.setContent {
            MyVehiclesTheme {
                val vehicles = flowOf(PagingData.empty<Vehicle>()).collectAsLazyPagingItems()
                VehiclesScreen(
                    vehicles = vehicles,
                    onAddVehicle = {},
                    onEditVehicle = {},
                    onDeleteVehicle = {}
                )
            }
        }
        composeTestRule.onNodeWithText("No vehicles added").assertIsDisplayed()
    }

    @Test
    fun vehicleList_displaysVehicleBrandModelAndPlate() {
        composeTestRule.setContent {
            MyVehiclesTheme {
                val vehicles = flowOf(PagingData.from(listOf(sampleVehicle))).collectAsLazyPagingItems()
                VehiclesScreen(
                    vehicles = vehicles,
                    onAddVehicle = {},
                    onEditVehicle = {},
                    onDeleteVehicle = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Fiat 500").assertIsDisplayed()
        composeTestRule.onNodeWithText("AA000AA · 2020 · Petrol", substring = true).assertIsDisplayed()
    }

    @Test
    fun fab_click_opensAddVehicleDialog() {
        composeTestRule.setContent {
            MyVehiclesTheme {
                val vehicles = flowOf(PagingData.empty<Vehicle>()).collectAsLazyPagingItems()
                VehiclesScreen(
                    vehicles = vehicles,
                    onAddVehicle = {},
                    onEditVehicle = {},
                    onDeleteVehicle = {}
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Add vehicle").performClick()
        composeTestRule.onNodeWithText("Add vehicle").assertIsDisplayed()
        composeTestRule.onNodeWithText("Plate number").assertIsDisplayed()
    }

    @Test
    fun editButton_click_opensEditVehicleDialog() {
        composeTestRule.setContent {
            MyVehiclesTheme {
                val vehicles = flowOf(PagingData.from(listOf(sampleVehicle))).collectAsLazyPagingItems()
                VehiclesScreen(
                    vehicles = vehicles,
                    onAddVehicle = {},
                    onEditVehicle = {},
                    onDeleteVehicle = {}
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Edit vehicle").performClick()
        composeTestRule.onNodeWithText("Edit vehicle").assertIsDisplayed()
        composeTestRule.onNodeWithText("AA000AA").assertIsDisplayed()
    }

    @Test
    fun deleteButton_click_opensDeleteConfirmationDialog() {
        composeTestRule.setContent {
            MyVehiclesTheme {
                val vehicles = flowOf(PagingData.from(listOf(sampleVehicle))).collectAsLazyPagingItems()
                VehiclesScreen(
                    vehicles = vehicles,
                    onAddVehicle = {},
                    onEditVehicle = {},
                    onDeleteVehicle = {}
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Delete vehicle").performClick()
        composeTestRule.onNodeWithText("Confirm deletion").assertIsDisplayed()
    }
}
