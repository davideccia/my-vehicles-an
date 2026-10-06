package com.davideccia.myvehicles.data

data class AppSettings(
    val locale: String = "",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val backupAgentUrl: String = "",
    val backupApiKey: String = ""
)
