package com.iman.glassfun

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors
import java.io.File

private val Purple = Color(0xFF8057F5)
private val Pink = Color(0xFFFF5FA2)
private val Cyan = Color(0xFF35C9D0)
private val Canvas = Color(0xFFF6F4FF)
private val Ink = Color(0xFF24213D)

private data class EffectItem(val name: String, val emoji: String, val tint: Color)

private val effectItems = listOf(
    EffectItem("طبیعی", "✨", Color(0xFF8E91A8)),
    EffectItem("چشم فضایی", "👽", Color(0xFF6C63FF)),
    EffectItem("بینی غول‌آسا", "🤥", Color(0xFFFF8A65)),
    EffectItem("گونه بادکنکی", "🐹", Color(0xFFFF6B9D)),
    EffectItem("دهان عریض", "😮", Color(0xFFFFB347)),
    EffectItem("صورت دراز", "🦒", Color(0xFF45B7D1)),
    EffectItem("پیشانی غول‌آسا", "🤯", Color(0xFF9B72CF)),
    EffectItem("چشم‌ماهی", "🐡", Color(0xFF4ECDC4)),
    EffectItem("صورت فشرده", "🗜️", Color(0xFF7C9A4D)),
    EffectItem("عدسی محدب", "🔮", Color(0xFF9C7BFF)),
    EffectItem("شیشه موج‌دار", "🌊", Color(0xFF35B8D4)),
    EffectItem("تصویر دوتایی", "👀", Color(0xFFEC70C0)),
    EffectItem("ترکیب ته استکان", "🥃", Color(0xFFD69B51))
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GlassFunScreen() }
    }
}

