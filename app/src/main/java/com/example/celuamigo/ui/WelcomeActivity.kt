package com.example.celuamigo.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.celuamigo.MainActivity
import com.example.celuamigo.helpers.PreferencesHelper
import com.example.celuamigo.ui.components.*
import com.example.celuamigo.ui.theme.CeluamigoTheme

/**
 * Actividad que gestiona el flujo de bienvenida y configuración inicial.
 */
class WelcomeActivity : ComponentActivity() {

    private val permissions = listOf(
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.CALL_PHONE,
    )

    private var currentPermissionIndex = 0

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        currentPermissionIndex++
        if (currentPermissionIndex < permissions.size) {
            requestNextPermission()
        }
    }

    private val overlayPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (Settings.canDrawOverlays(this)) {
            finishSetup()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (PreferencesHelper.isSetupComplete(this)) {
            openMainActivity()
            return
        }

        setContent {
            val systemTheme = isSystemInDarkTheme()
            val darkTheme by remember { 
                mutableStateOf(PreferencesHelper.isDarkTheme(this, systemTheme)) 
            }

            CeluamigoTheme(darkTheme = darkTheme) {
                WelcomeFlow()
            }
        }
    }

    @Composable
    private fun WelcomeFlow() {
        var currentPage by remember { mutableIntStateOf(0) }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            when (currentPage) {
                0 -> PrivacyNoticePage(onAccept = { currentPage = 1 })
                1 -> FirstStepsPage(onContinue = { currentPage = 2 })
                2 -> RequestPermissionsPage(
                    onRequestPermissions = {
                        currentPermissionIndex = 0
                        requestNextPermission()
                    },
                    onContinue = { currentPage = 3 }
                )
                3 -> OverlayPermissionPage(
                    onRequestOverlay = {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:$packageName")
                        )
                        overlayPermissionLauncher.launch(intent)
                    }
                )
            }
        }
    }

    private fun requestNextPermission() {
        permissionLauncher.launch(permissions[currentPermissionIndex])
    }

    override fun onResume() {
        super.onResume()
        if (Settings.canDrawOverlays(this) && !PreferencesHelper.isSetupComplete(this)) {
            finishSetup()
        }
    }

    private fun finishSetup() {
        PreferencesHelper.setSetupComplete(this, true)
        openMainActivity()
    }

    private fun openMainActivity() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
