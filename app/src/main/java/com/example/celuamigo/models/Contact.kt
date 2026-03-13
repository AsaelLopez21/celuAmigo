package com.example.celuamigo.models

data class Contact(
    val id: String,
    val name: String,
    val phoneNumber: String,
    val photoUri: String? = null,
    val hasWhatsApp: Boolean = false,
)