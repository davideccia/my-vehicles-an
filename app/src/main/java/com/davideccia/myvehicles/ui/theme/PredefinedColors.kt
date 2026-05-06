package com.davideccia.myvehicles.ui.theme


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
