package com.example.celuamigo.helpers

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log

object SystemSettingsHelper {

    fun openSoundSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_SOUND_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e("SystemSettings", "Error abriendo sonido: ${e.message}")
        }
    }

    fun openDisplaySettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e("SystemSettings", "Error abriendo pantalla: ${e.message}")
        }
    }

    fun openAccessibilitySettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e("SystemSettings", "Error abriendo accesibilidad: ${e.message}")
        }
    }

    fun openWifiSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e("SystemSettings", "Error abriendo WiFi: ${e.message}")
        }
    }

    fun openDataUsageSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_DATA_USAGE_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e("SystemSettings", "Error abriendo datos: ${e.message}")
        }
    }
}