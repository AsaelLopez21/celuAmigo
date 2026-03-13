package com.example.celuamigo.ui
import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.celuamigo.helpers.CallHelper
import com.example.celuamigo.helpers.ContactsHelper
import com.example.celuamigo.models.Contact
import com.example.celuamigo.ui.theme.CeluamigoTheme
import com.example.celuamigo.ui.theme.BluePrimary
import com.example.celuamigo.ui.theme.GreenSecondary


class ContactsActivity : ComponentActivity() {

    private var contacts by mutableStateOf<List<Contact>>(emptyList())
    private var hasPermission by mutableStateOf(false)
    private var pendingContact: Contact? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) {
            loadContacts()
        }
    }

    private val callPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingContact?.let { makeNormalCall(it) }
        }
        pendingContact = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        checkPermissions()

        setContent {
            CeluamigoTheme {
                ContactsScreen(
                    contacts       = contacts,
                    hasPermission  = hasPermission,
                    onRequestPermission = { requestContactsPermission() },
                    onContactClick = { contact -> showCallOptions(contact) },
                    onBack         = { finish() }
                )
            }
        }
    }

    private fun checkPermissions() {
        hasPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            loadContacts()
        }
    }

    private fun requestContactsPermission() {
        permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
    }

    private fun loadContacts() {
        contacts = ContactsHelper.getAllContacts(this)
    }

    private fun showCallOptions(contact: Contact) {
        val hasWhatsApp = CallHelper.isWhatsAppInstalled(this)

        // Mostrar diálogo con opciones de llamada
        val builder = android.app.AlertDialog.Builder(this)
        builder.setTitle("Llamar a ${contact.name}")

        val options = mutableListOf<String>()
        options.add("Llamada normal")
        if (hasWhatsApp) {
            options.add("Llamada por WhatsApp")
        }

        builder.setItems(options.toTypedArray()) { dialog, which ->
            when (which) {
                0 -> makeNormalCall(contact)
                1 -> makeWhatsAppCall(contact)
            }
            dialog.dismiss()
        }

        builder.setNegativeButton("Cancelar") { dialog, _ ->
            dialog.dismiss()
        }

        builder.show()
    }

    private fun makeNormalCall(contact: Contact) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE)
            == PackageManager.PERMISSION_GRANTED
        ) {
            CallHelper.makePhoneCall(this, contact.phoneNumber)
        } else {
            pendingContact = contact
            callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
        }
    }

    private fun makeWhatsAppCall(contact: Contact) {
        CallHelper.makeWhatsAppCall(this, contact.phoneNumber)
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsScreen(
    contacts: List<Contact>,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onContactClick: (Contact) -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Llamar a...") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BluePrimary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                !hasPermission -> {
                    PermissionNeeded(onRequestPermission)
                }
                contacts.isEmpty() -> {
                    EmptyContactsView()
                }
                else -> {
                    ContactsList(contacts, onContactClick)
                }
            }
        }
    }
}

@Composable
private fun PermissionNeeded(onRequestPermission: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Person,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = BluePrimary,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Permiso necesario",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Necesitamos acceso a tus contactos para mostrarte la lista y poder llamar.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onRequestPermission) {
            Text("Dar permiso")
        }
    }
}

@Composable
private fun EmptyContactsView() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Person,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = Color.Gray,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "No hay contactos",
            style = MaterialTheme.typography.titleLarge,
            color = Color.Gray,
        )
    }
}

@Composable
private fun ContactsList(
    contacts: List<Contact>,
    onContactClick: (Contact) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp),
    ) {
        items(contacts) { contact ->
            ContactItem(
                contact = contact,
                onClick = { onContactClick(contact) }
            )
        }
    }
}

@Composable
private fun ContactItem(
    contact: Contact,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(BluePrimary),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = contact.name.firstOrNull()?.uppercase() ?: "?",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        Spacer(Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = contact.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = contact.phoneNumber,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray,
                maxLines = 1,
            )
        }

        Icon(
            imageVector = Icons.Default.Call,
            contentDescription = "Llamar",
            tint = GreenSecondary,
            modifier = Modifier.size(24.dp),
        )
    }

    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.3f))
}
