package com.example.celuamigo.services
import android.content.Intent
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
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
import com.example.celuamigo.R
import com.example.celuamigo.ui.components.DraggableFrameLayout
import com.example.celuamigo.ui.theme.CeluamigoTheme
import com.example.celuamigo.ui.components.FloatingBubble
import com.example.celuamigo.ui.components.FloatingContactsWindow
import android.widget.Toast
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.os.Build
import com.example.celuamigo.MainActivity
import com.example.celuamigo.models.Contact
import com.example.celuamigo.helpers.CallHelper
import com.example.celuamigo.helpers.ContactsHelper
import com.example.celuamigo.utils.MessageHelper
import com.example.celuamigo.models.MessageChannel
import com.example.celuamigo.models.MessageType
import com.example.celuamigo.recorder.AudioRecorder
import com.example.celuamigo.ui.components.FloatingMessageComposerWindow
import com.example.celuamigo.ui.components.FloatingMessagesWindow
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
    private var containerView: FrameLayout?   = null   // va al windowmanager
    private var layoutParams: WindowManager.LayoutParams? = null

    private var dragInitialX = 0
    private var dragInitialY = 0
    private var dragTouchX   = 0f
    private var dragTouchY   = 0f
    private var isDragging   = false
    private var contactsWindow: FloatingContactsWindow? = null
    private var messagesWindow: FloatingMessagesWindow? = null
    private var messageComposerWindow: FloatingMessageComposerWindow? = null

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
        private const val DRAG_THRESHOLD  = 12f
    }


    override fun onCreate() {
        super.onCreate()

        AudioRecorder.initialize(this)

        savedStateRegistryController.performRestore(null)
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
        try {
            unregisterReceiver(audioPermissionReceiver)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        try {
            containerView?.let { windowManager?.removeView(it) }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        super.onDestroy()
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

    // vista flotante y drag 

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
            // android.util.Log.d("BUBBLE_DRAG", "Movido a ${layoutParams?.x}, ${layoutParams?.y}")
        }

        draggableContainer.onDragStart = {
            dragInitialX = layoutParams?.x ?: 0
            dragInitialY = layoutParams?.y ?: 0
            // android.util.Log.d("BUBBLE_DRAG", "Drag inicio en $dragInitialX, $dragInitialY")
        }

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@FloatingBubbleService)
            setViewTreeViewModelStoreOwner(this@FloatingBubbleService)
            setViewTreeSavedStateRegistryOwner(this@FloatingBubbleService)

            setContent {
                CeluamigoTheme {
                    FloatingBubble(
                        onAction = { id -> handleAction(id) }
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

//menu
    private fun handleAction(id: String) {
        when (id) {
            "call"     -> onCallRequested()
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

        val contacts = ContactsHelper.getAllContacts(this)

        contactsWindow = FloatingContactsWindow(
            context                  = this,
            lifecycleOwner           = this,
            viewModelStoreOwner      = this,
            savedStateRegistryOwner  = this,
        )

        contactsWindow?.show(
            contacts       = contacts,
            onCallNormal   = { contact -> makeNormalCall(contact) },
            onCallWhatsApp = { contact -> makeWhatsAppCall(contact) },
            onClose        = { contactsWindow = null }
        )
    }

    private fun makeNormalCall(contact: Contact) {
        contactsWindow?.dismiss()

        when {
            ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE)
                    == PackageManager.PERMISSION_GRANTED -> {
                CallHelper.makePhoneCall(this, contact.phoneNumber)
            }
            else -> {
                // mainActivity para pedir el permiso
                val intent = Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    putExtra("REQUEST_CALL_PERMISSION", true)
                    putExtra("CONTACT_NAME", contact.name)
                    putExtra("CONTACT_NUMBER", contact.phoneNumber)
                }
                startActivity(intent)
            }
        }
    }

    private fun makeWhatsAppCall(contact: Contact) {
        contactsWindow?.dismiss()
        CallHelper.makeWhatsAppCall(this, contact.phoneNumber)
    }
    private fun onMessagesRequested() {
        // Verificar permisos de contactos
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            Toast.makeText(this, "Se necesita permiso de contactos", Toast.LENGTH_LONG).show()
            return
        }

        val contacts = ContactsHelper.getAllContacts(this)

        messagesWindow = FloatingMessagesWindow(
            context                  = this,
            lifecycleOwner           = this,
            viewModelStoreOwner      = this,
            savedStateRegistryOwner  = this,
        )

        messagesWindow?.show(
            contacts      = contacts,
            onSendMessage = { contact, messageType ->
                messagesWindow?.dismiss()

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

        android.util.Log.d("FloatingBubble", "Permiso RECORD_AUDIO: $hasPermission")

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
                Toast.makeText(
                    this,
                    "ENVIAR en la app de mensajes",
                    Toast.LENGTH_LONG
                ).show()
            }
            messageType == MessageType.TEXT && channel == MessageChannel.WHATSAPP -> {
                MessageHelper.sendWhatsAppText(this, contact.phoneNumber, messageOrFilePath ?: "")
                Toast.makeText(
                    this,
                    "ENVIAR en WhatsApp",
                    Toast.LENGTH_LONG
                ).show()
            }
            messageType == MessageType.AUDIO && channel == MessageChannel.WHATSAPP -> {
                messageOrFilePath?.let { path ->
                    val audioFile = File(path)
                    if (audioFile.exists()) {
                        MessageHelper.sendWhatsAppAudio(this, contact.phoneNumber, audioFile)
                        Toast.makeText(
                            this,
                            "ENVIAR en WhatsApp",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
            messageType == MessageType.AUDIO && channel == MessageChannel.SMS -> {
                messageOrFilePath?.let { path ->
                    val audioFile = File(path)
                    if (audioFile.exists()) {
                        MessageHelper.sendMMSAudio(this, contact.phoneNumber, audioFile)
                        Toast.makeText(
                            this,
                            "ENVIAR en la app de mensajes",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
    }
    private fun onSettingsRequested() { /* TODO */ }
    private fun onFixRequested()      { /* TODO */ }
}
