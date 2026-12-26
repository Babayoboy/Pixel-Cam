package dev.joshi.pixelcam.utils

import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.view.Surface
import androidx.camera.core.CameraEffect
import androidx.camera.core.SurfaceOutput
import androidx.camera.core.SurfaceProcessor
import androidx.camera.core.SurfaceRequest
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicBoolean

/**
 * GPU-accelerated CameraX [SurfaceProcessor] that applies retro Matrix green
 * palette mapping, nearest-neighbor pixelation, and subtle LCD grid lines
 * directly to both the live PREVIEW and recorded VIDEO_CAPTURE MP4 streams.
 */
class RetroSurfaceProcessor(
    @Volatile var applyMatrixPalette: Boolean = true,
    @Volatile var pixelColumns: Float = 140f,
    @Volatile var greenTintStrength: Float = 1.0f
) : SurfaceProcessor {

    private val glThread = HandlerThread("RetroGLThread").apply { start() }
    val glHandler = Handler(glThread.looper)
    val glExecutor = Executor { runnable -> glHandler.post(runnable) }

    private val isReleased = AtomicBoolean(false)
    private var inputSurfaceCount = 0

    private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
    private var eglConfig: EGLConfig? = null
    private var tempEglSurface: EGLSurface = EGL14.EGL_NO_SURFACE

    private var programId = 0
    private var externalTextureId = -1

    private var aPositionLoc = -1
    private var aTexCoordLoc = -1
    private var uTexMatrixLoc = -1
    private var uApplyMatrixLoc = -1
    private var uPixelColsLoc = -1
    private var uAspectLoc = -1
    private var uTintLoc = -1

    private val outputSurfaces = mutableMapOf<SurfaceOutput, OutputSurfaceHolder>()
    private val texMatrix = FloatArray(16)
    private val transformedMatrix = FloatArray(16)

    private var inputWidth = 1080
    private var inputHeight = 1440

    private val vertexBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(QUAD_COORDS.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(QUAD_COORDS)
            position(0)
        }

    private val texCoordBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(QUAD_TEX_COORDS.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(QUAD_TEX_COORDS)
            position(0)
        }

    private data class OutputSurfaceHolder(
        val eglSurface: EGLSurface,
        val width: Int,
        val height: Int
    )

    init {
        glHandler.post { initEgl() }
    }

    override fun onInputSurface(request: SurfaceRequest) {
        if (isReleased.get()) {
            request.willNotProvideSurface()
            return
        }
        glHandler.post {
            if (isReleased.get()) {
                request.willNotProvideSurface()
                return@post
            }
            if (eglDisplay == EGL14.EGL_NO_DISPLAY) {
                initEgl()
            }

            inputWidth = request.resolution.width.coerceAtLeast(1)
            inputHeight = request.resolution.height.coerceAtLeast(1)

            val surfaceTexture = SurfaceTexture(externalTextureId)
            surfaceTexture.setDefaultBufferSize(inputWidth, inputHeight)
            val inputSurface = Surface(surfaceTexture)
            inputSurfaceCount++

            surfaceTexture.setOnFrameAvailableListener({ st ->
                if (isReleased.get()) return@setOnFrameAvailableListener
                renderFrame(st)
            }, glHandler)

            request.provideSurface(inputSurface, glExecutor) {
                surfaceTexture.setOnFrameAvailableListener(null)
                surfaceTexture.release()
                inputSurface.release()
                inputSurfaceCount--
                checkReleaseComplete()
            }
        }
    }

    override fun onOutputSurface(surfaceOutput: SurfaceOutput) {
        if (isReleased.get()) {
            surfaceOutput.close()
            return
        }
        glHandler.post {
            if (isReleased.get()) {
                surfaceOutput.close()
                return@post
            }
            if (eglDisplay == EGL14.EGL_NO_DISPLAY) {
                initEgl()
            }

            val surface = surfaceOutput.getSurface(glExecutor) {
                removeOutputSurface(surfaceOutput)
            }

            try {
                val eglSurface = createWindowSurface(surface)
                outputSurfaces[surfaceOutput] = OutputSurfaceHolder(
                    eglSurface = eglSurface,
                    width = surfaceOutput.size.width.coerceAtLeast(1),
                    height = surfaceOutput.size.height.coerceAtLeast(1)
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed to create EGLSurface for output", e)
                surfaceOutput.close()
            }
        }
    }

    private fun removeOutputSurface(surfaceOutput: SurfaceOutput) {
        val holder = outputSurfaces.remove(surfaceOutput)
        holder?.let {
            if (it.eglSurface != EGL14.EGL_NO_SURFACE && eglDisplay != EGL14.EGL_NO_DISPLAY) {
                EGL14.eglDestroySurface(eglDisplay, it.eglSurface)
            }
        }
        surfaceOutput.close()
        checkReleaseComplete()
    }

    fun release() {
        if (isReleased.getAndSet(true)) return
        glHandler.post {
            val copy = outputSurfaces.keys.toList()
            copy.forEach { removeOutputSurface(it) }
            checkReleaseComplete()
        }
    }

    private fun checkReleaseComplete() {
        if (isReleased.get() && inputSurfaceCount <= 0 && outputSurfaces.isEmpty()) {
            releaseEgl()
            glThread.quitSafely()
        }
    }

    private fun initEgl() {
        if (eglDisplay != EGL14.EGL_NO_DISPLAY) return

        eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        val version = IntArray(2)
        EGL14.eglInitialize(eglDisplay, version, 0, version, 1)

        val configAttribs = intArrayOf(
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL_RECORDABLE_ANDROID, 1,
            EGL14.EGL_NONE
        )

        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfigs = IntArray(1)
        EGL14.eglChooseConfig(eglDisplay, configAttribs, 0, configs, 0, 1, numConfigs, 0)
        eglConfig = configs[0]

        val contextAttribs = intArrayOf(
            EGL14.EGL_CONTEXT_CLIENT_VERSION, 2,
            EGL14.EGL_NONE
        )
        eglContext = EGL14.eglCreateContext(eglDisplay, eglConfig, EGL14.EGL_NO_CONTEXT, contextAttribs, 0)

        val pbufferAttribs = intArrayOf(
            EGL14.EGL_WIDTH, 1,
            EGL14.EGL_HEIGHT, 1,
            EGL14.EGL_NONE
        )
        tempEglSurface = EGL14.eglCreatePbufferSurface(eglDisplay, eglConfig, pbufferAttribs, 0)
        EGL14.eglMakeCurrent(eglDisplay, tempEglSurface, tempEglSurface, eglContext)

        // Create external OES texture
        val textures = IntArray(1)
        GLES20.glGenTextures(1, textures, 0)
        externalTextureId = textures[0]
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, externalTextureId)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

        // Compile shaders
        val vertexShader = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fragmentShader = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        programId = GLES20.glCreateProgram()
        GLES20.glAttachShader(programId, vertexShader)
        GLES20.glAttachShader(programId, fragmentShader)
        GLES20.glLinkProgram(programId)
        GLES20.glDeleteShader(vertexShader)
        GLES20.glDeleteShader(fragmentShader)

        aPositionLoc = GLES20.glGetAttribLocation(programId, "aPosition")
        aTexCoordLoc = GLES20.glGetAttribLocation(programId, "aTexCoord")
        uTexMatrixLoc = GLES20.glGetUniformLocation(programId, "uTexMatrix")
        uApplyMatrixLoc = GLES20.glGetUniformLocation(programId, "uApplyMatrix")
        uPixelColsLoc = GLES20.glGetUniformLocation(programId, "uPixelCols")
        uAspectLoc = GLES20.glGetUniformLocation(programId, "uAspect")
        uTintLoc = GLES20.glGetUniformLocation(programId, "uTint")
    }

    private fun createWindowSurface(surface: Surface): EGLSurface {
        val surfaceAttribs = intArrayOf(EGL14.EGL_NONE)
        return EGL14.eglCreateWindowSurface(eglDisplay, eglConfig, surface, surfaceAttribs, 0)
    }

    private fun renderFrame(surfaceTexture: SurfaceTexture) {
        try {
            if (tempEglSurface != EGL14.EGL_NO_SURFACE) {
                EGL14.eglMakeCurrent(eglDisplay, tempEglSurface, tempEglSurface, eglContext)
            }
            surfaceTexture.updateTexImage()
            surfaceTexture.getTransformMatrix(texMatrix)
        } catch (e: Exception) {
            Log.e(TAG, "Error updating tex image", e)
            return
        }

        val timestampNs = surfaceTexture.timestamp

        val snapshot = outputSurfaces.entries.toList()
        for ((surfaceOutput, holder) in snapshot) {
            try {
                if (!EGL14.eglMakeCurrent(eglDisplay, holder.eglSurface, holder.eglSurface, eglContext)) {
                    continue
                }

                surfaceOutput.updateTransformMatrix(transformedMatrix, texMatrix)

                GLES20.glViewport(0, 0, holder.width, holder.height)
                GLES20.glClearColor(0f, 0f, 0f, 1f)
                GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

                GLES20.glUseProgram(programId)

                GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
                GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, externalTextureId)

                GLES20.glUniformMatrix4fv(uTexMatrixLoc, 1, false, transformedMatrix, 0)
                GLES20.glUniform1f(uApplyMatrixLoc, if (applyMatrixPalette) 1f else 0f)
                GLES20.glUniform1f(uPixelColsLoc, if (pixelColumns > 0f) pixelColumns.coerceAtLeast(16f) else 0f)
                val aspect = holder.height.toFloat() / holder.width.coerceAtLeast(1).toFloat()
                GLES20.glUniform1f(uAspectLoc, aspect)
                GLES20.glUniform1f(uTintLoc, greenTintStrength.coerceIn(0f, 1f))

                GLES20.glEnableVertexAttribArray(aPositionLoc)
                GLES20.glVertexAttribPointer(aPositionLoc, 2, GLES20.GL_FLOAT, false, 0, vertexBuffer)

                GLES20.glEnableVertexAttribArray(aTexCoordLoc)
                GLES20.glVertexAttribPointer(aTexCoordLoc, 2, GLES20.GL_FLOAT, false, 0, texCoordBuffer)

                GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

                GLES20.glDisableVertexAttribArray(aPositionLoc)
                GLES20.glDisableVertexAttribArray(aTexCoordLoc)

                EGLExt.eglPresentationTimeANDROID(eglDisplay, holder.eglSurface, timestampNs)
                EGL14.eglSwapBuffers(eglDisplay, holder.eglSurface)
            } catch (e: Exception) {
                Log.e(TAG, "Failed rendering output frame", e)
            }
        }
    }

    private fun releaseEgl() {
        if (programId != 0) {
            GLES20.glDeleteProgram(programId)
            programId = 0
        }
        if (externalTextureId != -1) {
            GLES20.glDeleteTextures(1, intArrayOf(externalTextureId), 0)
            externalTextureId = -1
        }
        if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
            EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            if (tempEglSurface != EGL14.EGL_NO_SURFACE) {
                EGL14.eglDestroySurface(eglDisplay, tempEglSurface)
                tempEglSurface = EGL14.EGL_NO_SURFACE
            }
            if (eglContext != EGL14.EGL_NO_CONTEXT) {
                EGL14.eglDestroyContext(eglDisplay, eglContext)
                eglContext = EGL14.EGL_NO_CONTEXT
            }
            EGL14.eglTerminate(eglDisplay)
            eglDisplay = EGL14.EGL_NO_DISPLAY
        }
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e(TAG, "Shader compile error: ${GLES20.glGetShaderInfoLog(shader)}")
        }
        return shader
    }

    companion object {
        private const val TAG = "RetroSurfaceProcessor"
        private const val EGL_RECORDABLE_ANDROID = 0x3142

        private val QUAD_COORDS = floatArrayOf(
            -1f, -1f,
             1f, -1f,
            -1f,  1f,
             1f,  1f
        )

        private val QUAD_TEX_COORDS = floatArrayOf(
            0f, 0f,
            1f, 0f,
            0f, 1f,
            1f, 1f
        )

        private const val VERTEX_SHADER = """
            uniform mat4 uTexMatrix;
            attribute vec4 aPosition;
            attribute vec4 aTexCoord;
            varying vec2 vTexCoord;
            varying vec2 vRawUv;
            void main() {
                gl_Position = aPosition;
                vRawUv = aTexCoord.xy;
                vTexCoord = (uTexMatrix * aTexCoord).xy;
            }
        """

        private const val FRAGMENT_SHADER = """
            #extension GL_OES_EGL_image_external : require
            precision mediump float;
            uniform samplerExternalOES sTexture;
            uniform float uApplyMatrix;
            uniform float uPixelCols;
            uniform float uAspect;
            uniform float uTint;
            varying vec2 vTexCoord;
            varying vec2 vRawUv;

            void main() {
                vec4 color;
                vec2 grid = vec2(0.0);
                if (uPixelCols > 0.5) {
                    // Nearest-neighbor pixelation in normalized texture space
                    grid = vec2(uPixelCols, max(16.0, uPixelCols * uAspect));
                    vec2 cellCoord = floor(vTexCoord * grid) + vec2(0.5);
                    vec2 pixelUv = cellCoord / grid;
                    color = texture2D(sTexture, pixelUv);
                } else {
                    // MAX quality: full native resolution, no pixelation
                    color = texture2D(sTexture, vTexCoord);
                }

                if (uApplyMatrix > 0.5) {
                    float lum = dot(color.rgb, vec3(0.299, 0.587, 0.114));

                    // 4-shade Matrix Phosphor Green palette (matches PixelArtProcessor)
                    vec3 darkBg = vec3(14.0/255.0, 23.0/255.0, 13.0/255.0);
                    vec3 darkGreen = vec3(51.0/255.0, 82.0/255.0, 30.0/255.0);
                    vec3 midGreen = vec3(110.0/255.0, 156.0/255.0, 52.0/255.0);
                    vec3 brightGreen = vec3(158.0/255.0, 200.0/255.0, 92.0/255.0);

                    vec3 matrixColor;
                    if (lum < 0.18) {
                        matrixColor = darkBg;
                    } else if (lum < 0.38) {
                        matrixColor = darkGreen;
                    } else if (lum < 0.62) {
                        matrixColor = midGreen;
                    } else {
                        matrixColor = brightGreen;
                    }

                    // Respect green tint setting (0 = grayscale monochrome, 1 = full green)
                    vec3 grayColor = vec3(lum);
                    color.rgb = mix(grayColor, matrixColor, uTint);
                }

                // Subtle LCD subpixel grid lines only when pixelated
                if (uPixelCols > 0.5) {
                    vec2 f = fract(vTexCoord * grid);
                    float lineMask = step(f.x, 0.08) + step(f.y, 0.08);
                    if (lineMask > 0.0) {
                        color.rgb *= 0.86;
                    }
                }

                gl_FragColor = vec4(color.rgb, 1.0);
            }
        """
    }
}

class RetroCameraEffect(
    val processor: RetroSurfaceProcessor
) : CameraEffect(
    PREVIEW or VIDEO_CAPTURE,
    processor.glExecutor,
    processor,
    { throwable ->
        Log.e("RetroCameraEffect", "CameraEffect error", throwable)
    }
)
