package com.example.celuamigo.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HelpFab(
    onCallClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    var isOpen by remember { mutableStateOf(false) }

    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        AnimatedVisibility(visible = isOpen) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                MiniFab(
                    icon = Icons.Default.Call,
                    label = "Llamar",
                    onClick = {
                        isOpen = false
                        onCallClick()
                    }
                )

                MiniFab(
                    icon = Icons.Default.Settings,
                    label = "Ajustes",
                    onClick = {
                        isOpen = false
                        onSettingsClick()
                    }
                )
            }
        }

        FloatingActionButton(
            modifier = Modifier.size(72.dp),
            onClick = { isOpen = !isOpen },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(
                imageVector = if (isOpen)
                    Icons.Default.Close
                else
                    Icons.AutoMirrored.Filled.Help,
                contentDescription = "Ayuda",
                modifier = Modifier.size(36.dp)
            )
        }
    }
}

@Composable
fun MiniFab(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.secondary,
        contentColor = MaterialTheme.colorScheme.onSecondary,
        icon = { Icon(icon, contentDescription = label) },
        text = {
            Text(
                text = label,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    )
}