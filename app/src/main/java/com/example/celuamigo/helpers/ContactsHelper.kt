package com.example.celuamigo.helpers

import android.content.Context
import android.provider.ContactsContract
import android.util.Log
import com.example.celuamigo.models.Contact

object ContactsHelper {

    /**
      contactos telefono, google y sim
     */
    fun getAllContacts(context: Context): List<Contact> {
        val contactsMap = mutableMapOf<String, Contact>()

        val uris = listOf(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
        )

        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
        )

        uris.forEach { uri ->
            try {
                val cursor = context.contentResolver.query(
                    uri,
                    projection,
                    null,
                    null,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " COLLATE NOCASE ASC"
                )

                cursor?.use {
                    val idColumn     = it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                    val nameColumn   = it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                    val numberColumn = it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    val photoColumn  = it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)

                    while (it.moveToNext()) {
                        val id          = it.getString(idColumn) ?: continue
                        val name        = it.getString(nameColumn)?.trim() ?: "Sin nombre"
                        val phoneNumber = it.getString(numberColumn) ?: continue
                        val photoUri    = it.getString(photoColumn)

                        val cleanNumber = cleanPhoneNumber(phoneNumber)
                        if (cleanNumber.isEmpty()) continue

                        // Usar id mas numero
                        val key = "$id-${cleanNumber.takeLast(10)}"

                        if (!contactsMap.containsKey(key)) {
                            contactsMap[key] = Contact(
                                id          = id,
                                name        = name,
                                phoneNumber = cleanNumber,
                                photoUri    = photoUri,
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("ContactsHelper", "Error leyendo contactos: ${e.message}")
            }
        }

        return contactsMap.values
            .sortedBy { it.name.lowercase() }
            .toList()
    }

    private fun cleanPhoneNumber(number: String): String {
        return number.replace(Regex("[^0-9+]"), "")
    }
}