@Composable
private fun GlassFunScreen() {
    val context = LocalContext.current
    var cameraGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var selectedEffect by remember { mutableStateOf(effectItems.first()) }
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    var originalPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var intensity by remember { mutableFloatStateOf(0.68f) }
    var processing by remember { mutableStateOf(false) }
    var faceStatus by remember { mutableStateOf("برای افکت دقیق‌تر، چهره را داخل کادر قرار بده") }
    var liveFaceGeometry by remember { mutableStateOf<FaceGeometry?>(null) }
    val faceDetector = remember(context) { FaceDetectionEngine(context) }
    DisposableEffect(faceDetector) { onDispose { faceDetector.close() } }
    var useFrontCamera by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { cameraGranted = it }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        originalPhoto = uri?.let { selected ->
            runCatching {
                context.contentResolver.openInputStream(selected)?.use { stream ->
                    android.graphics.BitmapFactory.decodeStream(stream)
                }
            }.getOrNull()
        }
        photo = originalPhoto
    }

        val applyGalleryEffect: (EffectItem) -> Unit = { item ->
            selectedEffect = item
            val source = originalPhoto
            if (source != null && !processing) {
                processing = true
                faceStatus = "در حال اعمال افکت..."
                faceDetector.detectLargestFace(
                    source,
                    onResult = { faceGeometry ->
                        scope.launch {
                            val rendered = withContext(Dispatchers.Default) {
                                GlassEffectRenderer.render(source, item.name, intensity, faceGeometry?.bounds, faceGeometry)
                            }
                            photo = rendered
                            faceStatus = if (faceGeometry != null) "افکت با تشخیص چهره اعمال شد ✓" else "افکت اعمال شد ✓"
                            processing = false
                        }
                    },
                    onError = {
                        scope.launch {
                            val rendered = withContext(Dispatchers.Default) {
                                GlassEffectRenderer.render(source, item.name, intensity)
                            }
                            photo = rendered
                            faceStatus = "افکت اعمال شد ✓"
                            processing = false
                        }
                    }
                )
            }
        }

    MaterialTheme(colorScheme = lightColorScheme(primary = Purple, secondary = Pink, background = Canvas, surface = Color.White, onSurface = Ink)) {
        Surface(Modifier.fillMaxSize(), color = Canvas) {
            if (originalPhoto != null) {
                GalleryEditor(
                    photo = photo ?: originalPhoto!!,
                    selectedEffect = selectedEffect,
                    intensity = intensity,
                    processing = processing,
                    faceStatus = faceStatus,
                    onEffectSelected = applyGalleryEffect,
                    onIntensityChange = { intensity = it },
                    onReset = { photo = originalPhoto },
                    onClose = { photo = null; originalPhoto = null; processing = false }
                )
            } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Header()
                PreviewPanel(photo, cameraGranted, { permissionLauncher.launch(Manifest.permission.CAMERA) }, { photo = null; originalPhoto = null }, useFrontCamera, { useFrontCamera = !useFrontCamera }, liveFaceGeometry != null, liveFaceGeometry, effectItems.indexOf(selectedEffect), intensity, { liveFaceGeometry = it }, { /* capture action is owned by the camera preview */ }, { bitmap -> originalPhoto = bitmap; photo = bitmap })
                Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionTile(Modifier.weight(1f), "دوربین زنده", "شروع بازی", Color(0xFF8057F5), "📸", { photo = null; originalPhoto = null; if (!cameraGranted) permissionLauncher.launch(Manifest.permission.CAMERA) })
                    ActionTile(Modifier.weight(1f), "انتخاب عکس", "از گالری", Pink, "🖼️", { galleryLauncher.launch("image/*") })
                    ActionTile(Modifier.weight(1f), "چرخش دوربین", "جلو / عقب", Cyan, "🔄", { useFrontCamera = !useFrontCamera })
                }

                SectionHeading("استودیو افکت‌ها", "یکی رو انتخاب کن و بخند! 😜", "🎨")
                Card(Modifier.fillMaxWidth().padding(horizontal = 18.dp), shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(3.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("افکت‌های خنده‌دار", fontWeight = FontWeight.ExtraBold, color = Ink, fontSize = 16.sp)
                            Surface(color = Color(0xFFF1EDFF), shape = CircleShape) {
                                Text("13 فیلتر", Modifier.padding(horizontal = 11.dp, vertical = 5.dp), color = Purple, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            effectItems.chunked(3).forEach { group ->
                                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                    group.forEach { item ->
                                        EffectSticker(item, selectedEffect.name == item.name, Modifier.weight(1f)) { selectedEffect = item }
                                    }
                                    repeat(3 - group.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }

                Card(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("🎛️", fontSize = 22.sp)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text("قدرت اعوجاج", color = Ink, fontWeight = FontWeight.Bold)
                                Text("شدت افکت رو تنظیم کن", color = Color.Gray, fontSize = 11.sp)
                            }
                            Surface(color = Color(0xFFFFEDF5), shape = RoundedCornerShape(12.dp)) {
                                Text("${(intensity * 100).toInt()}٪", Modifier.padding(horizontal = 12.dp, vertical = 7.dp), color = Pink, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        Slider(value = intensity, onValueChange = { intensity = it }, valueRange = 0f..1f, colors = SliderDefaults.colors(thumbColor = Pink, activeTrackColor = Purple, inactiveTrackColor = Color(0xFFE8E3F6)))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("ملایم 🫧", fontSize = 11.sp, color = Color.Gray)
                            Text("دیوانه‌وار 🤪", fontSize = 11.sp, color = Color.Gray)
                        }
                    }
                }

                Text("با دوستات بخند، عکس‌های عجیب بساز! 💜", Modifier.fillMaxWidth().padding(top = 4.dp), textAlign = TextAlign.Center, color = Color(0xFF89849D), fontSize = 11.sp)
            }
            }
        }
    }
}

