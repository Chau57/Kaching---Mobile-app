package com.chulo.kaching.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.compose_demo.*
import com.chulo.kaching.logic.OCREngine
import androidx.compose.ui.res.painterResource
import com.chulo.kaching.R
import com.chulo.kaching.logic.VoiceProcessor
import com.chulo.kaching.ui.AddExpenseActivity
import kotlinx.coroutines.launch
import java.util.*
import java.util.concurrent.Executors

/**
 * Smart Add Screen - Jetpack Compose version
 * Combines Voice Input and Scan Receipt in a tabbed interface.
 * Uses custom Canvas drawings for icons to avoid "machine-like" standard icons.
 */

// Tab types for Smart Add
enum class SmartAddTab {
    VOICE, SCAN
}

@Composable
fun SmartAddScreen(
    onClose: () -> Unit,
    onTransactionAdded: (String, Long) -> Unit,
    shouldAutoSave: Boolean = true
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(SmartAddTab.VOICE) }
    
    // ... (Gradient Box)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFF8F4FF),
                        Color(0xFFFFF0F5),
                        Color(0xFFF0F8FF)
                    )
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            SmartAddHeader(
                onClose = onClose,
                onHelp = {
                    Toast.makeText(
                        context,
                        "Tip: Voice: Say \"Cà phê 35k\"\nScan: Take a photo of receipt",
                        Toast.LENGTH_LONG
                    ).show()
                }
            )
            
            // Tab Selector
            SmartAddTabSelector(
                selectedTab = selectedTab,
                onTabChange = { selectedTab = it }
            )
            
            // Content based on selected tab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (selectedTab) {
                    SmartAddTab.VOICE -> VoiceInputContent(
                        onTransactionAdded = onTransactionAdded,
                        shouldAutoSave = shouldAutoSave,
                        onSwitchToManual = {
                            context.startActivity(Intent(context, AddExpenseActivity::class.java))
                        }
                    )
                    SmartAddTab.SCAN -> ScanReceiptContent(
                        onTransactionAdded = onTransactionAdded,
                        shouldAutoSave = shouldAutoSave
                    )
                }
            }
        }
    }
}


