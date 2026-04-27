package com.example.celuamigo

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import com.example.celuamigo.helpers.CallHelper
import com.example.celuamigo.helpers.PreferencesHelper
import com.example.celuamigo.ui.WelcomeActivity
import com.example.celuamigo.ui.main.MainScreen
import com.example.celuamigo.ui.theme.CeluamigoTheme

/**
 * Actividad principal que sirve como punto de entrada después de la configuración.
 */
class MainActivity : ComponentActivity() {

    private val callPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            intent.getStringExtra("CONTACT_NUMBER")?.let { number ->
                CallHelper.makePhoneCall(this, number)
                finish()
            }
        } else {
            Toast.makeText(this, "Permiso de llamada denegado", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private val audioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            // El servicio escuchará el cambio de permiso o se puede enviar un broadcast
            sendBroadcast(Intent("com.example.celuamigo.AUDIO_PERMISSION_GRANTED").apply {
                putExtra("CONTACT_ID", intent.getStringExtra("CONTACT_ID"))
                putExtra("CONTACT_NAME", intent.getStringExtra("CONTACT_NAME"))
                putExtra("CONTACT_NUMBER", intent.getStringExtra("CONTACT_NUMBER"))
            })
        } else {
            Toast.makeText(this, "Sin permiso no se puede grabar audio", Toast.LENGTH_LONG).show()
        }
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!PreferencesHelper.isSetupComplete(this)) {
            startActivity(Intent(this, WelcomeActivity::class.java))
            finish()
            return
        }

        setContent {
            val systemTheme = isSystemInDarkTheme()
            var darkTheme by remember { 
                mutableStateOf(PreferencesHelper.isDarkTheme(this, systemTheme)) 
            }

            CeluamigoTheme(darkTheme = darkTheme) {
                MainScreen(
                    isDarkTheme = darkTheme,
                    onThemeToggle = {
                        darkTheme = !darkTheme
                        PreferencesHelper.setDarkTheme(this, darkTheme)
                    },
                    onFinish = { finish() }
                )
            }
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
}
