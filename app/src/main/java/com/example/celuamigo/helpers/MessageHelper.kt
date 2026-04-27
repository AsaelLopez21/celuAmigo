package com.example.celuamigo.helpers

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.celuamigo.models.MessageChannel
import com.example.celuamigo.models.MessageType
import com.google.i18n.phonenumbers.PhoneNumberUtil
import java.io.File

/**
 * Ayudante para el envío de mensajes a través de diferentes canales (SMS, WhatsApp).
 */
object MessageHelper {

    /**
     * Gestiona la lógica de envío de mensajes basada en el tipo y canal.
     */
    fun handleSendMessage(context: Context, phoneNumber: String, data: String?, type: MessageType, channel: MessageChannel) {
        when {
            type == MessageType.TEXT -> {
                val message = data ?: ""
                if (channel == MessageChannel.SMS) {
                    sendSMS(context, phoneNumber, message)
                    Toast.makeText(context, "Enviando SMS...", Toast.LENGTH_SHORT).show()
                } else {
                    sendWhatsAppText(context, phoneNumber, message)
                    Toast.makeText(context, "Enviando por WhatsApp...", Toast.LENGTH_SHORT).show()
                }
            }
            type == MessageType.AUDIO && data != null -> {
                val audioFile = File(data)
                if (audioFile.exists()) {
                    if (channel == MessageChannel.WHATSAPP) {
                        sendWhatsAppAudio(context, phoneNumber, audioFile)
                    } else {
                        sendMMSAudio(context, phoneNumber, audioFile)
                    }
                    Toast.makeText(context, "Enviando audio...", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Error: El archivo de audio no existe", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    /**
     * Abre la aplicación de SMS del sistema con el destinatario y mensaje prellenados.
     */
    private fun sendSMS(context: Context, phoneNumber: String, message: String) {
        try {
            val normalizedNumber = normalizePhoneNumber(phoneNumber)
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

    /**
     * Abre WhatsApp con una conversación para el número y mensaje indicados.
     */
    private fun sendWhatsAppText(context: Context, phoneNumber: String, message: String): Boolean {
        return try {
            val normalizedNumber = normalizePhoneNumber(phoneNumber).replace("+", "")
            val encodedMessage = Uri.encode(message)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("https://wa.me/$normalizedNumber?text=$encodedMessage")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }

            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                true
            } else {
                Toast.makeText(context, "WhatsApp no está instalado", Toast.LENGTH_SHORT).show()
                false
            }
        } catch (e: Exception) {
            android.util.Log.e("MessageHelper", "Error WhatsApp texto: ${e.message}")
            Toast.makeText(context, "Error al abrir WhatsApp", Toast.LENGTH_SHORT).show()
            false
        }
    }

    /**
     * Comparte un archivo de audio a través de WhatsApp.
     */
    private fun sendWhatsAppAudio(context: Context, phoneNumber: String, audioFile: File): Boolean {
        return try {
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
                true
            } else {
                Toast.makeText(context, "WhatsApp no está instalado", Toast.LENGTH_SHORT).show()
                false
            }
        } catch (e: Exception) {
            android.util.Log.e("MessageHelper", "Error audio WhatsApp: ${e.message}")
            Toast.makeText(context, "Error al compartir audio", Toast.LENGTH_SHORT).show()
            false
        }
    }

    /**
     * Comparte un archivo de audio a través de MMS.
     */
    private fun sendMMSAudio(context: Context, phoneNumber: String, audioFile: File) {
        try {
            val normalizedNumber = normalizePhoneNumber(phoneNumber)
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