@Composable
fun SmartAddHeader(
    onClose: () -> Unit,
    onHelp: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Close button (Text)
        TextButton(
            onClick = onClose,
            colors = ButtonDefaults.textButtonColors(contentColor = TextSecondary)
        ) {
            Text("Close", fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
        
        // Title
        Text(
            text = "✨ Smart Add",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        
        // Help button (Text)
        TextButton(
            onClick = onHelp,
            colors = ButtonDefaults.textButtonColors(contentColor = Lavender)
        ) {
            Text("Help", fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun SmartAddTabSelector(
    selectedTab: SmartAddTab,
    onTabChange: (SmartAddTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        // Voice Tab
        TabButton(
            text = "Voice",
            isSelected = selectedTab == SmartAddTab.VOICE,
            onClick = { onTabChange(SmartAddTab.VOICE) },
            selectedColor = Lavender,
            modifier = Modifier.weight(1f)
        )
        
        Spacer(modifier = Modifier.width(8.dp))
        
        // Scan Tab
        TabButton(
            text = "Scan",
            isSelected = selectedTab == SmartAddTab.SCAN,
            onClick = { onTabChange(SmartAddTab.SCAN) },
            selectedColor = Mint,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TabButton(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    selectedColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) selectedColor else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 15.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) Color.White else TextSecondary
        )
    }
}

// ============== VOICE INPUT CONTENT ==============
@Composable
fun VoiceInputContent(
    onTransactionAdded: (String, Long) -> Unit,
    shouldAutoSave: Boolean,
    onSwitchToManual: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    var isListening by remember { mutableStateOf(false) }
    var transcribedText by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf("Tap to speak") }
    var hasPermission by remember { mutableStateOf(false) }
    
    // Speech Recognizer
    val speechRecognizer = remember { 
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }
    
    // Permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (!granted) {
            Toast.makeText(context, "Microphone permission required", Toast.LENGTH_SHORT).show()
        }
    }
    
    // Check permission on start
    LaunchedEffect(Unit) {
        hasPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        
        if (!hasPermission) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    
    // Setup recognition listener
    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                statusText = "Listening..."
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                isListening = false
                statusText = "Processing..."
            }
            override fun onError(error: Int) {
                isListening = false
                statusText = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected. Try again!"
                    SpeechRecognizer.ERROR_NETWORK -> "Network error"
                    else -> "Tap to speak"
                }
            }
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    transcribedText = matches[0]
                    // Process the transcription
                    val transaction = VoiceProcessor.processVoiceInput(transcribedText)
                    if (transaction != null) {
                        scope.launch {
                            if (shouldAutoSave) {
                                val app = context.applicationContext as KachingApplication
                                app.repository.insert(transaction)
                            }
                            onTransactionAdded(transaction.content, transaction.amount)
                        }
                    } else {
                        statusText = "Couldn't extract amount. Try again!"
                    }
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    transcribedText = matches[0]
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        
        onDispose {
            speechRecognizer?.destroy()
        }
    }
    
    // Start/Stop listening function
    fun toggleListening() {
        if (!hasPermission) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        
        if (isListening) {
            speechRecognizer?.stopListening()
            isListening = false
        } else {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }
            speechRecognizer?.startListening(intent)
        }
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Transcription Badge
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Lavender.copy(alpha = 0.1f))
        ) {
            Text(
                text = "Your Speech",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Lavender
            )
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Transcribed Text
        Text(
            text = transcribedText.ifEmpty { "Say something..." },
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = if (transcribedText.isEmpty()) TextHint else TextPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        
        Spacer(modifier = Modifier.weight(0.3f))
        
        // Voice Bubble with Custom Icon
        VoiceBubble(
            isListening = isListening,
            onClick = { toggleListening() }
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Status Text
        Text(
            text = statusText,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Lavender
        )
        
        Spacer(modifier = Modifier.weight(0.5f))
        
        // Quick Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Type Manually Button
            OutlinedButton(
                onClick = onSwitchToManual,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralPink)
            ) {
                Text("Type Manually", fontWeight = FontWeight.Bold)
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Hint
        Text(
            text = "Tip: Try \"Cà phê 35k\" or \"Uber 50 ngàn\"",
            fontSize = 14.sp,
            color = TextHint,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun VoiceBubble(
    isListening: Boolean,
    onClick: () -> Unit
) {
    // Pulse animation
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening) 1.15f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(180.dp)
            .clickable { onClick() }
    ) {
        // Outer glow
        Box(
            modifier = Modifier
                .size(180.dp)
                .scale(if (isListening) scale else 1f)
                .clip(CircleShape)
                .background(Lavender.copy(alpha = 0.15f))
        )
        
        // Middle ring
        Box(
            modifier = Modifier
                .size(150.dp)
                .clip(CircleShape)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Lavender,
                            Lavender.copy(alpha = 0.7f)
                        )
                    )
                )
        )
        
        // Custom XML Mic
        Icon(
            painter = painterResource(id = R.drawable.ic_custom_mic),
            contentDescription = "Microphone",
            tint = Color.Unspecified, 
            modifier = Modifier.size(60.dp)
        )
    }
}

