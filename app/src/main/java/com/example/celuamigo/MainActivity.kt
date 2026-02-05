package com.example.celuamigo

import com.example.celuamigo.Services.FloatingBubbleService
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                PermissionScreen()
            }
        }
    }

    @Composable
    private fun PermissionScreen() {
        val hasPermission = Settings.canDrawOverlays(this)
        val scope = rememberCoroutineScope()
        var isStarting by remember { mutableStateOf(false) }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = "Celuamigo",
                    style = MaterialTheme.typography.headlineLarge
                )

                Spacer(modifier = Modifier.height(8.dp))

                if (!hasPermission) {
                    Text(
                        text = "Necesitamos permiso para mostrar la burbuja flotante",
                        style = MaterialTheme.typography.bodyLarge
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:$packageName")
                            )
                            startActivity(intent)
                        }
                    ) {
                        Text("Dar permiso")
                    }
                } else {
                    Text(
                        text = "✓ Permiso concedido",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            if (!isStarting) {
                                isStarting = true
                                val intent = Intent(this@MainActivity, FloatingBubbleService::class.java)

                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    startForegroundService(intent)
                                } else {
                                    startService(intent)
                                }

                                // Dar tiempo al servicio para iniciar antes de cerrar
                                scope.launch {
                                    delay(500)
                                    finish()
                                }
                            }
                        },
                        enabled = !isStarting
                    ) {
                        Text(if (isStarting) "Iniciando..." else "Activar burbuja")
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Refrescar UI cuando regrese de los ajustes
    }
}