@Composable
private fun GalleryEditor(
    photo: Bitmap,
    selectedEffect: EffectItem,
    intensity: Float,
    processing: Boolean,
    faceStatus: String,
    onEffectSelected: (EffectItem) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().background(Canvas).padding(top = 10.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onClose) { Text("‹ بازگشت", color = Purple, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.weight(1f))
            Text("استودیو افکت‌ها", color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onReset, enabled = !processing) { Text("بازنشانی", color = Pink, fontWeight = FontWeight.Bold) }
        }
        Box(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(24.dp)).background(Color(0xFF211C3D)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = photo.asImageBitmap(),
                contentDescription = "پیش‌نمایش عکس ویرایش‌شده",
                modifier = Modifier.fillMaxSize(),
                contentScale = androidx.compose.ui.layout.ContentScale.Fit
            )
            if (processing) {
                Surface(Modifier.align(Alignment.Center), color = Color.Black.copy(alpha = 0.62f), shape = RoundedCornerShape(18.dp)) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(9.dp))
                        Text("در حال اعمال افکت...", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Text(faceStatus, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp), color = Color(0xFF77718E), fontSize = 10.sp, textAlign = TextAlign.Center, maxLines = 1)
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 5.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("افکت‌ها", color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            Spacer(Modifier.weight(1f))
            Text("برای اعمال، لمس کن", color = Color.Gray, fontSize = 10.sp)
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            effectItems.forEach { item ->
                val selected = selectedEffect.name == item.name
                Card(
                    modifier = Modifier.width(76.dp).height(76.dp),
                    onClick = { if (!processing) onEffectSelected(item) },
                    enabled = !processing,
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = if (selected) item.tint.copy(alpha = 0.18f) else Color.White),
                    border = BorderStroke(if (selected) 1.8.dp else 1.dp, if (selected) item.tint else Color(0xFFECE8F3)),
                    elevation = CardDefaults.cardElevation(if (selected) 3.dp else 0.dp)
                ) {
                    Column(Modifier.fillMaxSize().padding(horizontal = 3.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text(item.emoji, fontSize = 22.sp)
                        Spacer(Modifier.height(2.dp))
                        Text(item.name, color = if (selected) item.tint else Ink, fontSize = 9.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2, lineHeight = 10.sp)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("شدت", color = Ink, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Slider(
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                value = intensity,
                onValueChange = onIntensityChange,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(thumbColor = Pink, activeTrackColor = Purple)
            )
            Text("${(intensity * 100).toInt()}٪", color = Pink, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun Header() {
    Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF30205D), Color(0xFF7548D8), Color(0xFFEF6BAE)))).padding(start = 22.dp, end = 22.dp, top = 26.dp, bottom = 24.dp)) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Color.White.copy(alpha = 0.17f), shape = RoundedCornerShape(14.dp)) { Text("🥃", Modifier.padding(10.dp), fontSize = 27.sp) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("GlassFun", color = Color.White, fontWeight = FontWeight.Black, fontSize = 29.sp)
                    Text("GLASS EFFECT PLAYGROUND", color = Color.White.copy(alpha = 0.76f), fontSize = 9.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                }
                Text("🤪", fontSize = 34.sp)
            }
            Spacer(Modifier.height(16.dp))
            Text("دنیای خنده‌های عجیب!", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
            Text("یه عکس بگیر، افکت بزن و شاهکار بساز 🎉", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
        }
        Text("✨", Modifier.align(Alignment.TopEnd).padding(top = 2.dp, end = 2.dp), fontSize = 17.sp)
    }
}

@Composable
private fun PreviewPanel(photo: Bitmap?, cameraGranted: Boolean, onRequestCamera: () -> Unit, onBackToCamera: () -> Unit, useFrontCamera: Boolean, onToggleCamera: () -> Unit, liveFaceDetected: Boolean, faceGeometry: FaceGeometry?, effectCode: Int, intensity: Float, onFaceGeometry: (FaceGeometry?) -> Unit, onCapture: () -> Unit, onPhotoCaptured: (Bitmap) -> Unit) {
    var captureAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("🎬", fontSize = 19.sp)
            Spacer(Modifier.width(7.dp))
            Text("پنجره جادویی", color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            Spacer(Modifier.weight(1f))
            Surface(color = Color(0xFFE6FBF7), shape = RoundedCornerShape(20.dp)) {
                Text("● آماده بازی", Modifier.padding(horizontal = 10.dp, vertical = 5.dp), color = Color(0xFF169D83), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(270.dp).clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(Color(0xFF211C3D), Color(0xFF41326D), Color(0xFF25243C)))), contentAlignment = Alignment.Center) {
            if (photo != null) {
                Image(photo.asImageBitmap(), contentDescription = "عکس انتخاب‌شده", modifier = Modifier.fillMaxSize())
            } else if (cameraGranted) {
                CameraPreview(Modifier.fillMaxSize(), useFrontCamera, faceGeometry, effectCode, intensity, onFaceGeometry, onPhotoCaptured) { action -> captureAction = action }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📷", fontSize = 46.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("دوربین منتظر توئه!", color = Color.White, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = onRequestCamera, colors = ButtonDefaults.buttonColors(containerColor = Pink)) { Text("فعال‌سازی دوربین") }
                }
            }
            if (photo != null) {
                Surface(Modifier.align(Alignment.TopEnd).padding(10.dp), color = Color.Black.copy(alpha = 0.48f), shape = RoundedCornerShape(20.dp)) {
                    TextButton(onClick = onBackToCamera) { Text("✕ بستن عکس", color = Color.White, fontSize = 11.sp) }
                }
            } else if (cameraGranted) {
                Surface(
                    Modifier.align(Alignment.TopEnd).padding(10.dp),
                    color = Color.Black.copy(alpha = 0.62f),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    TextButton(onClick = onToggleCamera) {
                        Text(if (useFrontCamera) "🔄 دوربین عقب" else "🔄 دوربین جلو", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Surface(
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
                    color = Color.Black.copy(alpha = 0.58f),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Text(
                        if (liveFaceDetected) "✓ چهره شناسایی شد" else "در حال شناسایی چهره...",
                        Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (photo == null && cameraGranted) {
                Surface(Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp), color = Pink, shape = RoundedCornerShape(22.dp), shadowElevation = 5.dp) {
                    TextButton(onClick = { captureAction?.invoke() }, contentPadding = PaddingValues(horizontal = 22.dp, vertical = 5.dp)) {
                        Text("📸  عکس‌برداری", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }
                }
            }
            Text("🥳", Modifier.align(Alignment.BottomStart).padding(12.dp), fontSize = 27.sp)
            Text("✨", Modifier.align(Alignment.TopStart).padding(12.dp), fontSize = 24.sp)
        }
    }
}

@Composable
private fun ActionTile(modifier: Modifier, title: String, subtitle: String, color: Color, emoji: String, onClick: () -> Unit) {
    Card(modifier = modifier.height(112.dp), onClick = onClick, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = color), elevation = CardDefaults.cardElevation(4.dp)) {
        Column(Modifier.fillMaxSize().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(emoji, fontSize = 24.sp)
            Spacer(Modifier.height(4.dp))
            Text(title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, textAlign = TextAlign.Center)
            Text(subtitle, color = Color.White.copy(alpha = 0.8f), fontSize = 9.sp)
        }
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String, emoji: String) {
    Row(Modifier.fillMaxWidth().padding(start = 21.dp, end = 21.dp, top = 8.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(emoji, fontSize = 25.sp)
        Spacer(Modifier.width(9.dp))
        Column {
            Text(title, color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            Text(subtitle, color = Color.Gray, fontSize = 11.sp)
        }
    }
}

@Composable
private fun EffectSticker(item: EffectItem, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val bg = if (selected) item.tint.copy(alpha = 0.16f) else Color(0xFFF8F7FC)
    Card(modifier = modifier.height(94.dp), onClick = onClick, shape = RoundedCornerShape(17.dp), colors = CardDefaults.cardColors(containerColor = bg), border = if (selected) BorderStroke(1.8.dp, item.tint) else BorderStroke(1.dp, Color(0xFFF0EDF6)), elevation = CardDefaults.cardElevation(if (selected) 3.dp else 0.dp)) {
        Column(Modifier.fillMaxSize().padding(horizontal = 3.dp, vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(item.emoji, fontSize = 25.sp)
            Spacer(Modifier.height(3.dp))
            Text(item.name, color = if (selected) item.tint else Ink, fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2, lineHeight = 12.sp)
            if (selected) Text("انتخاب شد ✓", color = item.tint, fontSize = 8.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CameraPreview(
    modifier: Modifier = Modifier,
    useFrontCamera: Boolean = true,
    faceGeometry: FaceGeometry?,
    effectCode: Int,
    intensity: Float,
    onFaceGeometry: (FaceGeometry?) -> Unit,
    onPhotoCaptured: (Bitmap) -> Unit,
    onCaptureActionReady: ((() -> Unit)?) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val cameraView = remember(context) { GlassCameraView(context) }

    AndroidView(modifier = modifier, factory = { cameraView })
    LaunchedEffect(cameraView, effectCode, intensity, faceGeometry) {
        val focus = faceGeometry?.toGpuFocus(effectItems.getOrNull(effectCode)?.name.orEmpty())
        cameraView.updateEffect(effectCode, intensity, focus?.centerX ?: 0.5f, focus?.centerY ?: 0.5f, focus?.radius ?: 0.32f)
    }

    DisposableEffect(cameraView, lifecycleOwner, useFrontCamera) {
        val executor = Executors.newSingleThreadExecutor()
        val analyzer = LiveFaceAnalyzer(onFaceGeometry)
        cameraView.setPreviewTransformListener { matrix, width, height ->
            analyzer.updatePreviewTransform(matrix, width, height)
        }
        val future = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        var analysisUseCase: ImageAnalysis? = null
        var disposed = false

        future.addListener({
            if (!disposed) {
                runCatching {
                    val cameraProvider = future.get()
                    val targetRotation = cameraView.display?.rotation ?: android.view.Surface.ROTATION_0
                    val preview = Preview.Builder().setTargetRotation(targetRotation).build().also {
                        it.setSurfaceProvider(executor) { request ->
                            cameraView.provideSurface(request, executor)
                        }
                    }
                    val analysis = ImageAnalysis.Builder()
                        .setTargetRotation(targetRotation)
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setTargetResolution(android.util.Size(480, 360))
                        .build()
                        .also { it.setAnalyzer(executor, analyzer) }
                    val stillCapture = ImageCapture.Builder().setTargetRotation(targetRotation).build()
                    onCaptureActionReady {
                        val outputFile = File.createTempFile("glassfun_capture_", ".jpg", context.cacheDir)
                        val output = ImageCapture.OutputFileOptions.Builder(outputFile).build()
                        stillCapture.takePicture(output, ContextCompat.getMainExecutor(context), object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(results: ImageCapture.OutputFileResults) {
                                val bitmap = android.graphics.BitmapFactory.decodeFile(outputFile.absolutePath)
                                outputFile.delete()
                                if (bitmap != null) onPhotoCaptured(bitmap)
                            }
                            override fun onError(exception: ImageCaptureException) { outputFile.delete() }
                        })
                    }
                    val selector = if (useFrontCamera) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                    cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, analysis, stillCapture)
                    provider = cameraProvider
                    analysisUseCase = analysis
                }.onFailure { onFaceGeometry(null) }
            }
        }, ContextCompat.getMainExecutor(context))

        cameraView.onResume()

        onDispose {
            disposed = true
            analysisUseCase?.clearAnalyzer()
            onCaptureActionReady(null)
            provider?.unbindAll()
            cameraView.setPreviewTransformListener(null)
            cameraView.releaseCameraSurface()
            cameraView.onPause()
            analyzer.close()
            executor.shutdown()
            onFaceGeometry(null)
        }
    }
}
