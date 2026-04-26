package com.example.celuamigo.services

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.Toast
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.celuamigo.MainActivity
import com.example.celuamigo.R
import com.example.celuamigo.helpers.CallHelper
import com.example.celuamigo.helpers.ContactsHelper
import com.example.celuamigo.utils.DiagnosticsHelper
import com.example.celuamigo.helpers.SystemSettingsHelper
import com.example.celuamigo.helpers.PreferencesHelper
import com.example.celuamigo.model.AppSettingItem
import com.example.celuamigo.model.SystemSettingItem
import com.example.celuamigo.models.*
import com.example.celuamigo.recorder.AudioRecorder
import com.example.celuamigo.ui.components.*
import com.example.celuamigo.ui.theme.*
import com.example.celuamigo.utils.MessageHelper
import java.io.File

class FloatingBubbleService : Service(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry            = LifecycleRegistry(this)
    private val _viewModelStore              = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore
        get() = _viewModelStore
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    private var windowManager: WindowManager? = null
    private var containerView: FrameLayout?   = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private var dragInitialX = 0
    private var dragInitialY = 0

    private var contactsWindow: FloatingContactsWindow? = null
    private var dialerWindow: FloatingDialerWindow? = null
    private var messagesWindow: FloatingMessagesWindow? = null
    private var messageComposerWindow: FloatingMessageComposerWindow? = null
    private var diagnosticsWindow: FloatingDiagnosticsWindow? = null
    private var diagnosticDetailWindow: FloatingDiagnosticDetailWindow? = null
    private var settingsWindow: FloatingSettingsWindow? = null
    private var favoritesWindow: FloatingFavoritesWindow? = null
    private var customizeBubbleWindow: FloatingCustomizeBubbleWindow? = null
    private var helpWindow: FloatingHelpWindow? = null

    private val _bubbleOrder = mutableStateOf<List<String>>(emptyList())

    private val audioPermissionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "com.example.celuamigo.AUDIO_PERMISSION_GRANTED") {
                val contactId = intent.getStringExtra("CONTACT_ID") ?: ""
                val name = intent.getStringExtra("CONTACT_NAME") ?: ""
                val number = intent.getStringExtra("CONTACT_NUMBER") ?: ""
                
                val contact = Contact(contactId, name, number)
                openMessageComposer(contact, MessageType.AUDIO)
            }
        }
    }

    companion object {
        private const val CHANNEL_ID      = "celuamigo_bubble_channel"
        private const val NOTIFICATION_ID = 101
    }

    override fun onCreate() {
        super.onCreate()

        AudioRecorder.initialize(this)

        _bubbleOrder.value = PreferencesHelper.getBubbleActionOrder(this)


        try {
            savedStateRegistryController.performRestore(null)
        } catch (e: IllegalStateException) {
        }

        lifecycleRegistry.currentState = Lifecycle.State.CREATED

        startForegroundWithNotification()
        setupWindowParams()
        setupFloatingView()

        val receiverFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Context.RECEIVER_NOT_EXPORTED
        } else {
            0
        }
        val filter = IntentFilter("com.example.celuamigo.AUDIO_PERMISSION_GRANTED")
        registerReceiver(audioPermissionReceiver, filter, receiverFlag)
    }

    override fun onDestroy() {
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        _viewModelStore.clear()
        
        try {
            unregisterReceiver(audioPermissionReceiver)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        dismissActiveWindow()
        
        try {
            containerView?.let { windowManager?.removeView(it) }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        super.onDestroy()
    }

    private fun dismissActiveWindow() {
        contactsWindow?.dismiss()
        contactsWindow = null

        dialerWindow?.dismiss()
        dialerWindow = null
        
        messagesWindow?.dismiss()
        messagesWindow = null
        
        messageComposerWindow?.dismiss()
        messageComposerWindow = null
        
        diagnosticsWindow?.dismiss()
        diagnosticsWindow = null
        
        diagnosticDetailWindow?.dismiss()
        diagnosticDetailWindow = null
        
        settingsWindow?.dismiss()
        settingsWindow = null
        
        favoritesWindow?.dismiss()
        favoritesWindow = null
        
        customizeBubbleWindow?.dismiss()
        customizeBubbleWindow = null
        
        helpWindow?.dismiss()
        helpWindow = null
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundWithNotification() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Burbuja Flotante",
            NotificationManager.IMPORTANCE_LOW,
        ).apply { description = "Mantiene Celuamigo activo" }

        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(channel)

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Celuamigo activo")
            .setContentText("Toca la burbuja para ver opciones")
            .setSmallIcon(R.drawable.logo)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        startForeground(NOTIFICATION_ID, notification)
    }

    private fun setupWindowParams() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY

        layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 200
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupFloatingView() {
        val draggableContainer = DraggableFrameLayout(this).also { frame ->
            frame.setViewTreeLifecycleOwner(this)
            frame.setViewTreeViewModelStoreOwner(this)
            frame.setViewTreeSavedStateRegistryOwner(this)
        }

        containerView = draggableContainer

        draggableContainer.onDragMove = { dx, dy ->
            layoutParams?.x = (dragInitialX + dx).toInt()
            layoutParams?.y = (dragInitialY + dy).toInt()
            windowManager?.updateViewLayout(containerView, layoutParams)
        }

        draggableContainer.onDragStart = {
            dragInitialX = layoutParams?.x ?: 0
            dragInitialY = layoutParams?.y ?: 0
        }

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                val prefs = remember { getSharedPreferences("celuamigo_prefs", Context.MODE_PRIVATE) }
                val systemTheme = isSystemInDarkTheme()
                val darkTheme by remember { 
                    mutableStateOf(prefs.getBoolean("dark_theme", systemTheme)) 
                }
                
                val orderIds by _bubbleOrder

                CeluamigoTheme(darkTheme = darkTheme) {
                    FloatingBubble(
                        onAction = { id -> handleAction(id) },
                        orderIds = orderIds
                    )
                }
            }
        }

        draggableContainer.addView(composeView)

        try {
            windowManager?.addView(containerView, layoutParams)
            lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        } catch (e: Exception) {
            e.printStackTrace()
            stopSelf()
        }
    }

    private fun handleAction(id: String) {
        when (id) {
            "call"     -> onCallRequested()
            "dial"     -> onDialRequested()
            "messages" -> onMessagesRequested()
            "settings" -> onSettingsRequested()
            "fix"      -> onFixRequested()
            "close"    -> stopSelf()
        }
    }

    private fun onCallRequested() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            Toast.makeText(this, "Se necesita permiso de contactos", Toast.LENGTH_LONG).show()
            return
        }

        dismissActiveWindow()

        val favoriteIds = PreferencesHelper.getFavoriteContactIds(this)
        val contacts = ContactsHelper.getAllContacts(this).sortedWith(
            compareByDescending<Contact> { favoriteIds.contains(it.id) }
                .thenBy { it.name.lowercase() }
        )

        contactsWindow = FloatingContactsWindow(
            context                  = this,
            lifecycleOwner           = this,
            viewModelStoreOwner      = this,
            savedStateRegistryOwner  = this,
        )

        contactsWindow?.show(
            contacts       = contacts,
            favoriteIds    = favoriteIds,
            onCallNormal   = { contact -> makeNormalCall(contact.phoneNumber) },
            onCallWhatsApp = { contact -> makeWhatsAppCall(contact) },
            onClose        = { contactsWindow = null }
        )
    }

    private fun onDialRequested() {
        dismissActiveWindow()

        dialerWindow = FloatingDialerWindow(
            context                  = this,
            lifecycleOwner           = this,
            viewModelStoreOwner      = this,
            savedStateRegistryOwner  = this,
        )

        dialerWindow?.show(
            onDial = { number -> makeNormalCall(number) },
            onClose = { dialerWindow = null }
        )
    }

    private fun makeNormalCall(phoneNumber: String) {
        contactsWindow?.dismiss()
        contactsWindow = null
        dialerWindow?.dismiss()
        dialerWindow = null

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE)
            == PackageManager.PERMISSION_GRANTED
        ) {
            CallHelper.makePhoneCall(this, phoneNumber)
        } else {
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                putExtra("REQUEST_CALL_PERMISSION", true)
                putExtra("CONTACT_NUMBER", phoneNumber)
            }
            startActivity(intent)
        }
    }

    private fun makeWhatsAppCall(contact: Contact) {
        contactsWindow?.dismiss()
        contactsWindow = null
        CallHelper.makeWhatsAppCall(this, contact.phoneNumber)
    }

    private fun onMessagesRequested() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            Toast.makeText(this, "Se necesita permiso de contactos", Toast.LENGTH_LONG).show()
            return
        }

        dismissActiveWindow()

        val favoriteIds = PreferencesHelper.getFavoriteContactIds(this)
        val contacts = ContactsHelper.getAllContacts(this).sortedWith(
            compareByDescending<Contact> { favoriteIds.contains(it.id) }
                .thenBy { it.name.lowercase() }
        )

        messagesWindow = FloatingMessagesWindow(
            context                  = this,
            lifecycleOwner           = this,
            viewModelStoreOwner      = this,
            savedStateRegistryOwner  = this,
        )

        messagesWindow?.show(
            contacts      = contacts,
            favoriteIds   = favoriteIds,
            onSendMessage = { contact, messageType ->
                messagesWindow?.dismiss()
                messagesWindow = null

                if (messageType == MessageType.AUDIO) {
                    checkAudioPermissionAndOpen(contact, messageType)
                } else {
                    openMessageComposer(contact, messageType)
                }
            },
            onClose = { messagesWindow = null }
        )
    }

    private fun checkAudioPermissionAndOpen(contact: Contact, messageType: MessageType) {
        val hasPermission = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            openMessageComposer(contact, messageType)
        } else {
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                putExtra("REQUEST_AUDIO_PERMISSION", true)
                putExtra("CONTACT_ID", contact.id)
                putExtra("CONTACT_NAME", contact.name)
                putExtra("CONTACT_NUMBER", contact.phoneNumber)
            }
            startActivity(intent)
        }
    }

    private fun openMessageComposer(contact: Contact, messageType: MessageType) {
        dismissActiveWindow()
        
        messageComposerWindow = FloatingMessageComposerWindow(
            context                  = this,
            lifecycleOwner           = this,
            viewModelStoreOwner      = this,
            savedStateRegistryOwner  = this,
        )

        messageComposerWindow?.show(
            contact     = contact,
            messageType = messageType,
            onSend      = { message, channel ->
                messageComposerWindow?.dismiss()
                messageComposerWindow = null
                handleSendMessage(contact, message, messageType, channel)
            },
            onClose = { messageComposerWindow = null }
        )
    }

    private fun handleSendMessage(
        contact: Contact,
        messageOrFilePath: String?,
        messageType: MessageType,
        channel: MessageChannel
    ) {
        when {
            messageType == MessageType.TEXT && channel == MessageChannel.SMS -> {
                MessageHelper.sendSMS(this, contact.phoneNumber, messageOrFilePath ?: "")
                Toast.makeText(this, "ENVIAR en la app de mensajes", Toast.LENGTH_LONG).show()
            }
            messageType == MessageType.TEXT && channel == MessageChannel.WHATSAPP -> {
                MessageHelper.sendWhatsAppText(this, contact.phoneNumber, messageOrFilePath ?: "")
                Toast.makeText(this, "ENVIAR en WhatsApp", Toast.LENGTH_LONG).show()
            }
            messageType == MessageType.AUDIO && channel == MessageChannel.WHATSAPP -> {
                messageOrFilePath?.let { path ->
                    val audioFile = File(path)
                    if (audioFile.exists()) {
                        MessageHelper.sendWhatsAppAudio(this, contact.phoneNumber, audioFile)
                        Toast.makeText(this, "ENVIAR en WhatsApp", Toast.LENGTH_LONG).show()
                    }
                }
            }
            messageType == MessageType.AUDIO && channel == MessageChannel.SMS -> {
                messageOrFilePath?.let { path ->
                    val audioFile = File(path)
                    if (audioFile.exists()) {
                        MessageHelper.sendMMSAudio(this, contact.phoneNumber, audioFile)
                        Toast.makeText(this, "ENVIAR en la app de mensajes", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    private fun onSettingsRequested() {
        dismissActiveWindow()
        
        val appSettings = buildAppSettings()
        val systemSettings = buildSystemSettings()
        
        settingsWindow = FloatingSettingsWindow(
            context                  = this,
            lifecycleOwner           = this,
            viewModelStoreOwner      = this,
            savedStateRegistryOwner  = this,
        )

        settingsWindow?.show(
            appSettings          = appSettings,
            systemSettings       = systemSettings,
            onAppSettingClick    = { setting ->
                handleAppSetting(setting)
            },
            onSystemSettingClick = { setting ->
                handleSystemSetting(setting)
            },
            onClose = { 
                settingsWindow = null 
            }
        )
    }

    private fun buildAppSettings(): List<AppSettingItem> {
        return listOf(
            AppSettingItem(
                id = "favorites",
                title = "Contactos favoritos",
                description = "Elige los contactos que más llamas",
                icon = Icons.Default.Star,
            ),
            AppSettingItem(
                id = "customize_bubble",
                title = "Personalizar burbuja",
                description = "Cambia el orden de las acciones",
                icon = Icons.Default.Tune,
            ),
            AppSettingItem(
                id = "help",
                title = "Ayuda y tutoriales",
                description = "Aprende a usar Celuamigo",
                icon = Icons.Default.Help,
            ),
        )
    }

    private fun buildSystemSettings(): List<SystemSettingItem> {
        return listOf(
            SystemSettingItem(
                id = "sound",
                title = "Sonido y volumen",
                description = "Ajusta el volumen del timbre y notificaciones",
                icon = Icons.Default.VolumeUp,
                action = "sound",
            ),
            SystemSettingItem(
                id = "display",
                title = "Tamaño de letra y pantalla",
                description = "Cambia el tamaño de letra y brillo",
                icon = Icons.Default.TextFields,
                action = "display",
            ),
            SystemSettingItem(
                id = "accessibility",
                title = "Accesibilidad",
                description = "Opciones para facilitar el uso del teléfono",
                icon = Icons.Default.Accessibility,
                action = "accessibility",
            ),
            SystemSettingItem(
                id = "wifi",
                title = "WiFi",
                description = "Conectar a redes WiFi",
                icon = Icons.Default.Wifi,
                action = "wifi",
            ),
            SystemSettingItem(
                id = "data",
                title = "Datos móviles",
                description = "Activar o desactivar datos móviles",
                icon = Icons.Default.DataUsage,
                action = "data",
            ),
        )
    }

    private fun handleAppSetting(setting: AppSettingItem) {
        when (setting.id) {
            "favorites" -> openFavoritesManager()
            "customize_bubble" -> openBubbleCustomization()
            "help" -> openHelp()
        }
    }

    private fun handleSystemSetting(setting: SystemSettingItem) {
        dismissActiveWindow()
        
        when (setting.action) {
            "sound" -> SystemSettingsHelper.openSoundSettings(this)
            "display" -> SystemSettingsHelper.openDisplaySettings(this)
            "accessibility" -> SystemSettingsHelper.openAccessibilitySettings(this)
            "wifi" -> SystemSettingsHelper.openWifiSettings(this)
            "data" -> SystemSettingsHelper.openDataUsageSettings(this)
        }
    }

    private fun openFavoritesManager() {
        dismissActiveWindow()
        
        val allContacts = ContactsHelper.getAllContacts(this)
        val favoriteIds = PreferencesHelper.getFavoriteContactIds(this)
        
        favoritesWindow = FloatingFavoritesWindow(
            context                  = this,
            lifecycleOwner           = this,
            viewModelStoreOwner      = this,
            savedStateRegistryOwner  = this,
        )
        
        favoritesWindow?.show(
            allContacts      = allContacts,
            favoriteIds      = favoriteIds,
            onToggleFavorite = { contact ->
                PreferencesHelper.toggleFavorite(this, contact.id)
            },
            onBack = {
                favoritesWindow = null
                onSettingsRequested()
            }
        )
    }

    private fun openBubbleCustomization() {
        dismissActiveWindow()
        
        val currentActions = buildBubbleActions(
            primary = BluePrimary,
            secondary = GreenSecondary,
            tertiary = StatusWarning,
            surfaceVariant = Color(0xFFE5E7EB),
            orderIds = _bubbleOrder.value
        )
        
        customizeBubbleWindow = FloatingCustomizeBubbleWindow(
            context                  = this,
            lifecycleOwner           = this,
            viewModelStoreOwner      = this,
            savedStateRegistryOwner  = this,
        )
        
        customizeBubbleWindow?.show(
            actions   = currentActions,
            onReorder = { newOrder ->
                val orderIds = newOrder.map { it.id }
                PreferencesHelper.saveBubbleActionOrder(this, orderIds)
                _bubbleOrder.value = orderIds
            },
            onBack = {
                customizeBubbleWindow = null
                onSettingsRequested()
            }
        )
    }

    private fun openHelp() {
        dismissActiveWindow()
        
        val topics = buildHelpTopics()
        
        helpWindow = FloatingHelpWindow(
            context                  = this,
            lifecycleOwner           = this,
            viewModelStoreOwner      = this,
            savedStateRegistryOwner  = this,
        )
        
        helpWindow?.show(
            topics       = topics,
            onTopicClick = { topic ->
                // Los pasos ya se muestran al expandir
            },
            onBack = {
                helpWindow = null
                onSettingsRequested()
            }
        )
    }

    private fun buildHelpTopics(): List<HelpTopic> {
        return listOf(
            HelpTopic(
                id = "how_to_call",
                title = "Cómo hacer una llamada",
                description = "Aprende a llamar a tus contactos",
                icon = Icons.Default.Call,
                steps = listOf(
                    "Toca la burbuja flotante de Celuamigo",
                    "Selecciona la opción 'Llamadas'",
                    "Busca el contacto que quieres llamar",
                    "Elige si llamar normal o por WhatsApp",
                    "Espera a que contesten"
                )
            ),
            HelpTopic(
                id = "how_to_message",
                title = "Cómo enviar un mensaje",
                description = "Envía mensajes de texto o WhatsApp",
                icon = Icons.Default.Message,
                steps = listOf(
                    "Toca la burbuja flotante",
                    "Selecciona 'Mensajes'",
                    "Elige el contacto",
                    "Escribe tu mensaje",
                    "Selecciona si enviar por mensaje normal o WhatsApp",
                    "Toca 'Enviar' en la app que se abre"
                )
            ),
            HelpTopic(
                id = "move_bubble",
                title = "Mover la burbuja",
                description = "Cambia la posición de la burbuja flotante",
                icon = Icons.Default.TouchApp,
                steps = listOf(
                    "Mantén presionada la burbuja flotante",
                    "Arrastra hacia donde la quieras colocar",
                    "Suelta para dejarla en esa posición"
                )
            ),
            HelpTopic(
                id = "favorites",
                title = "Contactos favoritos",
                description = "Marca tus contactos más importantes",
                icon = Icons.Default.Star,
                steps = listOf(
                    "Toca la burbuja y selecciona 'Ajustes'",
                    "Entra a 'Contactos favoritos'",
                    "Toca la estrella al lado de cada contacto para marcarlo como favorito",
                    "Los favoritos aparecerán primero en tus listas"
                )
            ),
            HelpTopic(
                id = "fix_problems",
                title = "Resolver problemas",
                description = "Qué hacer cuando algo no funciona",
                icon = Icons.Default.Build,
                steps = listOf(
                    "Toca la burbuja flotante",
                    "Selecciona 'Resolver problemas'",
                    "Elige qué tipo de problema tienes",
                    "Lee las soluciones que te muestra",
                    "Sigue los pasos que te indica"
                )
            ),
        )
    }

    private fun onFixRequested() {
        dismissActiveWindow()
        
        val categories = buildDiagnosticCategories()
        
        diagnosticsWindow = FloatingDiagnosticsWindow(
            context                  = this,
            lifecycleOwner           = this,
            viewModelStoreOwner      = this,
            savedStateRegistryOwner  = this,
        )

        diagnosticsWindow?.show(
            categories      = categories,
            onCategoryClick = { category ->
                diagnosticsWindow?.dismiss()
                diagnosticsWindow = null
                runDiagnosticsForCategory(category)
            },
            onClose = { 
                diagnosticsWindow = null 
            }
        )
    }

    private fun buildDiagnosticCategories(): List<ProblemCategory> {
        return listOf(
            ProblemCategory(
                id = "calls",
                title = "Llamadas",
                icon = Icons.Default.Call,
                description = "No entran o salen llamadas",
                color = BluePrimary,
            ),
            ProblemCategory(
                id = "messages",
                title = "Mensajes",
                icon = Icons.Default.Message,
                description = "WhatsApp o SMS no funcionan",
                color = GreenSecondary,
            ),
            ProblemCategory(
                id = "sound",
                title = "Sonido",
                icon = Icons.Default.VolumeOff,
                description = "No suena el teléfono",
                color = StatusWarning,
            ),
            ProblemCategory(
                id = "balance",
                title = "Saldo",
                icon = Icons.Default.AccountBalance,
                description = "Verificar saldo disponible",
                color = Color(0xFF9C27B0),
            ),
            ProblemCategory(
                id = "network",
                title = "Red/Señal",
                icon = Icons.Default.SignalCellularAlt,
                description = "Sin señal o internet",
                color = StatusError,
            ),
        )
    }

    private fun runDiagnosticsForCategory(category: ProblemCategory) {
        val results = when (category.id) {
            "calls" -> listOf(
                "Modo avión" to DiagnosticsHelper.checkAirplaneMode(this),
                "Tarjeta SIM" to DiagnosticsHelper.checkSimCard(this),
                "Señal de red" to DiagnosticsHelper.checkNetworkSignal(this),
                "Saldo disponible" to DiagnosticsHelper.checkBalance(this),
            )
            "messages" -> listOf(
                "WhatsApp instalado" to DiagnosticsHelper.checkWhatsAppInstalled(this),
                "Conexión a internet" to DiagnosticsHelper.checkWifiConnection(this),
            )
            "sound" -> listOf(
                "Volumen del timbre" to DiagnosticsHelper.checkRingerVolume(this),
                "Modo No Molestar" to DiagnosticsHelper.checkDoNotDisturb(this),
            )
            "balance" -> listOf(
                "Cómo verificar saldo" to DiagnosticsHelper.checkBalance(this),
            )
            "network" -> listOf(
                "Modo avión" to DiagnosticsHelper.checkAirplaneMode(this),
                "WiFi o datos móviles" to DiagnosticsHelper.checkWifiConnection(this),
                "Señal de red" to DiagnosticsHelper.checkNetworkSignal(this),
            )
            else -> emptyList()
        }
        
        diagnosticDetailWindow = FloatingDiagnosticDetailWindow(
            context                  = this,
            lifecycleOwner           = this,
            viewModelStoreOwner      = this,
            savedStateRegistryOwner  = this,
        )
        
        diagnosticDetailWindow?.show(
            category = category,
            results  = results,
            onBack   = {
                diagnosticDetailWindow = null
                onFixRequested()
            },
            onOpenInternalDialer = {
                onDialRequested()
            }
        )
    }
}
