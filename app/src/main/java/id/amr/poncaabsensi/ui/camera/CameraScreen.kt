package id.amr.poncaabsensi.ui.camera

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.location.Location
import android.util.Base64
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import id.amr.poncaabsensi.ui.theme.*
import androidx.camera.core.ImageAnalysis
import android.annotation.SuppressLint
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.concurrent.Executors
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

import id.amr.poncaabsensi.ui.dashboard.DashboardViewModel
import id.amr.poncaabsensi.ui.dashboard.AttendanceState
import id.amr.poncaabsensi.data.local.LocationTracker
import id.amr.poncaabsensi.data.local.SecurityManager
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch

import androidx.lifecycle.compose.LocalLifecycleOwner

@Composable
fun CameraScreen(
    isCheckOut: Boolean = false,
    targetUserId: Int? = null,
    onPhotoTaken: () -> Unit = {},
    onNavigateBack: () -> Unit = {},
    viewModel: DashboardViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    
    val securityManager = remember { SecurityManager(context) }
    val locationTracker = remember { LocationTracker(context) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val attendanceState by viewModel.attendanceState.collectAsState()
    val history by viewModel.historyState.collectAsState()

    LaunchedEffect(Unit) {
        val token = securityManager.getToken() ?: ""
        if (token.isNotEmpty()) {
            viewModel.loadHistory(token, targetUserId)
        }
    }

    val now = java.time.LocalDateTime.now()
    val shiftDate = if (now.hour < 5) now.minusDays(1) else now
    val dateFormatterStr = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")
    val todayStr = shiftDate.format(dateFormatterStr)
    val todayHistory = history.firstOrNull { it.tanggal?.startsWith(todayStr) == true }

    val hasCheckedIn = todayHistory?.waktuMasuk != null
    val hasCheckedOut = todayHistory?.waktuKeluar != null
    val isScanner = securityManager.getRole() == "SCANNER"

    if (!isScanner && targetUserId == null && hasCheckedIn && hasCheckedOut) {
        LaunchedEffect(Unit) {
            android.widget.Toast.makeText(context, "Anda sudah absen masuk dan keluar hari ini.", android.widget.Toast.LENGTH_LONG).show()
            onNavigateBack()
        }
        return
    }

    LaunchedEffect(attendanceState) {
        when (attendanceState) {
            is AttendanceState.Success -> {
                android.widget.Toast.makeText(context, (attendanceState as AttendanceState.Success).message, android.widget.Toast.LENGTH_SHORT).show()
                onPhotoTaken()
                // Reset state so it doesn't trigger again immediately on next open
                viewModel.resetAttendanceState()
            }
            is AttendanceState.Error -> {
                android.widget.Toast.makeText(context, (attendanceState as AttendanceState.Error).message, android.widget.Toast.LENGTH_LONG).show()
                viewModel.resetAttendanceState()
            }
            else -> {}
        }
    }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasCameraPermission = permissions[Manifest.permission.CAMERA] ?: hasCameraPermission
        hasLocationPermission = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: hasLocationPermission
    }

    val settingResultRequest = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { _ -> }

    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            val locationRequest = com.google.android.gms.location.LocationRequest.Builder(com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY, 10000).build()
            val builder = com.google.android.gms.location.LocationSettingsRequest.Builder().addLocationRequest(locationRequest)
            val client = com.google.android.gms.location.LocationServices.getSettingsClient(context)
            
            client.checkLocationSettings(builder.build()).addOnFailureListener { exception ->
                if (exception is com.google.android.gms.common.api.ResolvableApiException) {
                    try {
                        val intentSenderRequest = androidx.activity.result.IntentSenderRequest.Builder(exception.resolution).build()
                        settingResultRequest.launch(intentSenderRequest)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission || !hasLocationPermission) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.CAMERA,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }
    
    val profile by viewModel.profileState.collectAsState()
    
    LaunchedEffect(profile) {
        if (profile == null) {
            val token = securityManager.getToken()
            if (!token.isNullOrEmpty()) {
                viewModel.loadProfile(token)
            }
        }
    }

    var currentTime by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = LocalTime.now()
            delay(1000L) // Update setiap detik
        }
    }
    
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val formattedTime = currentTime.format(timeFormatter)

    val jamMasukBatas = remember(profile) {
        try {
            val timeStr = profile?.jamMasukKerja ?: "08:00"
            val parts = timeStr.split(":")
            LocalTime.of(parts[0].toInt(), parts[1].toInt())
        } catch (e: Exception) {
            LocalTime.of(8, 0)
        }
    }
    val jamPulangBatas = remember(profile) {
        try {
            val timeStr = profile?.jamKeluarKerja ?: "17:00"
            val parts = timeStr.split(":")
            LocalTime.of(parts[0].toInt(), parts[1].toInt())
        } catch (e: Exception) {
            LocalTime.of(17, 0)
        }
    }

    

    val actualIsCheckOut = isCheckOut

    val statusText: String
    val statusColor: Color
    val statusIcon: String

    if (actualIsCheckOut) {
        if (currentTime.isBefore(jamPulangBatas)) {
            statusText = "Pulang Cepat"
            statusColor = MaterialTheme.colorScheme.error
            statusIcon = "⚠️"
        } else {
            statusText = "Sesuai Jadwal"
            statusColor = success_color
            statusIcon = "✅"
        }
    } else {
        if (currentTime.isAfter(jamMasukBatas)) {
            statusText = "Terlambat"
            statusColor = MaterialTheme.colorScheme.error
            statusIcon = "⚠️"
        } else {
            statusText = "Tepat Waktu"
            statusColor = success_color
            statusIcon = "✅"
        }
    }

    var isFaceDetected by remember { mutableStateOf(false) }
    var isLivenessVerified by remember { mutableStateOf(false) }
    var isReadyToCapture by remember { mutableStateOf(false) }
    var countdownText by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }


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

    val imageCapture = remember { ImageCapture.Builder().build() }

    // Delay setelah kedip terdeteksi: beri waktu user buka mata & berpose
    LaunchedEffect(isLivenessVerified) {
        if (isLivenessVerified && !isReadyToCapture && !isProcessing) {
            countdownText = "Kedipan terdeteksi! Buka mata & bersiap..."
            delay(1500L)
            countdownText = ""
            isReadyToCapture = true
        }
    }

    // Ambil foto setelah delay selesai
    LaunchedEffect(isReadyToCapture) {
        if (isReadyToCapture && !isProcessing && attendanceState !is AttendanceState.Loading) {
            isProcessing = true
            val executor = ContextCompat.getMainExecutor(context)
            imageCapture.takePicture(executor, object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val base64Photo = imageProxyToBase64(image)
                    image.close()
                    coroutineScope.launch {
                        try {
                            val loc = locationTracker.getCurrentLocation()
                            val lat = loc?.latitude ?: 0.0
                            val lng = loc?.longitude ?: 0.0
                            val token = securityManager.getToken() ?: ""
                            if (actualIsCheckOut) {
                                viewModel.checkOut(token, lat, lng, base64Photo, targetUserId)
                            } else {
                                viewModel.checkIn(token, lat, lng, base64Photo, targetUserId)
                            }
                        } catch (e: SecurityException) {
                            if (e.message == "MOCK_LOCATION") {
                                android.widget.Toast.makeText(context, "Terdeteksi Fake GPS! Mohon matikan aplikasi Fake GPS Anda.", android.widget.Toast.LENGTH_LONG).show()
                                isProcessing = false
                                isLivenessVerified = false
                                isReadyToCapture = false
                            }
                        }
                    }
                }
                override fun onError(exception: ImageCaptureException) {
                    android.util.Log.e("CameraScreen", "Photo capture failed", exception)
                    isProcessing = false
                    isLivenessVerified = false
                    isReadyToCapture = false
                }
            })
        }
    }

    LaunchedEffect(attendanceState) {
        if (attendanceState is AttendanceState.Error) {
            isProcessing = false
            isLivenessVerified = false
            isReadyToCapture = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(md_theme_light_inverseSurface)
    ) {
        if (hasCameraPermission) {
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
                                it.setAnalyzer(cameraExecutor) { imageProxy ->
                                    @SuppressLint("UnsafeOptInUsageError")
                                    val mediaImage = imageProxy.image
                                    if (mediaImage != null) {
                                        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                                        faceDetector.process(image)
                                            .addOnSuccessListener { faces ->
                                                if (faces.isNotEmpty()) {
                                                    isFaceDetected = true
                                                    val face = faces[0]
                                                    val leftEyeOpen = face.leftEyeOpenProbability ?: 1.0f
                                                    val rightEyeOpen = face.rightEyeOpenProbability ?: 1.0f
                                                    // Require blink for liveness verification
                                                    if (leftEyeOpen < 0.3f && rightEyeOpen < 0.3f) {
                                                        isLivenessVerified = true
                                                    }
                                                } else {
                                                    isFaceDetected = false
                                                }
                                            }
                                            .addOnFailureListener {
                                                isFaceDetected = false
                                            }
                                            .addOnCompleteListener {
                                                imageProxy.close()
                                            }
                                    } else {
                                        imageProxy.close()
                                    }
                                }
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
                            Log.e("CameraScreen", "Use case binding failed", e)
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    
                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Placeholder if no permission
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                Text("Izin kamera diperlukan", color = Color.White)
            }
        }


        // Center: Facial guide instruction
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 120.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Instruction text
            Surface(
                color = Color.Black.copy(alpha = 0.6f),
                shape = RoundedCornerShape(24.dp)
            ) {
                Text(
                    text = if (isProcessing || attendanceState is AttendanceState.Loading) "Memproses absensi..." 
                           else if (isLivenessVerified && !isReadyToCapture) "Kedipan terdeteksi! Buka mata & bersiap..." 
                           else if (isReadyToCapture) "Mengambil foto..." 
                           else if (isFaceDetected) "Berkediplah untuk verifikasi!" 
                           else "Arahkan wajah Anda ke kamera",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isLivenessVerified || isProcessing) success_color else Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Status badges row
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Liveness Active badge
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = success_color.copy(alpha = 0.2f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        success_color.copy(alpha = 0.3f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("📡", fontSize = 12.sp)
                        Text(
                            text = "Liveness Active",
                            style = MaterialTheme.typography.labelMedium,
                            color = surface_container_lowest
                        )
                    }
                }

                // GPS Verified badge
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (hasLocationPermission) success_color.copy(alpha = 0.2f) else MaterialTheme.colorScheme.error.copy(alpha = 0.2f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (hasLocationPermission) success_color.copy(alpha = 0.3f) else MaterialTheme.colorScheme.error.copy(alpha = 0.3f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (hasLocationPermission) "📍" else "⚠️", fontSize = 12.sp)
                        Text(
                            text = if (hasLocationPermission) "GPS Verified" else "No GPS",
                            style = MaterialTheme.typography.labelMedium,
                            color = surface_container_lowest
                        )
                    }
                }
            }
        }

        // Bottom action card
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
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                shape = RoundedCornerShape(12.dp),
                color = surface_container_lowest,
                shadowElevation = 8.dp
            ) {
                Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                    // Green left border
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(4.dp)
                            .background(success_color)
                    )
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = if (actualIsCheckOut) "Absen Keluar" else "Absen Masuk",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = md_theme_light_onSurfaceVariant
                                )
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = formattedTime,
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "WIB",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = md_theme_light_onSurfaceVariant
                                    )
                                }
                            }

                            // Status badge
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = statusColor.copy(alpha = 0.1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(statusIcon, fontSize = 12.sp)
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = statusColor
                                    )
                                }
                            }
                        }

                        // Auto Capture state instead of Button
                        if (isProcessing || attendanceState is AttendanceState.Loading) {
                            Box(modifier = Modifier.fillMaxWidth().height(52.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = md_theme_light_primary)
                            }
                        } else {
                            Box(modifier = Modifier.fillMaxWidth().height(52.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Menunggu verifikasi wajah...",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = md_theme_light_onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Loading Overlay
        if (attendanceState is AttendanceState.Loading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f))
                    .clickable { },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    CircularProgressIndicator(
                        color = md_theme_light_primaryContainer,
                        modifier = Modifier.size(72.dp),
                        strokeWidth = 6.dp
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Memproses Absensi...",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Foto berhasil diambil.\nAnda sudah bisa meninggalkan kamera.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = 0.8f),
                            textAlign = TextAlign.Center
                        )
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
    matrix.postScale(-1f, 1f) // Un-mirror front camera photo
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
