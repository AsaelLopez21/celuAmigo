package com.example.celuamigo.ui.components

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelStoreOwner
import androidx.savedstate.SavedStateRegistryOwner
import com.example.celuamigo.models.AppSettingItem
import com.example.celuamigo.models.SystemSettingItem

/**
 * Ventana flotante de ajustes de la aplicación y accesos directos al sistema.
 */
class FloatingSettingsWindow(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    viewModelStoreOwner: ViewModelStoreOwner,
    savedStateRegistryOwner: SavedStateRegistryOwner,
) : BaseFloatingWindow(context, lifecycleOwner, viewModelStoreOwner, savedStateRegistryOwner) {

    fun show(
        appSettings: List<AppSettingItem>,
        systemSettings: List<SystemSettingItem>,
        onAppSettingClick: (AppSettingItem) -> Unit,
        onSystemSettingClick: (SystemSettingItem) -> Unit,
        onClose: () -> Unit,
    ) {
        showInternal {
            val prefs = remember { context.getSharedPreferences("celuamigo_prefs", Context.MODE_PRIVATE) }
            var darkTheme by remember { 
                mutableStateOf(prefs.getBoolean("dark_theme", false)) 
            }

            SettingsUI(
                appSettings        = appSettings,
                systemSettings     = systemSettings,
                isDarkTheme        = darkTheme,
                onThemeToggle      = {
                    darkTheme = !darkTheme
                    prefs.edit().putBoolean("dark_theme", darkTheme).apply()
                },
                onAppSettingClick  = onAppSettingClick,
                onSystemSettingClick = onSystemSettingClick,
                onClose            = {
                    dismiss()
                    onClose()
                }
            )
        }
    }
}

@Composable
private fun SettingsUI(
    appSettings: List<AppSettingItem>,
    systemSettings: List<SystemSettingItem>,
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit,
    onAppSettingClick: (AppSettingItem) -> Unit,
    onSystemSettingClick: (SystemSettingItem) -> Unit,
    onClose: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.Center,
    ) {
        WindowWrapper(
            title = "Ajustes",
            onClose = onClose,
            modifier = Modifier.clickable(enabled = false) { }
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    SectionHeader("Configuración de Celuamigo")
                }

                item {
                    ThemeToggleCard(
                        isDarkTheme = isDarkTheme,
                        onThemeToggle = onThemeToggle
                    )
                }

                items(appSettings) { setting ->
                    SettingCard(
                        title = setting.title,
                        description = setting.description,
                        icon = setting.icon,
                        showExternalIcon = false,
                        onClick = { onAppSettingClick(setting) }
                    )
                }

                item {
                    Spacer(Modifier.height(8.dp))
                    SectionHeader("Ajustes del teléfono")
                }

                items(systemSettings) { setting ->
                    SettingCard(
                        title = setting.title,
                        description = setting.description,
                        icon = setting.icon,
                        showExternalIcon = true,
                        onClick = { onSystemSettingClick(setting) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeToggleCard(
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onThemeToggle),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                    tint = MaterialTheme.colorScheme.secondary,
                )
            }

            Spacer(Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isDarkTheme) "Modo claro" else "Modo oscuro",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (isDarkTheme) "Cambiar a fondo blanco" else "Cambiar a fondo oscuro",
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Switch(
                checked = isDarkTheme,
                onCheckedChange = { onThemeToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.secondary,
                    checkedTrackColor = MaterialTheme.colorScheme.secondaryContainer,
                )
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 4.dp),
    )
}

@Composable
private fun SettingCard(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    showExternalIcon: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = description,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp,
                )
            }

            Icon(
                imageVector = if (showExternalIcon) Icons.Default.OpenInNew else Icons.Default.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.outline,
            )
        }
    }
}
