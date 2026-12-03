package com.fayasin.voicechanger.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.*
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.concurrent.thread
import kotlin.math.abs

/**
 * Real-time audio engine: mic -> [VoiceProcessor] -> speaker/headphones.
 *
 * IMPORTANT (honest limitation): This engine changes your voice on
 * THIS device's output. Android does NOT allow any normal app to
 * inject processed audio into WhatsApp's microphone feed on the
 * same phone (no virtual-microphone API; WhatsApp captures the
 * hardware mic in its own sandbox). For a live WhatsApp call, this
 * app must run on a SECOND device (or PC) and its headphone output
 * must feed the WhatsApp phone's mic input via a TRRS cable.
 * See docs/WHATSAPP_ROUTING.md.
 *
 * What this engine DOES do on a single phone:
 * - Live preview in headphones (test your mature voice)
 * - Record processed voice notes and share them to WhatsApp
 * - Act as the processor in the two-phone cable setup
 *
 * Privacy: audio never leaves the device. No network code exists
 * in this app. Recording only happens when the user taps Record.
 */
class AudioEngine(private val context: Context) {

    companion object {
        private const val TAG = "AudioEngine"
        const val SAMPLE_RATE = 16000 // matches WhatsApp Opus wideband; lower latency than 44.1k
        private const val FRAME = 1024
    }

    val processor = VoiceProcessor(SAMPLE_RATE)

    @Volatile var isRunning = false
        private set
    @Volatile var level = 0f // 0..1 for UI meter
        private set

    private var audioRecord: AudioRecord? = null
    private var audioTrack: AudioTrack? = null
    private var worker: Thread? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var gainControl: AutomaticGainControl? = null

    // Optional voice-note recording (processed audio -> WAV)
    @Volatile private var recordingFile: File? = null
    private var recordingStream: FileOutputStream? = null
    private var recordedBytes = 0L

    @SuppressLint("MissingPermission")
    fun start(): Boolean {
        if (isRunning) return true
        val minRec = AudioRecord.getMinBufferSize(
            SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_FLOAT
        )
        val minTrack = AudioTrack.getMinBufferSize(
            SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_FLOAT
        )
        if (minRec <= 0 || minTrack <= 0) { Log.e(TAG, "Bad buffer sizes $minRec/$minTrack"); return false }

        try {
            audioRecord = AudioRecord.Builder()
                .setAudioSource(MediaRecorder.AudioSource.VOICE_COMMUNICATION)
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                        .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minRec, FRAME * 4 * 4))
                .build()

            val sessionId = audioRecord!!.audioSessionId
            if (NoiseSuppressor.isAvailable()) {
                noiseSuppressor = NoiseSuppressor.create(sessionId)?.apply { enabled = true }
            }
            if (AcousticEchoCanceler.isAvailable()) {
                echoCanceler = AcousticEchoCanceler.create(sessionId)?.apply { enabled = true }
            }
            if (AutomaticGainControl.isAvailable()) {
                // Keep AGC off: our compressor handles level more predictably.
                gainControl = AutomaticGainControl.create(sessionId)?.apply { enabled = false }
            }

            audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minTrack, FRAME * 4 * 4))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .apply {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                    }
                }
                .build()
        } catch (e: Exception) {
            Log.e(TAG, "Init failed", e); stop(); return false
        }

        if (audioRecord?.state != AudioRecord.STATE_INITIALIZED ||
            audioTrack?.state != AudioTrack.STATE_INITIALIZED
        ) { Log.e(TAG, "Audio init state bad"); stop(); return false }

        processor.reset()
        audioRecord!!.startRecording()
        audioTrack!!.play()
        isRunning = true

        worker = thread(name = "voice-processor", priority = Thread.MAX_PRIORITY) {
            val buf = FloatArray(FRAME)
            while (isRunning) {
                val read = try {
                    audioRecord?.read(buf, 0, FRAME, AudioRecord.READ_BLOCKING) ?: -1
                } catch (e: Exception) { -1 }
                if (read <= 0) continue
                var peak = 0f
                for (i in 0 until read) peak = maxOf(peak, abs(buf[i]))
                level = peak
                val outCount = processor.process(buf, read)
                if (outCount > 0) {
                    audioTrack?.write(buf, 0, outCount, AudioTrack.WRITE_BLOCKING)
                    writeRecording(buf, outCount)
                }
            }
        }
        return true
    }

    fun stop() {
        isRunning = false
        stopRecording()
        try { worker?.join(500) } catch (_: Exception) {}
        worker = null
        try { audioRecord?.stop() } catch (_: Exception) {}
        try { audioTrack?.stop() } catch (_: Exception) {}
        noiseSuppressor?.release(); noiseSuppressor = null
        echoCanceler?.release(); echoCanceler = null
        gainControl?.release(); gainControl = null
        audioRecord?.release(); audioRecord = null
        audioTrack?.release(); audioTrack = null
        level = 0f
    }

    /** Start saving processed audio as a WAV voice note (user-initiated only). */
    fun startRecording(file: File) {
        stopRecording()
        recordingFile = file
        recordingStream = FileOutputStream(file)
        recordedBytes = 0
        // placeholder WAV header, patched on stop
        recordingStream?.write(ByteArray(44))
    }

    fun stopRecording(): File? {
        val stream = recordingStream ?: return recordingFile
        try {
            stream.flush(); stream.close()
            recordingFile?.let { patchWavHeader(it, recordedBytes) }
        } catch (_: Exception) {}
        recordingStream = null
        val f = recordingFile
        recordingFile = null
        return f
    }

    private fun writeRecording(buf: FloatArray, count: Int) {
        val stream = recordingStream ?: return
        val bytes = ByteBuffer.allocate(count * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until count) {
            val s = (buf[i].coerceIn(-1f, 1f) * 32767).toInt().toShort()
            bytes.putShort(s)
        }
        try { stream.write(bytes.array()); recordedBytes += count * 2L } catch (_: Exception) {}
    }

    private fun patchWavHeader(file: File, dataBytes: Long) {
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray()); header.putInt((36 + dataBytes).toInt())
        header.put("WAVE".toByteArray()); header.put("fmt ".toByteArray())
        header.putInt(16); header.putShort(1); header.putShort(1)
        header.putInt(SAMPLE_RATE); header.putInt(SAMPLE_RATE * 2)
        header.putShort(2); header.putShort(16)
        header.put("data".toByteArray()); header.putInt(dataBytes.toInt())
        java.io.RandomAccessFile(file, "rw").use { it.seek(0); it.write(header.array()) }
    }
}
