package com.safescan.medicalid.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.ImageReader
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.safescan.medicalid.data.MedicalProfile
import com.safescan.medicalid.qr.QrEngine
import com.safescan.medicalid.ui.components.openExternalUrl
import com.safescan.medicalid.ui.theme.SafeScanColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun QrScannerScreen(
    onProfileScanned: (MedicalProfile) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var torchOn by remember { mutableStateOf(false) }
    var scannedRawDialog by remember { mutableStateOf<String?>(null) }
    val scanLocked = remember { AtomicBoolean(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) cameraError = "Camera permission declined. You can still upload a QR screenshot from Gallery."
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val decoded = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)?.let { QrEngine.decodeQrFromBitmap(it) }
                    }
                }.getOrNull()
            }
            if (decoded.isNullOrBlank()) {
                onShowMessage("No QR code found in that image. Try a clearer crop.")
            } else {
                triggerHaptic(context)
                handleDecodedPayload(decoded, onProfileScanned) { scannedRawDialog = it }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val cameraController = remember { Camera2QrController(context) }

    DisposableEffect(Unit) {
        onDispose {
            cameraController.release()
        }
    }

    LaunchedEffect(torchOn) {
        cameraController.setTorch(torchOn)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Scan Medical QR", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                Text(
                    "Works 100% offline • Point at lock screen QR",
                    color = SafeScanColors.TextMuted,
                    fontSize = 12.sp
                )
            }

            if (hasCameraPermission && cameraError == null) {
                IconButton(
                    onClick = { torchOn = !torchOn },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (torchOn) SafeScanColors.Cyan else SafeScanColors.BgCard)
                ) {
                    Icon(
                        imageVector = if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                        contentDescription = "Flashlight",
                        tint = if (torchOn) SafeScanColors.BgDeep else Color.White
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(Color.Black)
                .border(1.5.dp, SafeScanColors.Cyan.copy(alpha = 0.45f), RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (hasCameraPermission && cameraError == null) {
                AndroidView(
                    factory = { ctx ->
                        TextureView(ctx).apply {
                            surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                                    cameraController.start(
                                        textureView = this@apply,
                                        onDecoded = { raw ->
                                            if (scanLocked.compareAndSet(false, true)) {
                                                triggerHaptic(context)
                                                handleDecodedPayload(raw, onProfileScanned) {
                                                    scannedRawDialog = it
                                                }
                                            }
                                        },
                                        onError = { err -> cameraError = err }
                                    )
                                }

                                override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {}
                                override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                                    cameraController.release()
                                    return true
                                }
                                override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                ScannerReticleOverlay()
            } else {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.CameraAlt, null, tint = SafeScanColors.Cyan, modifier = Modifier.size(44.dp))
                    Text(
                        text = cameraError ?: "Camera permission needed to scan medical QR codes directly.",
                        color = SafeScanColors.TextSecondary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = SafeScanColors.Cyan)
                    ) {
                        Text("Allow Camera Access", color = SafeScanColors.BgDeep, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        OutlinedButton(
            onClick = {
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            shape = RoundedCornerShape(14.dp),
            border = ButtonDefaults.outlinedButtonBorder(true).copy(brush = SolidColor(SafeScanColors.Cyan)),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Icon(Icons.Rounded.PhotoLibrary, null, tint = SafeScanColors.Cyan)
            Spacer(Modifier.width(8.dp))
            Text("Scan QR from Gallery Screenshot", color = SafeScanColors.Cyan, fontWeight = FontWeight.ExtraBold)
        }
    }

    scannedRawDialog?.let { raw ->
        AlertDialog(
            onDismissRequest = {
                scannedRawDialog = null
                scanLocked.set(false)
            },
            containerColor = SafeScanColors.BgSurface,
            title = { Text("QR Code Detected", color = Color.White, fontWeight = FontWeight.Black) },
            text = { Text(raw, color = SafeScanColors.TextSecondary, fontSize = 13.sp) },
            confirmButton = {
                if (raw.startsWith("http://") || raw.startsWith("https://")) {
                    Button(
                        onClick = {
                            scannedRawDialog = null
                            scanLocked.set(false)
                            openExternalUrl(context, raw)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SafeScanColors.Cyan)
                    ) {
                        Text("Open Link", color = SafeScanColors.BgDeep, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    scannedRawDialog = null
                    scanLocked.set(false)
                }) {
                    Text("Scan Again", color = Color.White)
                }
            }
        )
    }
}

@Composable
private fun ScannerReticleOverlay() {
    val transition = rememberInfiniteTransition(label = "laser")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse),
        label = "laserProgress"
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        val boxSize = minOf(size.width, size.height) * 0.62f
        val left = (size.width - boxSize) / 2f
        val top = (size.height - boxSize) / 2f
        val right = left + boxSize
        val bottom = top + boxSize
        val len = 36f
        val stroke = 7f
        val cyan = SafeScanColors.Cyan

        // Corner brackets
        drawLine(cyan, Offset(left, top + len), Offset(left, top), stroke, StrokeCap.Round)
        drawLine(cyan, Offset(left, top), Offset(left + len, top), stroke, StrokeCap.Round)

        drawLine(cyan, Offset(right - len, top), Offset(right, top), stroke, StrokeCap.Round)
        drawLine(cyan, Offset(right, top), Offset(right, top + len), stroke, StrokeCap.Round)

        drawLine(cyan, Offset(left, bottom - len), Offset(left, bottom), stroke, StrokeCap.Round)
        drawLine(cyan, Offset(left, bottom), Offset(left + len, bottom), stroke, StrokeCap.Round)

        drawLine(cyan, Offset(right - len, bottom), Offset(right, bottom), stroke, StrokeCap.Round)
        drawLine(cyan, Offset(right, bottom - len), Offset(right, bottom), stroke, StrokeCap.Round)

        val laserY = top + 14f + (boxSize - 28f) * progress
        drawLine(
            color = cyan.copy(alpha = 0.85f),
            start = Offset(left + 12f, laserY),
            end = Offset(right - 12f, laserY),
            strokeWidth = 4f,
            cap = StrokeCap.Round
        )
    }
}

private fun handleDecodedPayload(
    raw: String,
    onProfile: (MedicalProfile) -> Unit,
    onNonProfile: (String) -> Unit
) {
    val parsed = MedicalProfile.parseFromScannedPayload(raw)
    if (parsed != null) {
        onProfile(parsed)
    } else {
        onNonProfile(raw)
    }
}

private fun triggerHaptic(context: Context) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator.vibrate(VibrationEffect.createOneShot(80, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            val v = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(80, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(80)
            }
        }
    }
}

private class Camera2QrController(private val context: Context) {
    private var thread: HandlerThread? = null
    private var handler: Handler? = null
    private var cameraDevice: CameraDevice? = null
    private var session: CameraCaptureSession? = null
    private var imageReader: ImageReader? = null
    private var previewBuilder: CaptureRequest.Builder? = null
    private var lastAnalyzeMs = 0L

    @SuppressLint("MissingPermission")
    fun start(
        textureView: TextureView,
        onDecoded: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        release()
        runCatching {
            val bgThread = HandlerThread("SafeScanCam").apply { start() }
            thread = bgThread
            val bgHandler = Handler(bgThread.looper)
            handler = bgHandler

            val mgr = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val camId = mgr.cameraIdList.firstOrNull { id ->
                mgr.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            } ?: mgr.cameraIdList.firstOrNull()
            if (camId == null) {
                onError("No camera available on this device.")
                return
            }

            val reader = ImageReader.newInstance(640, 480, ImageFormat.YUV_420_888, 2)
            imageReader = reader
            reader.setOnImageAvailableListener({ ir ->
                val image = runCatching { ir.acquireLatestImage() }.getOrNull() ?: return@setOnImageAvailableListener
                try {
                    val now = System.currentTimeMillis()
                    if (now - lastAnalyzeMs < 180L) return@setOnImageAvailableListener
                    lastAnalyzeMs = now
                    val yPlane = image.planes[0]
                    val yBuffer = yPlane.buffer
                    val rowStride = yPlane.rowStride
                    val w = image.width
                    val h = image.height
                    val yBytes = ByteArray(w * h)
                    if (rowStride == w) {
                        yBuffer.get(yBytes)
                    } else {
                        for (row in 0 until h) {
                            yBuffer.position(row * rowStride)
                            yBuffer.get(yBytes, row * w, w)
                        }
                    }
                    val result = QrEngine.decodeQrFromYuv(yBytes, w, h)
                    if (!result.isNullOrBlank()) {
                        Handler(context.mainLooper).post { onDecoded(result) }
                    }
                } finally {
                    image.close()
                }
            }, bgHandler)

            mgr.openCamera(camId, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    cameraDevice = camera
                    runCatching {
                        val st = textureView.surfaceTexture ?: return
                        st.setDefaultBufferSize(1280, 720)
                        val previewSurface = Surface(st)
                        val builder = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                            addTarget(previewSurface)
                            addTarget(reader.surface)
                            set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                        }
                        previewBuilder = builder
                        @Suppress("DEPRECATION")
                        camera.createCaptureSession(
                            listOf(previewSurface, reader.surface),
                            object : CameraCaptureSession.StateCallback() {
                                override fun onConfigured(s: CameraCaptureSession) {
                                    session = s
                                    runCatching { s.setRepeatingRequest(builder.build(), null, bgHandler) }
                                }

                                override fun onConfigureFailed(s: CameraCaptureSession) {
                                    Handler(context.mainLooper).post {
                                        onError("Could not start camera preview. Try gallery QR upload below.")
                                    }
                                }
                            },
                            bgHandler
                        )
                    }.onFailure {
                        Handler(context.mainLooper).post {
                            onError("Camera unavailable right now. Use gallery QR upload below.")
                        }
                    }
                }

                override fun onDisconnected(camera: CameraDevice) {
                    camera.close()
                    cameraDevice = null
                }

                override fun onError(camera: CameraDevice, error: Int) {
                    camera.close()
                    cameraDevice = null
                    Handler(context.mainLooper).post {
                        onError("Could not open camera (code $error). Try gallery QR upload below.")
                    }
                }
            }, bgHandler)
        }.onFailure {
            onError("Camera initialization failed. Use gallery QR upload below.")
        }
    }

    fun setTorch(enabled: Boolean) {
        val s = session ?: return
        val b = previewBuilder ?: return
        val h = handler ?: return
        runCatching {
            b.set(
                CaptureRequest.FLASH_MODE,
                if (enabled) CaptureRequest.FLASH_MODE_TORCH else CaptureRequest.FLASH_MODE_OFF
            )
            s.setRepeatingRequest(b.build(), null, h)
        }
    }

    fun release() {
        runCatching { session?.close() }
        session = null
        runCatching { cameraDevice?.close() }
        cameraDevice = null
        runCatching { imageReader?.close() }
        imageReader = null
        runCatching { thread?.quitSafely() }
        thread = null
        handler = null
        previewBuilder = null
    }
}
