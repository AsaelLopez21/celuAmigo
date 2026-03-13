package com.example.celuamigo

import com.example.celuamigo.services.FloatingBubbleService
import android.content.Intent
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
import androidx.core.net.toUri
import com.example.celuamigo.ui.theme.CeluamigoTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import com.example.celuamigo.helpers.CallHelper
import android.Manifest

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CeluamigoTheme {
                PermissionScreen()
            }
        }
    }
    private val callPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val number = intent.getStringExtra("CONTACT_NUMBER")
            if (number != null) {
                CallHelper.makePhoneCall(this, number)
                finish()
            }
        } else {
            Toast.makeText(this, "Permiso de llamada denegado", Toast.LENGTH_LONG).show()
        }
    }

    private val audioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            // Permiso concedido, volver al servicio para abrir composer
            val contactId = intent.getStringExtra("CONTACT_ID")
            val contactName = intent.getStringExtra("CONTACT_NAME")
            val contactNumber = intent.getStringExtra("CONTACT_NUMBER")

            if (contactId != null && contactName != null && contactNumber != null) {
                Toast.makeText(this, "Permiso concedido. Intenta de nuevo.", Toast.LENGTH_SHORT).show()
            }
            finish()
        } else {
            Toast.makeText(this, "Sin permiso no se puede grabar audio", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    override fun onResume() {
        super.onResume()

        if (intent.getBooleanExtra("REQUEST_CALL_PERMISSION", false)) {
            callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
        }

        if (intent.getBooleanExtra("REQUEST_AUDIO_PERMISSION", false)) {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    @Composable
    private fun PermissionScreen() {
        val hasOverlayPermission = Settings.canDrawOverlays(this)
        val scope                = rememberCoroutineScope()
        var isStarting           by remember { mutableStateOf(false) }

        Box(
            modifier        = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier            = Modifier.padding(24.dp),
            ) {

                Text("Celuamigo", style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(8.dp))

                if (!hasOverlayPermission) {
                    PermissionNeededContent(
                        onRequestPermission = {
                            startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    "package:$packageName".toUri(),
                                )
                            )
                        }
                    )
                } else {
                    PermissionGrantedContent(
                        isStarting = isStarting,
                        onActivate = {
                            if (!isStarting) {
                                isStarting = true
                                val intent = Intent(this@MainActivity, FloatingBubbleService::class.java)
                                startForegroundService(intent)
                                scope.launch {
                                    delay(500)
                                    finish()
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}


@Composable
private fun PermissionNeededContent(onRequestPermission: () -> Unit) {
    Text(
        text  = "Necesitamos permiso para mostrar la burbuja flotante sobre otras apps.",
        style = MaterialTheme.typography.bodyLarge,
    )
    Spacer(Modifier.height(16.dp))
    Button(onClick = onRequestPermission) {
        Text("Dar permiso")
    }
}

@Composable
private fun PermissionGrantedContent(
    isStarting: Boolean,
    onActivate: () -> Unit,
) {
    Text(
        text  = "Permiso concedido",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.secondary,
    )
    Spacer(Modifier.height(16.dp))
    Button(
        onClick  = onActivate,
        enabled  = !isStarting,
    ) {
        Text(if (isStarting) "Iniciando…" else "Activar burbuja")
    }
}
