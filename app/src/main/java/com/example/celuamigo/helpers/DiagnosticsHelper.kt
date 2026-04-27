package com.example.celuamigo.helpers

import android.content.Context
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import android.telephony.TelephonyManager
import com.example.celuamigo.models.DiagnosticResult

/**
 * Ejecuta diagnósticos para ayudar al usuario a resolver problemas comunes 
 * al usar su teléfono (llamadas, mensajes, sonido, etc).
 */
object DiagnosticsHelper {

    fun checkAirplaneMode(context: Context): DiagnosticResult {
        val isAirplaneModeOn = Settings.Global.getInt(
            context.contentResolver,
            Settings.Global.AIRPLANE_MODE_ON,
            0
        ) != 0

        return if (isAirplaneModeOn) {
            DiagnosticResult.Error(
                message = "El modo avión está activado",
                solution = "El modo avión impide hacer llamadas y usar internet.",
                actionLabel = "Desactivar modo avión",
                actionIntent = Settings.ACTION_AIRPLANE_MODE_SETTINGS
            )
        } else {
            DiagnosticResult.OK("El modo avión está desactivado")
        }
    }

    fun checkSimCard(context: Context): DiagnosticResult {
        val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager

        return when (telephonyManager.simState) {
            TelephonyManager.SIM_STATE_ABSENT -> {
                DiagnosticResult.Error(
                    message = "No hay tarjeta SIM en el teléfono",
                    solution = "Inserta tu tarjeta SIM en el teléfono. Si no sabes cómo, pide ayuda para abrir la ranura de la SIM",
                    actionLabel = "Configurar red móvil",
                    actionIntent = Settings.ACTION_DATA_ROAMING_SETTINGS
                )
            }
            TelephonyManager.SIM_STATE_NETWORK_LOCKED -> {
                DiagnosticResult.Error(
                    message = "La tarjeta SIM está bloqueada",
                    solution = "Llama a tu compañía telefónica (Telcel, Movistar, AT&T) para desbloquear tu SIM"
                )
            }
            TelephonyManager.SIM_STATE_PIN_REQUIRED -> {
                DiagnosticResult.Error(
                    message = "La SIM necesita que ingreses el PIN",
                    solution = "Apaga y enciende el teléfono. Cuando prenda, te pedirá el PIN de la SIM (4 números)"
                )
            }
            TelephonyManager.SIM_STATE_PUK_REQUIRED -> {
                DiagnosticResult.Error(
                    message = "La SIM está bloqueada y necesita código PUK",
                    solution = "Llama a tu compañía telefónica y pide el código PUK. NO intentes más veces o se bloqueará permanentemente"
                )
            }
            TelephonyManager.SIM_STATE_READY -> {
                DiagnosticResult.OK("Tu tarjeta SIM está funcionando correctamente")
            }
            else -> {
                DiagnosticResult.Warning(
                    message = "No se puede leer el estado de la SIM",
                    solution = "Apaga y enciende el teléfono. Si continúa, saca y vuelve a insertar la tarjeta SIM",
                    actionLabel = "Configurar red móvil",
                    actionIntent = Settings.ACTION_DATA_ROAMING_SETTINGS
                )
            }
        }
    }

    fun checkNetworkSignal(context: Context): DiagnosticResult {
        val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        val simState = telephonyManager.simState

        return when (simState) {
            TelephonyManager.SIM_STATE_READY -> {
                DiagnosticResult.OK("Tu tarjeta SIM está activa. Si no tienes señal, puede ser por la ubicación.")
            }
            TelephonyManager.SIM_STATE_ABSENT -> {
                DiagnosticResult.Error(
                    message = "No hay tarjeta SIM en el teléfono",
                    solution = "Inserta tu tarjeta SIM para tener señal de red",
                    actionLabel = "Configurar Datos",
                    actionIntent = Settings.ACTION_DATA_ROAMING_SETTINGS,
                    secondaryActionLabel = "Ajustes de Red",
                    secondaryActionIntent = Settings.ACTION_WIRELESS_SETTINGS
                )
            }
            else -> {
                DiagnosticResult.Warning(
                    message = "Problema con la tarjeta SIM",
                    solution = "Verifica que tu SIM esté insertada correctamente y no esté bloqueada",
                    actionLabel = "Configurar Datos",
                    actionIntent = Settings.ACTION_DATA_ROAMING_SETTINGS,
                    secondaryActionLabel = "Ajustes de Red",
                    secondaryActionIntent = Settings.ACTION_WIRELESS_SETTINGS
                )
            }
        }
    }

