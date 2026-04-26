package com.example.celuamigo.models

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class ProblemCategory(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val description: String,
    val color: Color,
)


data class DiagnosticItem(
    val id: String,
    val title: String,
    val description: String,
)

sealed class DiagnosticResult {
    data class OK(val message: String) : DiagnosticResult()
    data class Warning(
        val message: String, 
        val solution: String,
        val actionLabel: String? = null,
        val actionIntent: String? = null,
        val secondaryActionLabel: String? = null,
        val secondaryActionIntent: String? = null
    ) : DiagnosticResult()
    data class Error(
        val message: String, 
        val solution: String,
        val actionLabel: String? = null,
        val actionIntent: String? = null,
        val secondaryActionLabel: String? = null,
        val secondaryActionIntent: String? = null
    ) : DiagnosticResult()
    data class Info(
        val message: String,
        val actionLabel: String? = null,
        val actionIntent: String? = null,
        val secondaryActionLabel: String? = null,
        val secondaryActionIntent: String? = null
    ) : DiagnosticResult()
}