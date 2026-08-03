package id.amr.poncafood.ui.auth

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.util.Base64
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import id.amr.poncafood.ui.theme.*
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.util.concurrent.Executors

@Composable
fun FaceRegistrationScreen(
    onRegistrationSuccess: () -> Unit,
    onCancel: () -> Unit = {},
    viewModel: AuthViewModel,
    token: String,
    targetUserId: Int? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val loginState by viewModel.loginState.collectAsState()
    val targetFaceRegistrationState by viewModel.targetFaceRegistrationState.collectAsState()
    
    val currentState = if (targetUserId != null) targetFaceRegistrationState else loginState

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(currentState) {
        if (currentState is LoginState.Success) {
            onRegistrationSuccess()
        } else if (currentState is LoginState.Error) {
            android.widget.Toast.makeText(
                context,
                (currentState as LoginState.Error).message,
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }

    val imageCapture = remember { ImageCapture.Builder().build() }

    var livenessStep by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var instructionText by remember { mutableStateOf("Tengok ke Kanan") }
    var isCapturing by remember { mutableStateOf(false) }

    val options = remember {
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_NONE)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .build()
    }
    
    val faceDetector = remember { FaceDetection.getClient(options) }
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdown()
            faceDetector.close()
        }
    }

    fun capturePhoto() {
        val executor = ContextCompat.getMainExecutor(context)
        imageCapture.takePicture(executor, object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                val base64Photo = imageProxyToBase64(image)
                image.close()
                if (targetUserId != null) {
                    viewModel.registerFaceForTarget(token, base64Photo, targetUserId)
                } else {
                    viewModel.registerFace(token, base64Photo)
                }
            }
            override fun onError(exception: ImageCaptureException) {
                Log.e("FaceRegistration", "Photo capture failed", exception)
            }
        })
    }

    LaunchedEffect(livenessStep) {
        when (livenessStep) {
            0 -> instructionText = "Geleng Kepala ke Kanan"
            1 -> instructionText = "Geleng Kepala ke Kiri"
            2 -> instructionText = "Tatap Lurus & Tersenyum"
            3 -> {
                instructionText = "Verifikasi Berhasil! Mengambil foto..."
                if (!isCapturing) {
                    isCapturing = true
                    capturePhoto()
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(md_theme_light_inverseSurface)
    ) {
        if (currentState is LoginState.Loading) {
            // Processing Screen
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(64.dp),
                    color = md_theme_light_primary,
                    strokeWidth = 6.dp
                )
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Sedang Memproses Wajah Anda...",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Tunggu sebentar ya, Anda tidak perlu menatap layar lagi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 32.dp)
                )
            }
        } else if (hasCameraPermission) {
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    
                    cameraProviderFuture.addListener({
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }
                        
                        val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA

                        val imageAnalyzer = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                            .also {
                                it.setAnalyzer(cameraExecutor, { imageProxy ->
                                    @SuppressLint("UnsafeOptInUsageError")
                                    val mediaImage = imageProxy.image
                                    if (mediaImage != null && livenessStep < 4) {
                                        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                                        faceDetector.process(image)
                                            .addOnSuccessListener { faces ->
                                                for (face in faces) {
                                                    val rotY = face.headEulerAngleY
                                                    val rotX = face.headEulerAngleX
                                                    val smileProb = face.smilingProbability ?: 0f

                                                    when (livenessStep) {
                                                        0 -> if (rotY < -15f) livenessStep = 1
                                                        1 -> if (rotY > 15f) livenessStep = 2
                                                        2 -> if (rotY > -10f && rotY < 10f && rotX > -10f && rotX < 10f && smileProb > 0.3f) {
                                                            livenessStep = 3
                                                        }
                                                    }
                                                }
                                            }
                                            .addOnCompleteListener {
                                                imageProxy.close()
                                            }
                                    } else {
                                        imageProxy.close()
                                    }
                                })
                            }

                        try {
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                cameraSelector,
                                preview,
                                imageCapture,
                                imageAnalyzer
                            )
                        } catch(e: Exception) {
                            Log.e("FaceRegistration", "Use case binding failed", e)
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    
                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                Text("Izin kamera diperlukan", color = Color.White)
            }
        }

        if (currentState !is LoginState.Loading) {
            // Tombol Kembali
        androidx.compose.material3.IconButton(
            onClick = onCancel,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(top = 16.dp, start = 16.dp)
                .background(Color.Black.copy(alpha = 0.5f), androidx.compose.foundation.shape.CircleShape)
        ) {
            androidx.compose.material3.Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Kembali",
                tint = Color.White
            )
        }

        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().padding(top = 70.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.6f),
                shape = RoundedCornerShape(24.dp)
            ) {
                Text(
                    text = instructionText,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            LinearProgressIndicator(
                progress = { livenessStep / 3f },
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = md_theme_light_primary,
                trackColor = Color.White.copy(alpha = 0.3f),
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            md_theme_light_inverseSurface.copy(alpha = 0.9f)
                        )
                    )
                )
                .padding(top = 48.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp),
                shape = RoundedCornerShape(12.dp),
                color = surface_container_lowest,
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Ikuti instruksi di layar. Foto akan otomatis diambil saat verifikasi selesai.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = md_theme_light_onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    if (currentState is LoginState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.padding(top = 16.dp).size(40.dp),
                            color = md_theme_light_primary
                        )
                    }
                }
            }
        }
        }
    }
}

private fun imageProxyToBase64(image: ImageProxy): String {
    val planeProxy = image.planes[0]
    val buffer: ByteBuffer = planeProxy.buffer
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    val originalBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    val matrix = Matrix()
    matrix.postRotate(image.imageInfo.rotationDegrees.toFloat())
    val rotatedBitmap = Bitmap.createBitmap(originalBitmap, 0, 0, originalBitmap.width, originalBitmap.height, matrix, true)
    
    // Scale down if image is too large (max 800px on the longest side)
    val maxDimension = 800
    val finalBitmap = if (rotatedBitmap.width > maxDimension || rotatedBitmap.height > maxDimension) {
        val aspectRatio = rotatedBitmap.width.toFloat() / rotatedBitmap.height.toFloat()
        val targetWidth = if (aspectRatio > 1) maxDimension else (maxDimension * aspectRatio).toInt()
        val targetHeight = if (aspectRatio > 1) (maxDimension / aspectRatio).toInt() else maxDimension
        Bitmap.createScaledBitmap(rotatedBitmap, targetWidth, targetHeight, true)
    } else {
        rotatedBitmap
    }
    
    val outputStream = ByteArrayOutputStream()
    finalBitmap.compress(Bitmap.CompressFormat.JPEG, 90, outputStream)
    val byteArray = outputStream.toByteArray()
    return Base64.encodeToString(byteArray, Base64.NO_WRAP)
}
