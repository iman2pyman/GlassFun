package com.iman.glassfun

import android.content.Context
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.view.Surface
import androidx.camera.core.SurfaceRequest
import android.opengl.GLSurfaceView
import java.util.concurrent.Executor

/** GLSurfaceView host that bridges CameraX frames into the OpenGL ES renderer. */
class GlassCameraView(context: Context) : GLSurfaceView(context) {
    private val pendingRequests = mutableListOf<Pair<SurfaceRequest, Executor>>()
    private var cameraTexture: SurfaceTexture? = null
    @Volatile private var previewTransformListener: ((Matrix, Int, Int) -> Unit)? = null
    private val gpuRenderer = GlassGpuRenderer(::onCameraTextureReady) { requestRender() }

    init {
        setEGLContextClientVersion(2)
        preserveEGLContextOnPause = true
        setRenderer(gpuRenderer)
        renderMode = RENDERMODE_WHEN_DIRTY
    }

    @Synchronized
    private fun onCameraTextureReady(texture: SurfaceTexture) {
        cameraTexture = texture
        val waiting = pendingRequests.toList()
        pendingRequests.clear()
        waiting.forEach { (request, executor) -> provideSurfaceNow(request, executor, texture) }
    }

    @Synchronized
    fun provideSurface(request: SurfaceRequest, executor: Executor) {
        val texture = cameraTexture
        if (texture == null) {
            pendingRequests.add(request to executor)
        } else {
            provideSurfaceNow(request, executor, texture)
        }
    }

    fun setPreviewTransformListener(listener: ((Matrix, Int, Int) -> Unit)?) {
        previewTransformListener = listener
    }

    private fun provideSurfaceNow(request: SurfaceRequest, executor: Executor, texture: SurfaceTexture) {
        texture.setDefaultBufferSize(request.resolution.width, request.resolution.height)
        request.setTransformationInfoListener(executor) { info ->
            val resolution = request.resolution
            val crop = info.cropRect
            previewTransformListener?.invoke(Matrix(info.sensorToBufferTransform), resolution.width, resolution.height)
            gpuRenderer.updateCameraTransform(
                left = crop.left.toFloat() / resolution.width,
                top = 1f - crop.bottom.toFloat() / resolution.height,
                width = crop.width().toFloat() / resolution.width,
                height = crop.height().toFloat() / resolution.height,
                mirrored = info.isMirroring,
                rotation = if (info.hasCameraTransform()) 0 else info.rotationDegrees
            )
            requestRender()
        }
        val surface = Surface(texture)
        request.provideSurface(surface, executor) { result -> surface.release() }
    }

    fun updateEffect(code: Int, intensity: Float, centerX: Float = 0.5f, centerY: Float = 0.5f, radius: Float = 0.32f) {
        gpuRenderer.updateEffect(code, intensity, centerX, centerY, radius)
        requestRender()
    }

    @Synchronized
    fun releaseCameraSurface() {
        pendingRequests.forEach { (request, _) -> request.willNotProvideSurface() }
        pendingRequests.clear()
        cameraTexture = null
        queueEvent { gpuRenderer.release() }
    }
}
