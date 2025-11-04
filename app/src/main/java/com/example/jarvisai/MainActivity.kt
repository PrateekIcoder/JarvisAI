package com.example.jarvisai

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.util.Log
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.*

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var btnSpeak: Button
    private lateinit var tvOutput: TextView
    private var tts: TextToSpeech? = null

    private val RECORD_AUDIO_REQUEST_CODE = 101

    private val speechRecognizerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val results = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            if (!results.isNullOrEmpty()) {
                val spokenText = results[0]
                tvOutput.text = spokenText
                handleCommandAndSpeak(spokenText)
            } else {
                tvOutput.text = "No speech recognized."
            }
        } else {
            tvOutput.text = "No speech recognized."
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d("MainActivity", "onCreate started")
        setContentView(R.layout.activity_main)
        Log.d("MainActivity", "setContentView successful")

        btnSpeak = findViewById(R.id.btnSpeak)
        tvOutput = findViewById(R.id.tvOutput)
        Log.d("MainActivity", "findViewById successful")

        // Initialize Text-to-Speech
        tts = TextToSpeech(this, this)
        Log.d("MainActivity", "TTS initialized")

        btnSpeak.setOnClickListener {
            ensureAudioPermissionAndStart()
        }
        Log.d("MainActivity", "onCreate finished")
    }

    override fun onDestroy() {
        super.onDestroy()
        tts?.stop()
        tts?.shutdown()
    }

    // Called when TTS engine is initialized
    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale.getDefault())
            tts?.setSpeechRate(1.0f)
            tts?.setPitch(1.0f)

            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tvOutput.text = "TTS language not supported on this device."
            }
        } else {
            tvOutput.text = "TTS initialization failed."
        }
    }

    private fun ensureAudioPermissionAndStart() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                RECORD_AUDIO_REQUEST_CODE
            )
        } else {
            startSpeechRecognition()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == RECORD_AUDIO_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startSpeechRecognition()
            } else {
                tvOutput.text = "Microphone permission denied. Please allow microphone."
            }
        }
    }

    private fun startSpeechRecognition() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak now...")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            speechRecognizerLauncher.launch(intent)
        } catch (e: Exception) {
            tvOutput.text = "Speech recognition not available: ${e.message}"
        }
    }

    // Basic command handling
    private fun handleCommandAndSpeak(text: String) {
        val cmd = text.lowercase(Locale.getDefault())
        val response = when {
            cmd.contains("time") -> {
                val now = Calendar.getInstance()
                val h = now.get(Calendar.HOUR_OF_DAY)
                val m = now.get(Calendar.MINUTE)
                "The time is %02d:%02d".format(h, m)
            }
            cmd.contains("date") -> {
                val today = Calendar.getInstance()
                val day = today.get(Calendar.DAY_OF_MONTH)
                val month = today.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.getDefault())
                val year = today.get(Calendar.YEAR)
                "Today is $day $month $year"
            }
            cmd.contains("open youtube") || cmd.contains("youtube") -> {
                "I can’t open apps yet, but I heard YouTube."
            }
            cmd.contains("hello") || cmd.contains("hi") -> {
                "Hello! How can I help you?"
            }
            cmd.contains("exit") || cmd.contains("quit") -> {
                "Goodbye!"
            }
            else -> {
                "I heard: $text. Try asking the time or date."
            }
        }

        speakText(response)
    }

    private fun speakText(text: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tts1")
        } else {
            @Suppress("DEPRECATION")
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null)
        }
        tvOutput.text = text
    }
}
