package com.example.celuamigo.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.google.i18n.phonenumbers.PhoneNumberUtil
import java.io.File

object MessageHelper {

    /**
    abre app usuario solo presiona enviar
     */
    fun sendSMS(context: Context, phoneNumber: String, message: String) {
        try {
            val normalizedNumber = normalizePhoneNumber(phoneNumber)
            // android.util.Log.d("MessageHelper", "Abriendo SMS a: $normalizedNumber")

            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("smsto:$normalizedNumber")
                putExtra("sms_body", message)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }

            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
            } else {
                Toast.makeText(context, "No hay app de mensajes instalada", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            android.util.Log.e("MessageHelper", "Error SMS: ${e.message}")
            Toast.makeText(context, "Error al abrir mensajes", Toast.LENGTH_SHORT).show()
        }
    }

    fun sendWhatsAppText(context: Context, phoneNumber: String, message: String): Boolean {
        try {
            val normalizedNumber = normalizePhoneNumber(phoneNumber).replace("+", "")
            android.util.Log.d("MessageHelper", "Abriendo WhatsApp texto a: $normalizedNumber")

            val encodedMessage = Uri.encode(message)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("https://wa.me/$normalizedNumber?text=$encodedMessage")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }

            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                return true
            } else {
                Toast.makeText(context, "WhatsApp no está instalado", Toast.LENGTH_SHORT).show()
                return false
            }
        } catch (e: Exception) {
            android.util.Log.e("MessageHelper", "Error WhatsApp texto: ${e.message}")
            Toast.makeText(context, "Error al abrir WhatsApp", Toast.LENGTH_SHORT).show()
            return false
        }
    }

    fun sendWhatsAppAudio(context: Context, phoneNumber: String, audioFile: File): Boolean {
        try {
            android.util.Log.d("MessageHelper", "Compartiendo audio WhatsApp")

            val audioUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                audioFile
            )

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "audio/*"
                setPackage("com.whatsapp")
                putExtra(Intent.EXTRA_STREAM, audioUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            if (intent.resolveActivity(context.packageManager) != null) {
                val chooser = Intent.createChooser(intent, "Compartir audio")
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)
                return true
            } else {
                Toast.makeText(context, "WhatsApp no está instalado", Toast.LENGTH_SHORT).show()
                return false
            }
        } catch (e: Exception) {
            android.util.Log.e("MessageHelper", "Error audio WhatsApp: ${e.message}")
            Toast.makeText(context, "Error al compartir audio", Toast.LENGTH_SHORT).show()
            return false
        }
    }

    fun sendMMSAudio(context: Context, phoneNumber: String, audioFile: File) {
        try {
            val normalizedNumber = normalizePhoneNumber(phoneNumber)
            android.util.Log.d("MessageHelper", "Compartiendo audio MMS")

            val audioUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                audioFile
            )

            val intent = Intent(Intent.ACTION_SEND).apply {
                data = Uri.parse("smsto:$normalizedNumber")
                type = "audio/*"
                putExtra(Intent.EXTRA_STREAM, audioUri)
                putExtra("address", normalizedNumber)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            if (intent.resolveActivity(context.packageManager) != null) {
                val chooser = Intent.createChooser(intent, "Enviar audio")
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)  
                context.startActivity(chooser)
            } else {
                Toast.makeText(context, "No hay app de mensajes disponible", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            android.util.Log.e("MessageHelper", "Error MMS audio: ${e.message}")
            Toast.makeText(context, "Error al compartir audio", Toast.LENGTH_SHORT).show()
        }
    }

    private fun normalizePhoneNumber(phoneNumber: String, countryCode: String = "MX"): String {
        return try {
            val phoneUtil = PhoneNumberUtil.getInstance()
            val parsedNumber = phoneUtil.parse(phoneNumber, countryCode)
            phoneUtil.format(parsedNumber, PhoneNumberUtil.PhoneNumberFormat.E164)
        } catch (e: Exception) {
            val cleaned = phoneNumber.replace(Regex("[^0-9+]"), "")
            when {
                cleaned.startsWith("+") -> cleaned
                cleaned.length == 10 -> "+52$cleaned"
                else -> cleaned
            }
        }
    }
}