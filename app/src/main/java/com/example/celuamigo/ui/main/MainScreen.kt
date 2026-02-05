package com.example.celuamigo.ui.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.celuamigo.ui.Components.HelpFab

@Composable
fun MainScreen() {
    Box(
        modifier = Modifier.fillMaxSize()
    ) {

        // contenido
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            Text(
                text = "Celuamigo",
                style = MaterialTheme.typography.headlineLarge
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "¿En qué puedo ayudarte hoy?",
                style = MaterialTheme.typography.bodyLarge
            )
        }

        // FAB flotante
        HelpFab(
            onCallClick = {},
            onSettingsClick = {}
        )
    }
}
