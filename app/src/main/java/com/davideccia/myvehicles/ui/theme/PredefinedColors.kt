package com.davideccia.myvehicles.ui.theme

val PREDEFINED_COLOR_HEX_LIST: List<String> = listOf(
    "#FFCFEE", "#FEE985", "#FFFEAF", "#A2F0DA", "#AFF2FD",
    "#FCD7E9", "#FFD9A4", "#FDF7A2", "#C4E1F6", "#D9C0E7",
    "#6FB5CF", "#D98DDB", "#FCC037", "#FD6947", "#886653",
    "#A7CE5B", "#95B3EE", "#D5D1C9", "#D0B8F1", "#FF767F",
    "#F976B5", "#F87263", "#F6FF55", "#53E9E3", "#8698F3",
    "#FFFF70", "#FFBA7E", "#FFB1A8", "#6ECFF7", "#8D8A87",
    "#F2BCC4", "#FDEDD4", "#C4C089", "#E2C094", "#CDD1D9",
    "#B76C46"
)

val PREDEFINED_COLOR_INT_LIST: List<Int> = PREDEFINED_COLOR_HEX_LIST.map {
    android.graphics.Color.parseColor(it)
}
