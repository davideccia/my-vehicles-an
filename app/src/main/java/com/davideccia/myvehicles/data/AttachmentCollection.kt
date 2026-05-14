package com.davideccia.myvehicles.data

import androidx.annotation.StringRes

data class AttachmentCollection(
    @StringRes val label: Int,
    val key: String,
    val singleFile: Boolean
)
