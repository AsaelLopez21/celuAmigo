package com.example.celuamigo.models

import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Item de configuración de la app
 */
data class AppSettingItem(
    val id: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
)

/**
 * Acceso directo a ajustes del sistema
 */
data class SystemSettingItem(
    val id: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val action: String,
)
