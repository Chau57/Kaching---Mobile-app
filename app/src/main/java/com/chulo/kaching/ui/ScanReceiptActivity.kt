package com.chulo.kaching.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.databinding.ActivityScanReceiptBinding
import com.chulo.kaching.logic.OCREngine
import kotlinx.coroutines.launch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Scan Receipt Activity - OCR scanning for receipts.
 * Uses CameraX and ML Kit for text recognition.
 */
class ScanReceiptActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityScanReceiptBinding
    private var imageCapture: ImageCapture? = null
    private lateinit var cameraExecutor: ExecutorService
    
    companion object {
        private const val PERMISSION_REQUEST_CAMERA = 1002
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityScanReceiptBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupUI()
        checkCameraPermission()
        cameraExecutor = Executors.newSingleThreadExecutor()
    }
    
    private fun setupUI() {
        binding.btnClose.setOnClickListener {
            finish()
        }
        
        binding.btnCapture.setOnClickListener {
            captureAndProcess()
        }
    }
    
    private fun checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CAMERA),
                PERMISSION_REQUEST_CAMERA
            )
        } else {
            startCamera()
        }
    }
    
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSION_REQUEST_CAMERA) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startCamera()
            } else {
                Toast.makeText(this, "Camera permission required", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }
    
    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(binding.previewView.surfaceProvider)
            }
            
            imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()
            
            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
            
            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageCapture)
            } catch (exc: Exception) {
                Toast.makeText(this, "Camera failed to start", Toast.LENGTH_SHORT).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }
    
    private fun captureAndProcess() {
        val imageCapture = imageCapture ?: return
        
        binding.btnCapture.isEnabled = false
        binding.tvStatus.text = "Processing..."
        
        imageCapture.takePicture(
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val bitmap = image.toBitmap()
                    image.close()
                    
                    processImage(bitmap)
                }
                
                override fun onError(exception: ImageCaptureException) {
                    runOnUiThread {
                        binding.btnCapture.isEnabled = true
                        binding.tvStatus.text = "Capture failed. Try again."
                    }
                }
            }
        )
    }
    
    private fun processImage(bitmap: Bitmap) {
        lifecycleScope.launch {
            try {
                val app = application as KachingApplication
                val transaction = OCREngine.processReceiptImage(bitmap, app.categoryClassifier)
                
                runOnUiThread {
                    if (transaction != null) {
                        // Save transaction
                        lifecycleScope.launch {
                            val app = application as KachingApplication
                            app.repository.insert(transaction)
                            
                            runOnUiThread {
                                Toast.makeText(
                                    this@ScanReceiptActivity,
                                    "Added: ${transaction.content} - ${transaction.amount}đ",
                                    Toast.LENGTH_SHORT
                                ).show()
                                finish()
                            }
                        }
                    } else {
                        binding.btnCapture.isEnabled = true
                        binding.tvStatus.text = "No amount found. Try again."
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.btnCapture.isEnabled = true
                    binding.tvStatus.text = "Error: ${e.message}"
                }
            }
        }
    }
    
    private fun ImageProxy.toBitmap(): Bitmap {
        val buffer = planes[0].buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        return android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }
    
    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }
}
