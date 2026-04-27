package com.example.celuamigo.helpers

import android.content.Context
import android.provider.ContactsContract
import android.util.Log
import com.example.celuamigo.models.Contact

/**
 * Ayudante para obtener y gestionar contactos del dispositivo.
 */
object ContactsHelper {

    private val PROJECTION = arrayOf(
        ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
        ContactsContract.CommonDataKinds.Phone.NUMBER,
        ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
    )

    /**
     * Obtiene todos los contactos del teléfono, Google y SIM, eliminando duplicados.
     */
    fun getAllContacts(context: Context): List<Contact> {
        val contactsMap = mutableMapOf<String, Contact>()

        try {
            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                PROJECTION,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} COLLATE NOCASE ASC"
            )

            cursor?.use {
                val idColumn = it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameColumn = it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberColumn = it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val photoColumn = it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)

                while (it.moveToNext()) {
                    val id = it.getString(idColumn) ?: continue
                    val name = it.getString(nameColumn)?.trim() ?: "Sin nombre"
                    val phoneNumber = it.getString(numberColumn) ?: continue
                    val photoUri = it.getString(photoColumn)

                    val cleanNumber = cleanPhoneNumber(phoneNumber)
                    if (cleanNumber.isEmpty()) continue

                    // Clave para evitar duplicados del mismo contacto con el mismo número
                    val key = "$id-${cleanNumber.takeLast(10)}"

                    if (!contactsMap.containsKey(key)) {
                        contactsMap[key] = Contact(
                            id = id,
                            name = name,
                            phoneNumber = cleanNumber,
                            photoUri = photoUri,
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("ContactsHelper", "Error leyendo contactos: ${e.message}")
        }

        return contactsMap.values
            .sortedBy { it.name.lowercase() }
            .toList()
    }

    /**
     * Filtra una lista de contactos por nombre o número.
     */
    fun filterContacts(contacts: List<Contact>, query: String): List<Contact> {
        val trimmedQuery = query.trim()
        if (trimmedQuery.isBlank()) return contacts

        val cleanQuery = trimmedQuery.filter { it.isDigit() }
        
        return contacts.filter { contact ->
            val matchesName = contact.name.contains(trimmedQuery, ignoreCase = true)
            val matchesNumber = if (cleanQuery.isNotEmpty()) {
                val cleanNumber = contact.phoneNumber.filter { it.isDigit() }
                // Coincidencia parcial o variaciones comunes
                cleanNumber.contains(cleanQuery)
            } else false
            
            matchesName || matchesNumber
        }
    }

    /**
     * Obtiene una lista de contactos ordenada, poniendo los favoritos primero.
     */
    fun getSortedContactsWithFavorites(context: Context, favoriteIds: Set<String>): List<Contact> {
        return getAllContacts(context).sortedWith(
            compareByDescending<Contact> { favoriteIds.contains(it.id) }
                .thenBy { it.name.lowercase() }
        )
    }

    private fun cleanPhoneNumber(number: String): String {
        return number.replace(Regex("[^0-9+]"), "")
    }
}
