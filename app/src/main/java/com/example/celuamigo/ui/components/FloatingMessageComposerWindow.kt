package com.example.celuamigo.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import androidx.savedstate.SavedStateRegistryOwner
import com.example.celuamigo.models.Contact
import com.example.celuamigo.models.MessageChannel
import com.example.celuamigo.models.MessageType
import com.example.celuamigo.recorder.AudioRecorder
import java.io.File

/**
 * Ventana para componer un mensaje (texto o audio) y enviarlo.
 */
class FloatingMessageComposerWindow(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    viewModelStoreOwner: ViewModelStoreOwner,
    savedStateRegistryOwner: SavedStateRegistryOwner,
) : BaseFloatingWindow(context, lifecycleOwner, viewModelStoreOwner, savedStateRegistryOwner) {

    fun show(
        contact: Contact,
        messageType: MessageType,
        onSend: (String?, MessageChannel) -> Unit,
        onClose: () -> Unit,
    ) {
        showInternal {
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
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.Center,
    ) {
        WindowWrapper(
            title = if (messageType == MessageType.TEXT) "Enviar mensaje" else "Grabar audio",
            onClose = onClose,
            modifier = Modifier.clickable(enabled = false) { }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Info del contacto
                ContactInfoCard(contact)

                Spacer(Modifier.height(20.dp))

                // Área de composición
                Box(modifier = Modifier.height(180.dp).fillMaxWidth()) {
                    if (messageType == MessageType.TEXT) {
                        TextComposer(
                            value = messageText,
                            onValueChange = { messageText = it }
                        )
                    } else {
                        AudioComposer(
                            isRecording = isRecording,
                            recordedFile = recordedFile,
                            onToggleRecording = {
                                if (isRecording) {
                                    recordedFile = AudioRecorder.stopRecording()
                                    isRecording = false
                                } else {
                                    if (checkMicPermission(context)) {
                                        if (AudioRecorder.startRecording()) {
                                            isRecording = true
                                            recordedFile = null
                                        } else {
                                            Toast.makeText(context, "No se pudo iniciar la grabación", Toast.LENGTH_SHORT).show()
                                        }
                                    } else {
                                        Toast.makeText(context, "Sin permiso de micrófono", Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))

                // Botones de envío
                SendButtons(
                    messageType = messageType,
                    isValid = if (messageType == MessageType.TEXT) messageText.isNotEmpty() else recordedFile != null,
                    onSend = { channel ->
                        val data = if (messageType == MessageType.TEXT) messageText else recordedFile?.absolutePath
                        onSend(data, channel)
                    }
                )

                Spacer(Modifier.height(16.dp))

                OutlinedButton(
                    onClick = onClose,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Text(
                        text = "Cancelar",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ContactInfoCard(contact: Contact) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ContactAvatar(name = contact.name)
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    text = contact.name,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Para: ${contact.phoneNumber}",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TextComposer(value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text("Escribe tu mensaje aquí...", fontSize = 18.sp) },
        modifier = Modifier.fillMaxSize(),
        textStyle = LocalTextStyle.current.copy(fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface),
        shape = RoundedCornerShape(12.dp),
        maxLines = 6,
        keyboardOptions = KeyboardOptions(
            imeAction = ImeAction.None,
            keyboardType = KeyboardType.Text,
            capitalization = KeyboardCapitalization.Sentences,
        ),
    )
}

@Composable
private fun AudioComposer(
    isRecording: Boolean,
    recordedFile: File?,
    onToggleRecording: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .background(
                    if (isRecording) MaterialTheme.colorScheme.error.copy(alpha = 0.1f) 
                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    androidx.compose.foundation.shape.CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Mic,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = if (isRecording) "Grabando..."
            else if (recordedFile != null) "Audio listo para enviar"
            else "Pulsa el botón para grabar",
            fontSize = 18.sp,
            color = when {
                isRecording -> MaterialTheme.colorScheme.error
                recordedFile != null -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onToggleRecording,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.height(56.dp).fillMaxWidth(0.6f)
        ) {
            Icon(if (isRecording) Icons.Default.Stop else Icons.Default.Mic, null)
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isRecording) "Detener" else "Grabar",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun SendButtons(
    messageType: MessageType,
    isValid: Boolean,
    onSend: (MessageChannel) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Button(
            onClick = { onSend(MessageChannel.SMS) },
            modifier = Modifier.weight(1f).height(64.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            shape = RoundedCornerShape(12.dp),
            enabled = isValid,
        ) {
            Text(
                text = "Enviar\nSMS",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp,
            )
        }

        Button(
            onClick = { onSend(MessageChannel.WHATSAPP) },
            modifier = Modifier.weight(1f).height(64.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary
            ),
            shape = RoundedCornerShape(12.dp),
            enabled = isValid,
        ) {
            Text(
                text = "Enviar\nWhatsApp",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp,
            )
        }
    }
}

private fun checkMicPermission(context: Context): Boolean {
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED
}
