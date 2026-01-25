package com.chulo.kaching.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.animation.AnimationUtils
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.R
import com.chulo.kaching.data.TransactionSource
import com.chulo.kaching.databinding.ActivityVoiceInputBinding
import com.chulo.kaching.logic.VoiceProcessor
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Voice Input Activity - Whimsical AI voice entry screen.
 * Uses Android SpeechRecognizer for voice-to-text.
 */
class VoiceInputActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityVoiceInputBinding
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    
    companion object {
        private const val PERMISSION_REQUEST_AUDIO = 1001
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityVoiceInputBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupUI()
        checkAudioPermission()
    }
    
    private fun setupUI() {
        binding.btnClose.setOnClickListener {
            finish()
        }
        
        binding.btnHelp.setOnClickListener {
            Toast.makeText(this, "💡 Say what you spent!\nExample: 'Coffee 50k' or 'Lunch 100 thousand'", Toast.LENGTH_LONG).show()
        }
        
        binding.voiceBubbleContainer.setOnClickListener {
            if (isListening) {
                stopListening()
            } else {
                startListening()
            }
        }
        
        binding.btnScanReceipt.setOnClickListener {
            startActivity(Intent(this, ScanReceiptActivity::class.java))
            finish()
        }
        
        // New: Type manually button
        binding.btnTypeManual.setOnClickListener {
            startActivity(Intent(this, AddExpenseActivity::class.java))
            finish()
        }
    }
    
    private fun checkAudioPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) 
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                PERMISSION_REQUEST_AUDIO
            )
        } else {
            initSpeechRecognizer()
        }
    }
    
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSION_REQUEST_AUDIO) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                initSpeechRecognizer()
            } else {
                Toast.makeText(this, "Microphone permission required for voice input", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun initSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "Speech recognition not available", Toast.LENGTH_SHORT).show()
            return
        }
        
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                binding.tvListening.text = getString(R.string.listening)
                startPulseAnimation()
            }
            
            override fun onBeginningOfSpeech() {}
            
            override fun onRmsChanged(rmsdB: Float) {
                // Could animate bubble size based on voice level
            }
            
            override fun onBufferReceived(buffer: ByteArray?) {}
            
            override fun onEndOfSpeech() {
                isListening = false
                stopPulseAnimation()
            }
            
            override fun onError(error: Int) {
                isListening = false
                stopPulseAnimation()
                val errorMessage = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected"
                    SpeechRecognizer.ERROR_NETWORK -> "Network error"
                    else -> "Error occurred"
                }
                binding.tvListening.text = errorMessage
            }
            
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    val transcription = matches[0]
                    binding.tvTranscribedText.text = transcription
                    processTranscription(transcription)
                }
            }
            
            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    binding.tvTranscribedText.text = matches[0]
                }
            }
            
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        
        // Auto-start listening
        startListening()
    }
    
    private fun startListening() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        
        speechRecognizer?.startListening(intent)
    }
    
    private fun stopListening() {
        speechRecognizer?.stopListening()
        isListening = false
        stopPulseAnimation()
    }
    
    private fun startPulseAnimation() {
        val pulse = AnimationUtils.loadAnimation(this, R.anim.pulse)
        binding.voiceBubbleContainer.startAnimation(pulse)
    }
    
    private fun stopPulseAnimation() {
        binding.voiceBubbleContainer.clearAnimation()
    }
    
    private fun processTranscription(transcription: String) {
        val transaction = VoiceProcessor.processVoiceInput(transcription)
        
        if (transaction != null) {
            lifecycleScope.launch {
                val app = application as KachingApplication
                val id = app.repository.insert(transaction)
                
                runOnUiThread {
                    Toast.makeText(
                        this@VoiceInputActivity,
                        "Added: ${transaction.content} - ${transaction.amount}đ",
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                }
            }
        } else {
            binding.tvListening.text = "Couldn't extract amount. Try again!"
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        speechRecognizer?.destroy()
    }
}
