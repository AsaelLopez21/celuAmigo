package com.example.celuamigo.helpers

import com.google.i18n.phonenumbers.PhoneNumberUtil
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast

/**
 * Ayudante para gestionar llamadas telefónicas normales y de WhatsApp.
 */
object CallHelper {

    /**
     * Realiza una llamada telefónica normal.
     * Requiere el permiso CALL_PHONE.
     */
    fun makePhoneCall(context: Context, phoneNumber: String) {
        try {
            val normalizedNumber = normalizePhoneNumber(phoneNumber)
            val intent = Intent(Intent.ACTION_CALL).apply {
                data = Uri.parse("tel:$normalizedNumber")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: SecurityException) {
            Toast.makeText(context, "Permiso de llamada denegado", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, "Error al llamar: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Intenta realizar una llamada directamente a través de WhatsApp.
     * Si no puede, abre un chat de WhatsApp con el contacto.
     */
    fun makeWhatsAppCall(context: Context, phoneNumber: String): Boolean {
        val contactId = getContactIdFromPhone(phoneNumber, context)
        if (contactId != null) {
            val whatsappDataId = findWhatsappVoipDataId(contactId, context)
            if (whatsappDataId != null) {
                if (launchWhatsappCall(whatsappDataId, context)) {
                    return true
                }
            }
        }
        return launchWhatsappChat(phoneNumber, context)
    }

    private fun getContactIdFromPhone(phoneNumber: String, context: Context): String? {
        val normalizedNumber = normalizePhoneNumber(phoneNumber)
        val uri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(normalizedNumber)
        )
        val projection = arrayOf(ContactsContract.PhoneLookup._ID)

        return try {
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.PhoneLookup._ID))
                } else null
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun findWhatsappVoipDataId(contactId: String, context: Context): Long? {
        val uri = ContactsContract.Data.CONTENT_URI
        val projection = arrayOf(ContactsContract.Data._ID)
        val selection = "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?"
        val selectionArgs = arrayOf(contactId, "vnd.android.cursor.item/vnd.com.whatsapp.voip.call")

        return try {
            context.contentResolver.query(uri, projection, selection, selectionArgs, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getLong(cursor.getColumnIndexOrThrow(ContactsContract.Data._ID))
                } else null
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun launchWhatsappCall(dataId: Long, context: Context): Boolean {
        return try {
            val uri = Uri.parse("content://com.android.contacts/data/$dataId")
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "vnd.android.cursor.item/vnd.com.whatsapp.voip.call")
                setPackage("com.whatsapp")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }

            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                true
            } else false
        } catch (e: Exception) {
            false
        }
    }

    private fun launchWhatsappChat(phoneNumber: String, context: Context): Boolean {
        return try {
            val normalizedNumber = normalizePhoneNumber(phoneNumber).replace("+", "")
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("https://api.whatsapp.com/send?phone=$normalizedNumber&text=")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)

            Toast.makeText(
                context,
                "Toca el ícono de teléfono arriba para llamar",
                Toast.LENGTH_LONG
            ).show()
            true
        } catch (e: Exception) {
            Toast.makeText(context, "WhatsApp no disponible", Toast.LENGTH_SHORT).show()
            false
        }
    }

    fun isWhatsAppInstalled(context: Context): Boolean {
        return try {
            context.packageManager.getPackageInfo("com.whatsapp", 0)
            true
        } catch (e: Exception) {
            false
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
