package com.example.celuamigo.helpers

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.Color
import com.example.celuamigo.models.*
import com.example.celuamigo.ui.components.HelpTopic
import com.example.celuamigo.ui.theme.*

/**
 * Provee datos estáticos y constructores de modelos para las diferentes vistas de la burbuja flotante.
 */
object BubbleDataHelper {

    /**
     * Construye la lista de acciones disponibles en la burbuja flotante.
     */
    fun buildBubbleActions(
        primary: Color,
        secondary: Color,
        tertiary: Color,
        surfaceVariant: Color,
        orderIds: List<String> = emptyList()
    ): List<BubbleAction> {
        val actions = listOf(
            BubbleAction(
                id    = "call",
                icon  = Icons.Default.Call,
                label = "Llamar",
                color = primary,
            ),
            BubbleAction(
                id    = "dial",
                icon  = Icons.Default.Dialpad,
                label = "Marcar número",
                color = primary,
            ),
            BubbleAction(
                id    = "messages",
                icon  = Icons.AutoMirrored.Filled.Message,
                label = "Mensajes",
                color = primary,
            ),
            BubbleAction(
                id    = "settings",
                icon  = Icons.Default.Settings,
                label = "Ajustes",
                color = secondary,
            ),
            BubbleAction(
                id    = "fix",
                icon  = Icons.Default.Build,
                label = "Resolver problema",
                color = tertiary,
            ),
            BubbleAction(
                id    = "close",
                icon  = Icons.Default.Close,
                label = "Cerrar",
                color = surfaceVariant,
            ),
        )

        if (orderIds.isEmpty()) return actions

        return actions.sortedBy { action ->
            val index = orderIds.indexOf(action.id)
            if (index != -1) index else Int.MAX_VALUE
        }
    }

    fun buildAppSettings(): List<AppSettingItem> {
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

    fun buildSystemSettings(): List<SystemSettingItem> {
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

    fun buildHelpTopics(): List<HelpTopic> {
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

    fun buildDiagnosticCategories(): List<ProblemCategory> {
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
}
