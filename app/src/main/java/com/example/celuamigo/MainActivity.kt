package com.example.celuamigo

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.celuamigo.services.FloatingBubbleService
import com.example.celuamigo.ui.WelcomeActivity
import com.example.celuamigo.ui.theme.CeluamigoTheme
import com.example.celuamigo.helpers.CallHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!isSetupComplete()) {
            startActivity(Intent(this, WelcomeActivity::class.java))
            finish()
            return
        }

        setContent {
            val prefs = remember { getSharedPreferences("celuamigo_prefs", Context.MODE_PRIVATE) }
            val systemTheme = isSystemInDarkTheme()
            var darkTheme by remember { 
                mutableStateOf(prefs.getBoolean("dark_theme", systemTheme)) 
            }

            CeluamigoTheme(darkTheme = darkTheme) {
                MainScreen(
                    isDarkTheme = darkTheme,
                    onThemeToggle = {
                        darkTheme = !darkTheme
                        prefs.edit().putBoolean("dark_theme", darkTheme).apply()
                    }
                )
            }
        }
    }

    private fun isSetupComplete(): Boolean {
        return getSharedPreferences("celuamigo_prefs", MODE_PRIVATE)
            .getBoolean("setup_complete", false)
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
    private fun MainScreen(
        isDarkTheme: Boolean,
        onThemeToggle: () -> Unit
    ) {
        val scope = rememberCoroutineScope()
        var isStarting by remember { mutableStateOf(false) }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                IconButton(
                    onClick = onThemeToggle,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                ) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                        contentDescription = "Cambiar tema",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "Celuamigo",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "Tu asistente de llamadas",
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(Modifier.height(48.dp))

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "Toca el botón para activar la burbuja flotante",
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    Spacer(Modifier.height(24.dp))

                    Button(
                        onClick = {
                            if (!isStarting) {
                                isStarting = true
                                val intent = Intent(this@MainActivity, FloatingBubbleService::class.java)
                                startForegroundService(intent)
                                scope.launch {
                                    delay(500)
                                    finish()
                                }
                            }
                        },
                        enabled = !isStarting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = if (isStarting) "Iniciando…" else "Activar burbuja",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    Spacer(Modifier.height(32.dp))

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = "La app se cerrará y verás un botón flotante en tu pantalla. Tócalo para comenzar a usar la app.",
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 22.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }
        }
    }
}
