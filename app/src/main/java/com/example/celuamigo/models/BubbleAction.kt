package com.example.celuamigo.models

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class BubbleAction(
    val id: String,
    val icon: ImageVector,
    val label: String,
    val color: Color,
)