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
import com.example.celuamigo.helpers.*
import com.example.celuamigo.models.*
import com.example.celuamigo.recorder.AudioRecorder
import com.example.celuamigo.ui.components.*
import com.example.celuamigo.ui.theme.*

/**
 * Servicio principal que gestiona la burbuja flotante y todas sus ventanas asociadas.
 */
class FloatingBubbleService : Service(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry            = LifecycleRegistry(this)
    private val _viewModelStore              = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = _viewModelStore
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    private var windowManager: WindowManager? = null
    private var containerView: FrameLayout?   = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private var dragInitialX = 0
    private var dragInitialY = 0

    // Ventanas flotantes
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
        } catch (e: IllegalStateException) {}

        lifecycleRegistry.currentState = Lifecycle.State.CREATED

        startForegroundWithNotification()
        setupWindowParams()
        setupFloatingView()

        val receiverFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Context.RECEIVER_NOT_EXPORTED
        } else 0
        
        val filter = IntentFilter("com.example.celuamigo.AUDIO_PERMISSION_GRANTED")
        registerReceiver(audioPermissionReceiver, filter, receiverFlag)
    }

    override fun onDestroy() {
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        _viewModelStore.clear()
        
        try {
            unregisterReceiver(audioPermissionReceiver)
        } catch (e: Exception) {}
        
        dismissActiveWindow()
        
        try {
            containerView?.let { windowManager?.removeView(it) }
        } catch (e: Exception) {}
        super.onDestroy()
    }

    private fun dismissActiveWindow() {
        contactsWindow?.dismiss(); contactsWindow = null
        dialerWindow?.dismiss(); dialerWindow = null
        messagesWindow?.dismiss(); messagesWindow = null
        messageComposerWindow?.dismiss(); messageComposerWindow = null
        diagnosticsWindow?.dismiss(); diagnosticsWindow = null
        diagnosticDetailWindow?.dismiss(); diagnosticDetailWindow = null
        settingsWindow?.dismiss(); settingsWindow = null
        favoritesWindow?.dismiss(); favoritesWindow = null
        customizeBubbleWindow?.dismiss(); customizeBubbleWindow = null
        helpWindow?.dismiss(); helpWindow = null
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundWithNotification() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Burbuja Flotante",
            NotificationManager.IMPORTANCE_LOW,
        ).apply { description = "Mantiene Celuamigo activo" }

        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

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
        layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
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
                val systemTheme = isSystemInDarkTheme()
                val darkTheme by remember { mutableStateOf(PreferencesHelper.isDarkTheme(context, systemTheme)) }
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
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Se necesita permiso de contactos", Toast.LENGTH_LONG).show()
            return
        }

        dismissActiveWindow()
        val favoriteIds = PreferencesHelper.getFavoriteContactIds(this)
        val contacts = ContactsHelper.getAllContacts(this).sortedWith(
            compareByDescending<Contact> { favoriteIds.contains(it.id) }.thenBy { it.name.lowercase() }
        )

        contactsWindow = FloatingContactsWindow(this, this, this, this).apply {
            show(
                contacts       = contacts,
                favoriteIds    = favoriteIds,
                onCallNormal   = { contact -> makeNormalCall(contact.phoneNumber) },
                onCallWhatsApp = { contact -> makeWhatsAppCall(contact) },
                onClose        = { contactsWindow = null }
            )
        }
    }

    private fun onDialRequested() {
        dismissActiveWindow()
        dialerWindow = FloatingDialerWindow(this, this, this, this).apply {
            show(
                onDial = { number -> makeNormalCall(number) },
                onClose = { dialerWindow = null }
            )
        }
    }

    private fun makeNormalCall(phoneNumber: String) {
        dismissActiveWindow()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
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
        dismissActiveWindow()
        CallHelper.makeWhatsAppCall(this, contact.phoneNumber)
    }

    private fun onMessagesRequested() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Se necesita permiso de contactos", Toast.LENGTH_LONG).show()
            return
        }

        dismissActiveWindow()
        val favoriteIds = PreferencesHelper.getFavoriteContactIds(this)
        val contacts = ContactsHelper.getAllContacts(this).sortedWith(
            compareByDescending<Contact> { favoriteIds.contains(it.id) }.thenBy { it.name.lowercase() }
        )

        messagesWindow = FloatingMessagesWindow(this, this, this, this).apply {
            show(
                contacts      = contacts,
                favoriteIds   = favoriteIds,
                onSendMessage = { contact, messageType ->
                    dismissActiveWindow()
                    if (messageType == MessageType.AUDIO) checkAudioPermissionAndOpen(contact, messageType)
                    else openMessageComposer(contact, messageType)
                },
                onClose = { messagesWindow = null }
            )
        }
    }

    private fun checkAudioPermissionAndOpen(contact: Contact, messageType: MessageType) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            openMessageComposer(contact, messageType)
        } else {
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                putExtra("REQUEST_AUDIO_PERMISSION", true)
                putExtra("CONTACT_ID", contact.id); putExtra("CONTACT_NAME", contact.name); putExtra("CONTACT_NUMBER", contact.phoneNumber)
            }
            startActivity(intent)
        }
    }

    private fun openMessageComposer(contact: Contact, messageType: MessageType) {
        dismissActiveWindow()
        messageComposerWindow = FloatingMessageComposerWindow(this, this, this, this).apply {
            show(
                contact     = contact,
                messageType = messageType,
                onSend      = { data, channel ->
                    dismissActiveWindow()
                    MessageHelper.handleSendMessage(this@FloatingBubbleService, contact.phoneNumber, data, messageType, channel)
                },
                onClose = { messageComposerWindow = null }
            )
        }
    }

    private fun onSettingsRequested() {
        dismissActiveWindow()
        settingsWindow = FloatingSettingsWindow(this, this, this, this).apply {
            show(
                appSettings          = BubbleDataHelper.buildAppSettings(),
                systemSettings       = BubbleDataHelper.buildSystemSettings(),
                onAppSettingClick    = { handleAppSetting(it) },
                onSystemSettingClick = { handleSystemSetting(it) },
                onClose              = { settingsWindow = null }
            )
        }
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
        favoritesWindow = FloatingFavoritesWindow(this, this, this, this).apply {
            show(
                allContacts      = ContactsHelper.getAllContacts(this@FloatingBubbleService),
                favoriteIds      = PreferencesHelper.getFavoriteContactIds(this@FloatingBubbleService),
                onToggleFavorite = { PreferencesHelper.toggleFavorite(this@FloatingBubbleService, it.id) },
                onBack           = { favoritesWindow = null; onSettingsRequested() }
            )
        }
    }

    private fun openBubbleCustomization() {
        dismissActiveWindow()
        val currentActions = BubbleDataHelper.buildBubbleActions(
            primary = BluePrimary, secondary = GreenSecondary, tertiary = StatusWarning,
            surfaceVariant = Color(0xFFE5E7EB), orderIds = _bubbleOrder.value
        )
        
        customizeBubbleWindow = FloatingCustomizeBubbleWindow(this, this, this, this).apply {
            show(
                actions   = currentActions,
                onReorder = { newOrder ->
                    val orderIds = newOrder.map { it.id }
                    PreferencesHelper.saveBubbleActionOrder(this@FloatingBubbleService, orderIds)
                    _bubbleOrder.value = orderIds
                },
                onBack = { customizeBubbleWindow = null; onSettingsRequested() }
            )
        }
    }

    private fun openHelp() {
        dismissActiveWindow()
        helpWindow = FloatingHelpWindow(this, this, this, this).apply {
            show(
                topics       = BubbleDataHelper.buildHelpTopics(),
                onTopicClick = {},
                onBack       = { helpWindow = null; onSettingsRequested() }
            )
        }
    }

    private fun onFixRequested() {
        dismissActiveWindow()
        diagnosticsWindow = FloatingDiagnosticsWindow(this, this, this, this).apply {
            show(
                categories      = BubbleDataHelper.buildDiagnosticCategories(),
                onCategoryClick = { runDiagnosticsForCategory(it) },
                onClose         = { diagnosticsWindow = null }
            )
        }
    }

    private fun runDiagnosticsForCategory(category: ProblemCategory) {
        dismissActiveWindow()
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
            "balance" -> listOf("Cómo verificar saldo" to DiagnosticsHelper.checkBalance(this))
            "network" -> listOf(
                "Modo avión" to DiagnosticsHelper.checkAirplaneMode(this),
                "WiFi o datos móviles" to DiagnosticsHelper.checkWifiConnection(this),
                "Señal de red" to DiagnosticsHelper.checkNetworkSignal(this),
            )
            else -> emptyList()
        }
        
        diagnosticDetailWindow = FloatingDiagnosticDetailWindow(this, this, this, this).apply {
            show(
                category = category,
                results  = results,
                onBack   = { diagnosticDetailWindow = null; onFixRequested() },
                onOpenInternalDialer = { onDialRequested() }
            )
        }
    }
}
