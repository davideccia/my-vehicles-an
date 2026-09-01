package com.davideccia.myvehicles.car

import android.content.Intent
import androidx.car.app.Screen
import androidx.car.app.Session

/** Single-window Android Auto session: always opens straight into the reports screen. */
class MyVehiclesSession : Session() {
    override fun onCreateScreen(intent: Intent): Screen = CarReportsScreen(carContext)
}
