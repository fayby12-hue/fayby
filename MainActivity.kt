package com.fayasin.voicechanger

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.fayasin.voicechanger.audio.VoiceChangerService
import com.fayasin.voicechanger.audio.VoiceProcessor
import java.io.File

class MainActivity : AppCompatActivity() {

    private var service: VoiceChangerService? = null
    private var bound = false
    private var recording = false
    private val handler = Handler(Looper.getMainLooper())

    private lateinit var statusText: TextView
    private lateinit var levelBar: ProgressBar
    private lateinit var startStopButton: Button
    private lateinit var changedSwitch: Switch
    private lateinit var pitchSeek: SeekBar
    private lateinit var warmthSeek: SeekBar
    private lateinit var claritySeek: SeekBar
    private lateinit var pitchLabel: TextView
    private lateinit var warmthLabel: TextView
    private lateinit var clarityLabel: TextView
    private lateinit var recordButton: Button

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            service = (binder as VoiceChangerService.LocalBinder).service
            bound = true
            applySettings()
            updateUi()
        }
        override fun onServiceDisconnected(name: ComponentName?) { bound = false; service = null }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.statusText)
        levelBar = findViewById(R.id.levelBar)
        startStopButton = findViewById(R.id.startStopButton)
        changedSwitch = findViewById(R.id.changedSwitch)
        pitchSeek = findViewById(R.id.pitchSeek)
        warmthSeek = findViewById(R.id.warmthSeek)
        claritySeek = findViewById(R.id.claritySeek)
        pitchLabel = findViewById(R.id.pitchLabel)
        warmthLabel = findViewById(R.id.warmthLabel)
        clarityLabel = findViewById(R.id.clarityLabel)
        recordButton = findViewById(R.id.recordButton)

        // Pitch seek: 0..120 maps to -8.0..+4.0 semitones (progress 40 = -4.0)
        val seekListener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) { applySettings(); updateLabels() }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        }
        pitchSeek.setOnSeekBarChangeListener(seekListener)
        warmthSeek.setOnSeekBarChangeListener(seekListener)
        claritySeek.setOnSeekBarChangeListener(seekListener)
        changedSwitch.setOnCheckedChangeListener { _, _ -> applySettings() }

        findViewById<Button>(R.id.presetButton).setOnClickListener {
            pitchSeek.progress = 40   // -4.0
            warmthSeek.progress = 60
            claritySeek.progress = 7  // +1 dB
            changedSwitch.isChecked = true
            applySettings(); updateLabels()
            Toast.makeText(this, "Preset applied: Natural Mature Male (35)", Toast.LENGTH_SHORT).show()
        }

        startStopButton.setOnClickListener {
            if (service?.engine?.isRunning == true) stopService()
            else startServiceWithPermission()
        }

        recordButton.setOnClickListener { toggleRecording() }
        updateLabels()
        startLevelMeter()
    }

    private fun pitchSemitones(): Double = (pitchSeek.progress - 80) / 10.0 // 40 -> -4.0
    private fun clarityDb(): Double = (claritySeek.progress - 6).toDouble()

    private fun applySettings() {
        val engine = service?.engine ?: return
        engine.processor.enabled = changedSwitch.isChecked
        engine.processor.pitchSemitones = pitchSemitones()
        engine.processor.warmth = warmthSeek.progress.toDouble()
        engine.processor.clarityDb = clarityDb()
    }

    private fun updateLabels() {
        pitchLabel.text = "Pitch: %.1f semitones (deeper)".format(pitchSemitones())
        warmthLabel.text = "Warmth / Mature tone: ${warmthSeek.progress}"
        clarityLabel.text = "Clarity: %.0f dB".format(clarityDb())
    }

    private fun startServiceWithPermission() {
        val needed = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
            needed.add(Manifest.permission.BLUETOOTH_CONNECT)
        }
        val missing = needed.filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), 100)
            return
        }
        val intent = Intent(this, VoiceChangerService::class.java)
        ContextCompat.startForegroundService(this, intent)
        bindService(intent, connection, Context.BIND_AUTO_CREATE)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100 && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
            startServiceWithPermission()
        } else {
            Toast.makeText(this, "Microphone permission is required", Toast.LENGTH_LONG).show()
        }
    }

    private fun stopService() {
        service?.engine?.stop()
        if (bound) { unbindService(connection); bound = false }
        stopService(Intent(this, VoiceChangerService::class.java))
        service = null
        updateUi()
    }

    private fun toggleRecording() {
        val engine = service?.engine
        if (engine == null || !engine.isRunning) {
            Toast.makeText(this, "Tap START first, then Record", Toast.LENGTH_SHORT).show(); return
        }
        if (!recording) {
            val dir = File(cacheDir, "voice_notes").apply { mkdirs() }
            val file = File(dir, "mature-voice-${System.currentTimeMillis()}.wav")
            engine.startRecording(file)
            recording = true
            recordButton.text = "Stop Recording & Share to WhatsApp"
        } else {
            val file = engine.stopRecording()
            recording = false
            recordButton.text = "Record Voice Note (then share to WhatsApp)"
            if (file != null && file.exists() && file.length() > 1000) shareFile(file)
            else Toast.makeText(this, "Recording too short", Toast.LENGTH_SHORT).show()
        }
    }

    private fun shareFile(file: File) {
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/wav"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, "Share voice note to WhatsApp"))
    }

    private fun startLevelMeter() {
        handler.post(object : Runnable {
            override fun run() {
                val lvl = service?.engine?.level ?: 0f
                levelBar.progress = (lvl * 100).toInt().coerceIn(0, 100)
                updateUi()
                handler.postDelayed(this, 120)
            }
        })
    }

    private fun updateUi() {
        val running = service?.engine?.isRunning == true
        statusText.text = if (running) "Status: ON — speak now (use headphones)" else "Status: OFF"
        startStopButton.text = if (running) "STOP Voice Changer" else "START Voice Changer"
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        if (bound) { try { unbindService(connection) } catch (_: Exception) {} }
        super.onDestroy()
    }
}