    fun checkBalance(context: Context): DiagnosticResult {
        val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        val operator = telephonyManager.networkOperatorName ?: "Desconocida"

        val info = """
            Compañía detectada: $operator
            
            OPERADORES PRINCIPALES
            
            Telcel
            • Marcar *133# (Saldo en pantalla)
            • Marcar *321 (Menú por llamada)
            • SMS: Enviar SALDO al 333
            
            AT&T México
            • Marcar *777# (Saldo rápido)
            • Marcar *611 (Atención y saldo)
            
            Movistar México
            • Marcar *72536 (Saldo en pantalla)
            
            Unefon
            • Marcar *611 o *100
            
            OPERADORES VIRTUALES (OMV)
            
            Bait
            • Marcar *777#
            • SMS: Enviar SALDO al 52142
            
            Virgin Mobile
            • Marcar *7625
            
            OXXO Cel / Newww
            • Marcar *611 o consultar en su App
            
            Pillofon / FreedomPop
            • Consultar directamente en su App
        """.trimIndent()

        return DiagnosticResult.Info(
            message = info,
            actionLabel = "Abrir teclado",
            actionIntent = "internal:dialer"
        )
    }

    fun checkRingerVolume(context: Context): DiagnosticResult {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val ringerMode = audioManager.ringerMode
        val ringerVolume = audioManager.getStreamVolume(AudioManager.STREAM_RING)
        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_RING)

        return when (ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> {
                DiagnosticResult.Error(
                    message = "El teléfono está en silencio",
                    solution = "El teléfono no sonará cuando te llamen.",
                    actionLabel = "Subir volumen",
                    actionIntent = Settings.ACTION_SOUND_SETTINGS
                )
            }
            AudioManager.RINGER_MODE_VIBRATE -> {
                DiagnosticResult.Warning(
                    message = "El teléfono solo vibra",
                    solution = "El teléfono vibrará pero no sonará cuando te llamen.",
                    actionLabel = "Activar sonido",
                    actionIntent = Settings.ACTION_SOUND_SETTINGS
                )
            }
            else -> {
                if (ringerVolume == 0) {
                    DiagnosticResult.Warning(
                        message = "El volumen está al mínimo",
                        solution = "Es posible que no escuches cuando te llamen.",
                        actionLabel = "Subir volumen",
                        actionIntent = Settings.ACTION_SOUND_SETTINGS
                    )
                } else {
                    DiagnosticResult.OK("El volumen del timbre está en $ringerVolume de $maxVolume")
                }
            }
        }
    }

    fun checkDoNotDisturb(context: Context): DiagnosticResult {
        return DiagnosticResult.Info(
            message = "Si no te suenan las llamadas, verifica que no tengas activado 'No Molestar'.",
            actionLabel = "Ver ajuste de silencio",
            actionIntent = Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS
        )
    }

    fun checkWifiConnection(context: Context): DiagnosticResult {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val network = connectivityManager.activeNetwork
            val capabilities = connectivityManager.getNetworkCapabilities(network)

            val isWifiConnected = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
            val hasMobileData = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true

            return when {
                isWifiConnected -> DiagnosticResult.OK("Conectado a WiFi")
                hasMobileData -> DiagnosticResult.Info(
                    message = "Usando datos móviles (el WiFi está apagado)",
                    actionLabel = "Configurar WiFi",
                    actionIntent = Settings.ACTION_WIFI_SETTINGS,
                    secondaryActionLabel = "Configurar Datos",
                    secondaryActionIntent = Settings.ACTION_DATA_ROAMING_SETTINGS
                )
                else -> DiagnosticResult.Warning(
                    message = "No hay conexión a internet",
                    solution = "Para usar WhatsApp necesitas WiFi o datos móviles.",
                    actionLabel = "Configurar WiFi",
                    actionIntent = Settings.ACTION_WIFI_SETTINGS,
                    secondaryActionLabel = "Configurar Datos",
                    secondaryActionIntent = Settings.ACTION_DATA_ROAMING_SETTINGS
                )
            }
        }

        return DiagnosticResult.Info("No se puede verificar")
    }

    fun checkWhatsAppInstalled(context: Context): DiagnosticResult {
        return try {
            context.packageManager.getPackageInfo("com.whatsapp", 0)
            DiagnosticResult.OK("WhatsApp está instalado en tu teléfono")
        } catch (e: Exception) {
            DiagnosticResult.Warning(
                message = "WhatsApp no está instalado",
                solution = "Si quieres usar WhatsApp, pide ayuda para instalarlo desde Play Store",
                actionLabel = "Instalar desde Play Store",
                actionIntent = "https://play.google.com/store/apps/details?id=com.whatsapp"
            )
        }
    }
}
