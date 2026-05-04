package com.davideccia.myvehicles.ui.viewmodel

sealed class SaveRecordResult {
    object Success : SaveRecordResult()
    data class OdometerTooLow(val maxOdometer: Long) : SaveRecordResult()
}
