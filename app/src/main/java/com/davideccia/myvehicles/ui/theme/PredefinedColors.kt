package com.davideccia.myvehicles.ui.theme

import androidx.annotation.StringRes
import com.davideccia.myvehicles.R


val PREDEFINED_COLOR_HEX_LIST: List<String> = listOf(
    "#FFFFFF",
    "#FF0000",
    "#0000FF",
    "#008000",
    "#FFFF00",
    "#A52A2A",
    "#FFA500",
    "#FFC0CB",
    "#800080",
)

val PREDEFINED_COLOR_INT_LIST: List<Int> = PREDEFINED_COLOR_HEX_LIST.map {
    android.graphics.Color.parseColor(it)
}

/**
 * Screen-reader names for [PREDEFINED_COLOR_HEX_LIST], same order. Without these every swatch
 * in the two colour pickers announces identically and the control is unusable with TalkBack.
 */
@get:StringRes
val PREDEFINED_COLOR_NAME_RES: List<Int> = listOf(
    R.string.color_white,
    R.string.color_red,
    R.string.color_blue,
    R.string.color_green,
    R.string.color_yellow,
    R.string.color_brown,
    R.string.color_orange,
    R.string.color_pink,
    R.string.color_purple,
)
