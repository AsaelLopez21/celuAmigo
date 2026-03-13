package com.example.celuamigo.recorder

import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import java.io.File
import java.io.IOException
import android.Manifest
import android.media.AudioFormat
import android.media.AudioRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

object AudioRecorder {

    private const val SAMPLE_RATE = 44100
    private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
    private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT

    private var audioRecord: AudioRecord? = null
    private var audioFile: File? = null
    private var isRecording = false
    private var context: Context? = null
    private var recordingJob: Job? = null

    fun initialize(ctx: Context) {
        context = ctx.applicationContext
    }

    fun startRecording(): Boolean {
        val ctx = context ?: return false

        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            android.util.Log.e("AudioRecorder", "Sin permiso")
            return false
        }

        if (isRecording) {
            android.util.Log.w("AudioRecorder", "Ya grabando")
            return false
        }

        cleanup()

        return try {
            val bufferSize = AudioRecord.getMinBufferSize(
                SAMPLE_RATE,
                CHANNEL_CONFIG,
                AUDIO_FORMAT
            )

            if (bufferSize == AudioRecord.ERROR || bufferSize == AudioRecord.ERROR_BAD_VALUE) {
                android.util.Log.e("AudioRecorder", "Buffer inválido")
                return false
            }

            audioFile = File(ctx.cacheDir, "voice_${System.currentTimeMillis()}.wav")

            android.util.Log.d("AudioRecorder", "${audioFile?.name}")
            android.util.Log.d("AudioRecorder", "BufferSize: $bufferSize")

            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                CHANNEL_CONFIG,
                AUDIO_FORMAT,
                bufferSize * 2
            )

            if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                android.util.Log.e("AudioRecorder", "No inicializado")
                cleanup()
                return false
            }

            audioRecord?.startRecording()
            isRecording = true

            // Grabar en background
            recordingJob = CoroutineScope(Dispatchers.IO).launch {
                writeAudioDataToFile(bufferSize)
            }

            android.util.Log.d("AudioRecorder", "GRABANDooO")
            true

        } catch (e: Exception) {
            android.util.Log.e("AudioRecorder", "Error: ${e.message}")
            e.printStackTrace()
            cleanup()
            false
        }
    }

    private fun writeAudioDataToFile(bufferSize: Int) {
        val buffer = ByteArray(bufferSize)
        val outputStream = FileOutputStream(audioFile)

        try {
            writeWavHeader(outputStream, SAMPLE_RATE, 1, 16)

            var totalBytesRead = 0

            while (isRecording) {
                val bytesRead = audioRecord?.read(buffer, 0, buffer.size) ?: 0

                if (bytesRead > 0) {
                    outputStream.write(buffer, 0, bytesRead)
                    totalBytesRead += bytesRead
                }
            }

            android.util.Log.d("AudioRecorder", "Total bytes: $totalBytesRead")

            outputStream.close()
            updateWavHeader(audioFile!!, totalBytesRead)

        } catch (e: Exception) {
            android.util.Log.e("AudioRecorder", "Error escribiendo: ${e.message}")
        } finally {
            try {
                outputStream.close()
            } catch (e: Exception) { }
        }
    }

    fun stopRecording(): File? {
        return try {
            if (!isRecording) {
                android.util.Log.w("AudioRecorder", "no hay grabación")
                return null
            }

            android.util.Log.d("AudioRecorder", "Deteniendo")

            isRecording = false

            runBlocking {
                recordingJob?.join()
            }

            audioRecord?.apply {
                stop()
                release()
            }
            audioRecord = null

            val file = audioFile

            if (file?.exists() == true && file.length() > 44) { // WAV header = 44 bytes
                android.util.Log.d("AudioRecorder", "Guardado: ${file.name} (${file.length()} bytes)")
                file
            } else {
                android.util.Log.e("AudioRecorder", "archivo vacío")
                file?.delete()
                null
            }

        } catch (e: Exception) {
            android.util.Log.e("AudioRecorder", "Error detener: ${e.message}")
            cleanup()
            null
        }
    }

    fun cancelRecording() {
        android.util.Log.d("AudioRecorder", "Cancelando...")
        isRecording = false
        runBlocking {
            recordingJob?.cancelAndJoin()
        }
        audioRecord?.apply {
            try { stop() } catch (e: Exception) { }
            try { release() } catch (e: Exception) { }
        }
        audioRecord = null
        audioFile?.delete()
        audioFile = null
    }

    fun cleanup() {
        cancelRecording()
    }

    fun isRecording() = isRecording

    // crear WAV

    private fun writeWavHeader(
        out: FileOutputStream,
        sampleRate: Int,
        channels: Int,
        bitDepth: Int
    ) {
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)

        header.put("RIFF".toByteArray())
        header.putInt(0) // Placeholder para tamaño
        header.put("WAVE".toByteArray())

        // fmt chunk
        header.put("fmt ".toByteArray())
        header.putInt(16) 
        header.putShort(1) 
        header.putShort(channels.toShort())
        header.putInt(sampleRate)
        header.putInt(sampleRate * channels * bitDepth / 8) 
        header.putShort((channels * bitDepth / 8).toShort()) 
        header.putShort(bitDepth.toShort())

        // data chunk
        header.put("data".toByteArray())
        header.putInt(0)

        out.write(header.array())
    }

    private fun updateWavHeader(file: File, audioDataSize: Int) {
        val raf = RandomAccessFile(file, "rw")
        try {
            raf.seek(4)
            raf.write(intToByteArray(audioDataSize + 36))

            raf.seek(40)
            raf.write(intToByteArray(audioDataSize))
        } finally {
            raf.close()
        }
    }

    private fun intToByteArray(value: Int): ByteArray {
        return byteArrayOf(
            (value and 0xFF).toByte(),
            ((value shr 8) and 0xFF).toByte(),
            ((value shr 16) and 0xFF).toByte(),
            ((value shr 24) and 0xFF).toByte()
        )
    }
}