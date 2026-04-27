package com.example.celuamigo.ui.components

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelStoreOwner
import androidx.savedstate.SavedStateRegistryOwner
import com.example.celuamigo.models.Contact

/**
 * Ventana flotante que muestra la lista de contactos para realizar llamadas.
 */
class FloatingContactsWindow(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    viewModelStoreOwner: ViewModelStoreOwner,
    savedStateRegistryOwner: SavedStateRegistryOwner,
) : BaseFloatingWindow(context, lifecycleOwner, viewModelStoreOwner, savedStateRegistryOwner) {

    fun show(
        contacts: List<Contact>,
        favoriteIds: Set<String>,
        onCallNormal: (Contact) -> Unit,
        onCallWhatsApp: (Contact) -> Unit,
        onClose: () -> Unit,
    ) {
        showInternal {
            ContactsFloatingUI(
                contacts       = contacts,
                favoriteIds    = favoriteIds,
                onCallNormal   = onCallNormal,
                onCallWhatsApp = onCallWhatsApp,
                onClose        = {
                    dismiss()
                    onClose()
                }
            )
        }
    }
}

@Composable
private fun ContactsFloatingUI(
    contacts: List<Contact>,
    favoriteIds: Set<String>,
    onCallNormal: (Contact) -> Unit,
    onCallWhatsApp: (Contact) -> Unit,
    onClose: () -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredContacts = remember(searchQuery, contacts) {
        val trimmedQuery = searchQuery.trim()
        if (trimmedQuery.isBlank()) {
            contacts
        } else {
            contacts.filter { contact ->
                val matchesName = contact.name.contains(trimmedQuery, ignoreCase = true)
                val cleanQuery = trimmedQuery.filter { it.isDigit() }
                val matchesNumber = if (cleanQuery.isNotEmpty()) {
                    contact.phoneNumber.filter { it.isDigit() }.contains(cleanQuery)
                } else false
                matchesName || matchesNumber
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.Center,
    ) {
        WindowWrapper(
            title = "Llamar a...",
            onClose = onClose,
            modifier = Modifier.clickable(enabled = false) { }
        ) {
            SearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Buscar nombre o número..."
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), thickness = 1.dp)

            if (filteredContacts.isEmpty()) {
                val message = if (contacts.isEmpty()) "No hay contactos" else "No se encontraron resultados"
                EmptyState(message)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(filteredContacts) { contact ->
                        ContactItemLarge(
                            contact        = contact,
                            isFavorite     = favoriteIds.contains(contact.id),
                            onCallNormal   = { onCallNormal(contact) },
                            onCallWhatsApp = { onCallWhatsApp(contact) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactItemLarge(
    contact: Contact,
    isFavorite: Boolean,
    onCallNormal: () -> Unit,
    onCallWhatsApp: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            if (isFavorite) 2.dp else 1.5.dp,
            if (isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 16.dp),
            ) {
                ContactAvatar(name = contact.name)

                Spacer(Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = contact.name,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (isFavorite) {
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                Icons.Default.Star,
                                contentDescription = "Favorito",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Text(
                        text = contact.phoneNumber,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = onCallNormal,
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = "Llamada\nnormal",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp,
                    )
                }

                Button(
                    onClick = onCallWhatsApp,
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = "Llamada \nWhatsApp",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp,
                    )
                }
            }
        }
    }
}
