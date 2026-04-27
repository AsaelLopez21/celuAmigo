package com.example.celuamigo.recorder

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.*
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Gestor de grabación de audio en formato WAV.
 */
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
        ) return false

        if (isRecording) return false

        cleanup()

        return try {
            val bufferSize = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)

            if (bufferSize == AudioRecord.ERROR || bufferSize == AudioRecord.ERROR_BAD_VALUE) return false

            audioFile = File(ctx.cacheDir, "voice_${System.currentTimeMillis()}.wav")

            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                CHANNEL_CONFIG,
                AUDIO_FORMAT,
                bufferSize * 2
            )

            if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                cleanup()
                return false
            }

            audioRecord?.startRecording()
            isRecording = true

            recordingJob = CoroutineScope(Dispatchers.IO).launch {
                writeAudioDataToFile(bufferSize)
            }
            true
        } catch (e: Exception) {
            cleanup()
            false
        }
    }

    private fun writeAudioDataToFile(bufferSize: Int) {
        val buffer = ByteArray(bufferSize)
        val file = audioFile ?: return
        val outputStream = FileOutputStream(file)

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
            outputStream.close()
            updateWavHeader(file, totalBytesRead)
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            try { outputStream.close() } catch (e: Exception) { }
        }
    }

    fun stopRecording(): File? {
        if (!isRecording) return null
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
        return if (file?.exists() == true && file.length() > 44) {
            file
        } else {
            file?.delete()
            null
        }
    }

    fun cancelRecording() {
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

    private fun writeWavHeader(out: FileOutputStream, sampleRate: Int, channels: Int, bitDepth: Int) {
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray())
        header.putInt(0)
        header.put("WAVE".toByteArray())
        header.put("fmt ".toByteArray())
        header.putInt(16) 
        header.putShort(1) 
        header.putShort(channels.toShort())
        header.putInt(sampleRate)
        header.putInt(sampleRate * channels * bitDepth / 8) 
        header.putShort((channels * bitDepth / 8).toShort()) 
        header.putShort(bitDepth.toShort())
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
