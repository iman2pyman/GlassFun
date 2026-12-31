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
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat

private val Ink = Color(0xFF172033)
private val Accent = Color(0xFF7C5CFC)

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
    var selectedEffect by remember { mutableStateOf("طبیعی") }
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    var originalPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var intensity by remember { mutableFloatStateOf(0.65f) }
    var processing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val effects = listOf("طبیعی", "چشم فضایی", "بینی غول‌آسا", "گونه بادکنکی", "دهان عریض", "صورت دراز", "پیشانی غول‌آسا", "چشم‌ماهی", "صورت فشرده", "عدسی محدب", "شیشه موج‌دار", "تصویر دوتایی", "ترکیب ته استکان")
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { cameraGranted = it }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        originalPhoto = uri?.let { runCatching {
            context.contentResolver.openInputStream(it)?.use { stream ->
                android.graphics.BitmapFactory.decodeStream(stream)
            }
        }.getOrNull() }
        photo = originalPhoto
    }

    MaterialTheme {
        Surface(Modifier.fillMaxSize(), color = Color(0xFFF4F6FB)) {
            Column(Modifier.fillMaxSize().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("GlassFun", fontSize = 30.sp, color = Ink)
                Text("دنیای افکت‌های بامزه و عجیب", color = Color.Gray)
                Spacer(Modifier.height(16.dp))
                Box(
                    Modifier.fillMaxWidth().weight(1f).background(Color(0xFF20283A), RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (photo != null) {
                        Image(photo!!.asImageBitmap(), contentDescription = "تصویر انتخاب‌شده", modifier = Modifier.fillMaxSize())
                    } else if (cameraGranted) {
                        CameraPreview(Modifier.fillMaxSize())
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("برای شروع، دسترسی دوربین را فعال کن", color = Color.White)
                            Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                                Text("فعال‌سازی دوربین")
                            }
                        }
                    }
                    if (photo != null) {
                        TextButton(
                            onClick = { photo = null; originalPhoto = null },
                            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                        ) { Text("بازگشت به دوربین", color = Color.White) }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("انتخاب افکت", color = Ink, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    effects.forEach { effect ->
                        FilterChip(
                            selected = selectedEffect == effect,
                            onClick = { selectedEffect = effect },
                            label = { Text(effect) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("شدت افکت", color = Ink, fontSize = 13.sp)
                    Slider(
                        value = intensity,
                        onValueChange = { intensity = it },
                        valueRange = 0f..1f,
                        modifier = Modifier.weight(1f)
                    )
                    Text("${(intensity * 100).toInt()}٪", color = Ink, fontSize = 12.sp)
                }
                Button(
                    enabled = originalPhoto != null && !processing,
                    onClick = {
                        val source = originalPhoto ?: return@Button
                        processing = true
                        scope.launch {
                            val rendered = withContext(Dispatchers.Default) {
                                GlassEffectRenderer.render(source, selectedEffect, intensity)
                            }
                            photo = rendered
                            processing = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent)
                ) {
                    Text(if (processing) "در حال پردازش..." else "اعمال افکت روی عکس")
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { galleryLauncher.launch("image/*") },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Accent)
                    ) { Text("انتخاب از گالری") }
                    OutlinedButton(
                        onClick = { photo = null; originalPhoto = null; if (!cameraGranted) permissionLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier.weight(1f)
                    ) { Text("دوربین زنده") }
                }
                Spacer(Modifier.height(8.dp))
                Text("افکت انتخاب‌شده: $selectedEffect", color = Color.Gray, fontSize = 13.sp)
                Text("پردازش افکت فعلاً برای عکس انتخاب‌شده فعال است؛ پردازش زنده دوربین در مرحله بعد اضافه می‌شود.", color = Color.Gray, fontSize = 11.sp)
                Text("نسخه آزمایشی 0.1.0", color = Color.Gray, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun CameraPreview(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    AndroidView(
        modifier = modifier,
        factory = { viewContext ->
            PreviewView(viewContext).also { previewView ->
                val cameraProviderFuture = ProcessCameraProvider.getInstance(viewContext)
                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                    try {
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_FRONT_CAMERA, preview)
                    } catch (_: Exception) {
                        runCatching { cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview) }
                    }
                }, ContextCompat.getMainExecutor(viewContext))
            }
        }
    )
}