// ============== SCAN RECEIPT CONTENT ==============
@Composable
fun ScanReceiptContent(
    onTransactionAdded: (String, Long) -> Unit,
    shouldAutoSave: Boolean
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    
    var hasPermission by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Point camera at receipt") }
    var isProcessing by remember { mutableStateOf(false) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    
    // Gallery Launcher
    val pickMedia = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val bitmap = loadBitmapFromUri(context, uri)
            if (bitmap != null) {
                isProcessing = true
                statusText = "Extracting text..."
                
                scope.launch {
                    try {
                        val app = context.applicationContext as KachingApplication
                        // Move OCR to background
                        val transaction = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                           OCREngine.processReceiptImage(bitmap, app.categoryClassifier)
                        }
                        
                        if (transaction != null) {
                            if (shouldAutoSave) {
                                app.repository.insert(transaction)
                            }
                            onTransactionAdded(transaction.content, transaction.amount)
                        } else {
                            statusText = "No amount found. Try again."
                            isProcessing = false
                        }
                    } catch (e: Exception) {
                        statusText = "Error: ${e.message}"
                        isProcessing = false
                    }
                }
            } else {
                statusText = "Failed to load image"
            }
        }
    }
    
    // Permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (!granted) {
            Toast.makeText(context, "Camera permission required", Toast.LENGTH_SHORT).show()
        }
    }
    
    // Check permission
    LaunchedEffect(Unit) {
        hasPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        
        if (!hasPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Camera Preview
        Card(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (hasPermission) {
                    // Camera Preview - use remembered PreviewView to avoid rebinding
                    var previewView by remember { mutableStateOf<PreviewView?>(null) }
                    
                    // Bind camera only once when previewView is available
                    LaunchedEffect(previewView) {
                        val view = previewView ?: return@LaunchedEffect
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                        cameraProviderFuture.addListener({
                            try {
                                val cameraProvider = cameraProviderFuture.get()
                                
                                val preview = Preview.Builder().build().also {
                                    it.setSurfaceProvider(view.surfaceProvider)
                                }
                                
                                val capture = ImageCapture.Builder()
                                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                    .build()
                                imageCapture = capture
                                
                                cameraProvider.unbindAll()
                                cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    capture
                                )
                            } catch (e: Exception) {
                                statusText = "Camera failed: ${e.message}"
                            }
                        }, ContextCompat.getMainExecutor(context))
                    }
                    
                    AndroidView(
                        factory = { ctx ->
                            PreviewView(ctx).apply {
                                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                                previewView = this
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                    
                    // Receipt guide overlay (Cleaner)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                            contentAlignment = Alignment.Center
                    ) {
                        // Corners only or clearer frame
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.9f)
                                .fillMaxHeight(0.75f)
                                .border(
                                    width = 2.dp,
                                    color = Color.White.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(24.dp)
                                )
                        )
                    }
                } else {
                    // No permission state
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_custom_camera),
                            contentDescription = null,
                            tint = TextHint,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "Camera permission required",
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }
                        ) {
                            Text("Grant Permission")
                        }
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Status Text
        Text(
            text = statusText,
            fontSize = 14.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Actions Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Gallery Button
            FilledTonalIconButton(
                onClick = { 
                    pickMedia.launch(
                        androidx.activity.result.PickVisualMediaRequest(
                            ActivityResultContracts.PickVisualMedia.ImageOnly
                        )
                    ) 
                },
                modifier = Modifier.size(56.dp),
                enabled = !isProcessing,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = Color.White,
                    contentColor = TextPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoLibrary,
                    contentDescription = "Gallery",
                    modifier = Modifier.size(24.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(32.dp))
            
            // Capture Button (Large)
            Box(
                contentAlignment = Alignment.Center
            ) {
                // Outer ring
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .border(3.dp, Mint, CircleShape)
                )
                
                Button(
                    onClick = {
                        val capture = imageCapture ?: return@Button
                        isProcessing = true
                        statusText = "Processing..."
                        
                        capture.takePicture(
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageCapturedCallback() {
                                override fun onCaptureSuccess(image: ImageProxy) {
                                    scope.launch {
                                        try {
                                            val bitmap = image.toBitmap()
                                            image.close()
                                            
                                            val app = context.applicationContext as KachingApplication
                                            val transaction = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                               OCREngine.processReceiptImage(bitmap, app.categoryClassifier)
                                            }
                                            if (transaction != null) {
                                                if (shouldAutoSave) {
                                                    app.repository.insert(transaction)
                                                }
                                                onTransactionAdded(transaction.content, transaction.amount)
                                            } else {
                                                statusText = "No amount found. Try again."
                                                isProcessing = false
                                            }
                                        } catch (e: Exception) {
                                            statusText = "Error: ${e.message}"
                                            isProcessing = false
                                        }
                                    }
                                }
                                
                                override fun onError(exception: ImageCaptureException) {
                                    statusText = "Capture failed. Try again."
                                    isProcessing = false
                                }
                            }
                        )
                    },
                    modifier = Modifier.size(64.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Mint),
                    contentPadding = PaddingValues(0.dp),
                    enabled = hasPermission && !isProcessing
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Capture",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.width(32.dp))
            
            // Placeholder for symmetry or flash toggle (Invisible for now)
            Spacer(modifier = Modifier.size(56.dp))
        }
        
        // Tip text at the very bottom
        Text(
            text = "Tip: Make sure amount is visible",
            fontSize = 12.sp,
            color = TextHint,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 8.dp)
        )

    }
}

// Extension function
private fun ImageProxy.toBitmap(): Bitmap {
    val buffer = planes[0].buffer
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    return android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
}

private fun loadBitmapFromUri(context: android.content.Context, uri: android.net.Uri): Bitmap? {
    return try {
        context.contentResolver.openInputStream(uri)?.use { inputStream ->
            android.graphics.BitmapFactory.decodeStream(inputStream)
        }
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}
