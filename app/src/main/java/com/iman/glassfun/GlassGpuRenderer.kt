package com.iman.glassfun

import android.graphics.SurfaceTexture
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.max
import kotlin.math.min

/**
 * OpenGL ES 2.0 external-camera-texture renderer.
 *
 * CameraX can provide frames to [cameraSurfaceTexture] once the GL surface is ready.
 * All GL calls stay on the GLSurfaceView render thread.
 */
class GlassGpuRenderer(
    private val onCameraSurfaceReady: (SurfaceTexture) -> Unit,
    private val onFrameAvailable: () -> Unit
) : GLSurfaceView.Renderer {

    companion object {
        private const val VERTEX_SHADER = """
            precision mediump float;
            precision mediump int;
            attribute vec4 aPosition;
            attribute vec2 aTexCoord;
            uniform mat4 uTextureMatrix;
            uniform vec4 uCropRect;
            uniform float uMirrorX;
            uniform int uRotation;
            varying vec2 vTexCoord;
            vec2 orientUv(vec2 localUv) {
                vec2 p = localUv;
                if (uRotation == 90) p = vec2(localUv.y, 1.0 - localUv.x);
                else if (uRotation == 180) p = vec2(1.0 - localUv.x, 1.0 - localUv.y);
                else if (uRotation == 270) p = vec2(1.0 - localUv.y, localUv.x);
                p.x = mix(p.x, 1.0 - p.x, uMirrorX);
                return p;
            }
            void main() {
                gl_Position = aPosition;
                vec2 oriented = orientUv(aTexCoord);
                vec2 cropped = uCropRect.xy + oriented * uCropRect.zw;
                vTexCoord = (uTextureMatrix * vec4(cropped, 0.0, 1.0)).xy;
            }
        """

        private const val FRAGMENT_SHADER = """
            #extension GL_OES_EGL_image_external : require
            precision mediump float;
            precision mediump int;
            uniform samplerExternalOES uCameraTexture;
            uniform mat4 uTextureMatrix;
            uniform vec4 uCropRect;
            uniform float uMirrorX;
            uniform int uRotation;
            uniform vec2 uFaceCenter;
            uniform float uRadius;
            uniform float uIntensity;
            uniform int uEffect;
            varying vec2 vTexCoord;

            vec2 orientUv(vec2 localUv) {
                vec2 p = localUv;
                if (uRotation == 90) p = vec2(localUv.y, 1.0 - localUv.x);
                else if (uRotation == 180) p = vec2(1.0 - localUv.x, 1.0 - localUv.y);
                else if (uRotation == 270) p = vec2(1.0 - localUv.y, localUv.x);
                p.x = mix(p.x, 1.0 - p.x, uMirrorX);
                return p;
            }
            void main() {
                vec2 uv = vTexCoord;
                vec2 localCenter = (uFaceCenter - uCropRect.xy) / max(uCropRect.zw, vec2(0.001));
                vec2 orientedCenter = orientUv(localCenter);
                vec2 bufferCenter = uCropRect.xy + orientedCenter * uCropRect.zw;
                vec2 faceCenter = (uTextureMatrix * vec4(bufferCenter, 0.0, 1.0)).xy;
                vec2 delta = uv - faceCenter;
                float distanceFromFace = length(delta);
                float influence = max(0.0, 1.0 - distanceFromFace / max(uRadius, 0.001));
                influence = influence * influence * uIntensity * 1.5;

                vec2 warped = uv;
                vec2 delta = uv - faceCenter;

                if (uEffect == 1 || uEffect == 2 || uEffect == 3 || uEffect == 7 || uEffect == 9) {
                    float strength = 0.0;
                    if (uEffect == 1) strength = 0.58;
                    else if (uEffect == 2 || uEffect == 9) strength = 0.62;
                    else if (uEffect == 3) strength = 0.48;
                    else if (uEffect == 7) strength = 0.72;
                    float scale = 1.0 - strength * influence;
                    warped = faceCenter + delta * scale;
                }

                // Wide mouth: enlarge horizontally around the detected lip center.
                if (uEffect == 4) {
                    warped.x = faceCenter.x + delta.x * (1.0 - 0.78 * influence);
                    warped.y = faceCenter.y + delta.y * (1.0 - 0.12 * influence);
                }

                // Long face and compressed face are opposite vertical deformations.
                if (uEffect == 5) warped.y = faceCenter.y + delta.y * (1.0 - 0.48 * influence);
                if (uEffect == 8) warped.y = faceCenter.y + delta.y * (1.0 + 0.52 * influence);

                // Oversized forehead expands the upper-face region around its own focus point.
                if (uEffect == 6) {
                    warped.x = faceCenter.x + delta.x * (1.0 - 0.62 * influence);
                    warped.y = faceCenter.y + delta.y * (1.0 - 0.42 * influence);
                }

                if (uEffect == 10 || uEffect == 12) {
                    float wave = sin(uv.y * 34.0 + uv.x * 12.0) * 0.030 * influence;
                    warped.x += wave;
                    warped.y += cos(uv.x * 28.0) * 0.016 * influence;
                }

                warped = clamp(warped, vec2(0.002), vec2(0.998));
                if (uEffect == 11) {
                    vec4 baseImage = texture2D(uCameraTexture, uv);
                    vec2 ghostUv = clamp(uv - vec2(0.035 * uIntensity, 0.0), vec2(0.002), vec2(0.998));
                    vec4 ghostImage = texture2D(uCameraTexture, ghostUv);
                    gl_FragColor = mix(baseImage, ghostImage, 0.48);
                } else {
                    gl_FragColor = texture2D(uCameraTexture, warped);
                }
            }
        """

        private val POSITIONS = floatArrayOf(
            -1f, -1f,  1f, -1f,
            -1f,  1f,  1f,  1f
        )
        private val TEX_COORDS = floatArrayOf(
            0f, 1f,  1f, 1f,
            0f, 0f,  1f, 0f
        )
    }

    @Volatile private var effectCode = 0
    @Volatile private var intensity = 0.68f
    @Volatile private var faceX = 0.5f
    @Volatile private var faceY = 0.5f
    @Volatile private var faceRadius = 0.32f
    @Volatile private var cropLeft = 0f
    @Volatile private var cropTop = 0f
    @Volatile private var cropWidth = 1f
    @Volatile private var cropHeight = 1f
    @Volatile private var mirrorX = false
    @Volatile private var rotationDegrees = 0

    private var program = 0
    private var cameraTextureId = 0
    private var cameraSurfaceTexture: SurfaceTexture? = null
    @Volatile private var frameAvailable = false
    private val textureMatrix = FloatArray(16)
    private val positions: FloatBuffer = createBuffer(POSITIONS)
    private val texCoords: FloatBuffer = createBuffer(TEX_COORDS)

    fun updateEffect(code: Int, amount: Float, centerX: Float, centerY: Float, radius: Float) {
        effectCode = code.coerceIn(0, 12)
        intensity = amount.coerceIn(0f, 1f)
        faceX = centerX.coerceIn(0f, 1f)
        faceY = centerY.coerceIn(0f, 1f)
        faceRadius = radius.coerceIn(0.05f, 0.8f)
    }

    fun updateCameraTransform(left: Float, top: Float, width: Float, height: Float, mirrored: Boolean, rotation: Int) {
        cropLeft = left.coerceIn(0f, 1f)
        cropTop = top.coerceIn(0f, 1f)
        rotationDegrees = ((rotation % 360 + 360) % 360 / 90) * 90
        cropWidth = width.coerceIn(0.001f, 1f - cropLeft)
        cropHeight = height.coerceIn(0.001f, 1f - cropTop)
        mirrorX = mirrored
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        program = createProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        cameraTextureId = createExternalTexture()
        cameraSurfaceTexture = SurfaceTexture(cameraTextureId).apply {
            setOnFrameAvailableListener {
                frameAvailable = true
                onFrameAvailable()
            }
        }
        onCameraSurfaceReady(cameraSurfaceTexture!!)
        GLES20.glClearColor(0f, 0f, 0f, 1f)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        val surfaceTexture = cameraSurfaceTexture ?: return
        if (frameAvailable) {
            surfaceTexture.updateTexImage()
            surfaceTexture.getTransformMatrix(textureMatrix)
            frameAvailable = false
        }

        GLES20.glUseProgram(program)
        val positionHandle = GLES20.glGetAttribLocation(program, "aPosition")
        val texCoordHandle = GLES20.glGetAttribLocation(program, "aTexCoord")
        positions.position(0)
        texCoords.position(0)
        GLES20.glEnableVertexAttribArray(positionHandle)
        GLES20.glVertexAttribPointer(positionHandle, 2, GLES20.GL_FLOAT, false, 0, positions)
        GLES20.glEnableVertexAttribArray(texCoordHandle)
        GLES20.glVertexAttribPointer(texCoordHandle, 2, GLES20.GL_FLOAT, false, 0, texCoords)

        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(program, "uTextureMatrix"), 1, false, textureMatrix, 0)
        GLES20.glUniform4f(GLES20.glGetUniformLocation(program, "uCropRect"), cropLeft, cropTop, cropWidth, cropHeight)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "uMirrorX"), if (mirrorX) 1f else 0f)
        GLES20.glUniform1i(GLES20.glGetUniformLocation(program, "uRotation"), rotationDegrees)
        GLES20.glUniform1i(GLES20.glGetUniformLocation(program, "uCameraTexture"), 0)
        GLES20.glUniform2f(GLES20.glGetUniformLocation(program, "uFaceCenter"), faceX, faceY)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "uRadius"), faceRadius)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "uIntensity"), intensity)
        GLES20.glUniform1i(GLES20.glGetUniformLocation(program, "uEffect"), effectCode)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, cameraTextureId)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(positionHandle)
        GLES20.glDisableVertexAttribArray(texCoordHandle)
    }

    fun release() {
        cameraSurfaceTexture?.setOnFrameAvailableListener(null)
        cameraSurfaceTexture?.release()
        cameraSurfaceTexture = null
    }

    private fun createExternalTexture(): Int {
        val textures = IntArray(1)
        GLES20.glGenTextures(1, textures, 0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textures[0])
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        return textures[0]
    }

    private fun createProgram(vertexSource: String, fragmentSource: String): Int {
        val vertex = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource)
        val fragment = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
        val linked = GLES20.glCreateProgram()
        GLES20.glAttachShader(linked, vertex)
        GLES20.glAttachShader(linked, fragment)
        GLES20.glLinkProgram(linked)
        val status = IntArray(1)
        GLES20.glGetProgramiv(linked, GLES20.GL_LINK_STATUS, status, 0)
        check(status[0] == GLES20.GL_TRUE) { "OpenGL program link failed: " + GLES20.glGetProgramInfoLog(linked) }
        GLES20.glDeleteShader(vertex)
        GLES20.glDeleteShader(fragment)
        return linked
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        check(status[0] == GLES20.GL_TRUE) { "OpenGL shader compile failed: " + GLES20.glGetShaderInfoLog(shader) }
        return shader
    }

    private fun createBuffer(values: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(values.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(values)
            position(0)
        }
}
