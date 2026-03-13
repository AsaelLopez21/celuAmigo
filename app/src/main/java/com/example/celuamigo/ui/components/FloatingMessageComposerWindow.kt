package com.example.celuamigo.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.celuamigo.models.Contact
import com.example.celuamigo.models.MessageChannel
import com.example.celuamigo.models.MessageType
import com.example.celuamigo.recorder.AudioRecorder
import com.example.celuamigo.ui.theme.*
import java.io.File

class FloatingMessageComposerWindow(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val viewModelStoreOwner: ViewModelStoreOwner,
    private val savedStateRegistryOwner: SavedStateRegistryOwner,
) {
    private var windowManager: WindowManager? = null
    private var floatingView: ComposeView? = null
    private var isShowing = false

    fun show(
        contact: Contact,
        messageType: MessageType,
        onSend: (String?, MessageChannel) -> Unit,
        onClose: () -> Unit,
    ) {
        if (isShowing) return

        windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.CENTER
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE  
        }

        floatingView = ComposeView(context).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(viewModelStoreOwner)
            setViewTreeSavedStateRegistryOwner(savedStateRegistryOwner)

            setContent {
                CeluamigoTheme {
                    MessageComposerUI(
                        contact     = contact,
                        messageType = messageType,
                        onSend      = onSend,
                        onClose     = {
                            dismiss()
                            onClose()
                        }
                    )
                }
            }
        }

        try {
            windowManager?.addView(floatingView, params)
            isShowing = true
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun dismiss() {
        if (!isShowing) return
        try {
            floatingView?.let { windowManager?.removeView(it) }
            isShowing = false
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}


@Composable
private fun MessageComposerUI(
    contact: Contact,
    messageType: MessageType,
    onSend: (String?, MessageChannel) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    var messageText by remember { mutableStateOf("") }
    var isRecording by remember { mutableStateOf(false) }
    var recordedFile by remember { mutableStateOf<File?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            if (AudioRecorder.isRecording()) {
                AudioRecorder.cancelRecording()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .fillMaxHeight(0.85f)  
                .clickable(enabled = false) { },
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 16.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())  
            ) {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (messageType == MessageType.TEXT) BluePrimary else Color(0xFFF59E0B))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.3f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = contact.name.firstOrNull()?.uppercase() ?: "?",
                            color = Color.White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = contact.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (messageType == MessageType.TEXT) "Escribir mensaje" else "Grabar audio",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                }

                Spacer(Modifier.height(16.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Button(
                            onClick = {
                                if (messageType == MessageType.TEXT) {
                                    onSend(messageText, MessageChannel.SMS)
                                } else {
                                    onSend(recordedFile?.absolutePath, MessageChannel.SMS)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp),  
                            colors = ButtonDefaults.buttonColors(containerColor = BluePrimary),
                            shape = RoundedCornerShape(12.dp),
                            enabled = if (messageType == MessageType.TEXT) messageText.isNotEmpty() else recordedFile != null,  
                        ) {
                            Text(
                                text = "\nEnviar\nSMS",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp,
                            )
                        }

                        Button(
                            onClick = {
                                if (messageType == MessageType.TEXT) {
                                    onSend(messageText, MessageChannel.WHATSAPP)
                                } else {
                                    onSend(recordedFile?.absolutePath, MessageChannel.WHATSAPP)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp),  
                            colors = ButtonDefaults.buttonColors(containerColor = GreenSecondary),
                            shape = RoundedCornerShape(12.dp),
                            enabled = if (messageType == MessageType.TEXT) messageText.isNotEmpty() else recordedFile != null,  
                        ) {
                            Text(
                                text = "\nEnviar\nWhatsApp",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp,
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

// Boton cancelar
                    Button(
                        onClick = onClose,  
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp),  
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Gray.copy(alpha = 0.3f),
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = "✖ Cancelar",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    when (messageType) {
                        MessageType.TEXT -> {
                            OutlinedTextField(
                                value = messageText,
                                onValueChange = { messageText = it },
                                label = { Text("Escribe aquí", fontSize = 18.sp) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp),
                                textStyle = LocalTextStyle.current.copy(fontSize = 20.sp),
                                maxLines = 6,
                                keyboardOptions = KeyboardOptions(
                                    imeAction = ImeAction.None,
                                    keyboardType = KeyboardType.Text,
                                    capitalization = KeyboardCapitalization.Sentences,
                                ),
                            )
                        }

                        MessageType.AUDIO -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(64.dp),
                                    tint = if (isRecording) Color.Red else Color.Gray,
                                )
                                Spacer(Modifier.height(16.dp))
                                Text(
                                    text = if (isRecording) "Grabando..."
                                    else if (recordedFile != null) "Audio listo"
                                    else "Toca para grabar",
                                    fontSize = 20.sp,
                                    color = when {
                                        isRecording -> Color.Red
                                        recordedFile != null -> GreenSecondary
                                        else -> Color.Gray
                                    },
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.height(16.dp))
                                Button(
                                    onClick = {
                                        if (isRecording) {
                                            val file = AudioRecorder.stopRecording()
                                            recordedFile = file
                                            isRecording = false
                                            if (file == null) {
                                                Toast.makeText(context, "Error al guardar", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(context, "Audio listo", Toast.LENGTH_SHORT).show()
                                            }
                                        } else {
                                            val hasPermission = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED

                                            android.util.Log.d("MessageComposer", "¿Tiene permiso RECORD_AUDIO? $hasPermission")

                                            if (!hasPermission) {
                                                Toast.makeText(
                                                    context,
                                                    "Sin permiso de micrófono. Cierra y vuelve a intentar.",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                                onClose()
                                                return@Button
                                            }

                                            val success = AudioRecorder.startRecording()
                                            android.util.Log.d("MessageComposer", "¿Grabación iniciada? $success")

                                            if (success) {
                                                isRecording = true
                                                recordedFile = null
                                                Toast.makeText(context, "Grabando...", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(
                                                    context,
                                                    "No se pudo acceder al micrófono.\n\n" +
                                                            "Cierra otras apps que puedan estar usándolo (WhatsApp, Grabadora, etc.)",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isRecording) Color.Red else GreenSecondary
                                    ),
                                ) {
                                    Text(
                                        text = if (isRecording) "Detener" else "Grabar",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(24.dp))

                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
