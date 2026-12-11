package com.deathvalleyos.game.world

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import com.deathvalleyos.game.sim.Chapter
import com.deathvalleyos.game.sim.MeterTier
import com.deathvalleyos.game.sim.WorldViewState
import com.deathvalleyos.game.ui.theme.ThemeMode
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/**
 * Orthographic 3D isometric primitives renderer using OpenGL ES 2.0 (Section 13 & D3).
 * Measures real frame times and invokes [onFrameMeasured] so [FrameTimeProbe] auto-degrades
 * cleanly to the equal 2D Compose Canvas when median frame time exceeds 22ms.
 */
@Composable
fun World3DGLView(
    world: WorldViewState,
    themeMode: ThemeMode,
    reducedMotion: Boolean,
    onFrameMeasured: (Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val renderer = remember {
        IsometricPrimitivesRenderer(onFrameMeasured = onFrameMeasured)
    }
    renderer.updateState(world, themeMode, reducedMotion)

    val a11ySummary = "مشهد ${world.chapter.titleAr} ثلاثي الأبعاد (${world.officeCustomization.theme.labelAr})"

    val glView = remember {
        createIsometricGLSurfaceView(context, renderer)
    }

    DisposableEffect(glView) {
        glView.onResume()
        onDispose { glView.onPause() }
    }

    AndroidView(
        factory = { glView },
        update = { view ->
            val targetMode = if (reducedMotion) {
                GLSurfaceView.RENDERMODE_WHEN_DIRTY
            } else {
                GLSurfaceView.RENDERMODE_CONTINUOUSLY
            }
            if (view.renderMode != targetMode) {
                view.renderMode = targetMode
            }
            if (reducedMotion) {
                view.requestRender()
            }
        },
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = a11ySummary },
    )
}

private fun createIsometricGLSurfaceView(
    context: Context,
    renderer: IsometricPrimitivesRenderer,
): GLSurfaceView = GLSurfaceView(context).apply {
    setEGLContextClientVersion(2)
    setRenderer(renderer)
    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
}

private class IsometricPrimitivesRenderer(
    private val onFrameMeasured: (Double) -> Unit,
) : GLSurfaceView.Renderer {

    @Volatile
    private var currentWorld = WorldViewState(
        chapter = Chapter.GARAGE,
        month = 1,
        cashTier = MeterTier.HEALTHY,
        marketTier = MeterTier.WARNING,
        founderTier = MeterTier.HEALTHY,
        employeeCount = 1,
        historyMarks = emptyList(),
        gameOver = false,
    )

    @Volatile
    private var currentTheme = ThemeMode.DAYLIGHT

    @Volatile
    private var reducedMotion = false

    private var program = 0
    private var posHandle = 0
    private var normalHandle = 0
    private var mvpHandle = 0
    private var colorHandle = 0
    private var lightTintHandle = 0

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var lastFrameNanos = 0L
    private var angle = 0f

    private val cubeBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(CUBE_VERTS.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(CUBE_VERTS)
            position(0)
        }

    fun updateState(world: WorldViewState, theme: ThemeMode, reduced: Boolean) {
        currentWorld = world
        currentTheme = theme
        reducedMotion = reduced
    }

    override fun onSurfaceCreated(unused: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        program = buildProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        if (program != 0) {
            posHandle = GLES20.glGetAttribLocation(program, "aPosition")
            normalHandle = GLES20.glGetAttribLocation(program, "aNormal")
            mvpHandle = GLES20.glGetUniformLocation(program, "uMvp")
            colorHandle = GLES20.glGetUniformLocation(program, "uColor")
            lightTintHandle = GLES20.glGetUniformLocation(program, "uLightTint")
        }
        lastFrameNanos = System.nanoTime()
    }

    override fun onSurfaceChanged(unused: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        val orthoScale = 2.6f
        Matrix.orthoM(projMatrix, 0, -orthoScale * aspect, orthoScale * aspect, -orthoScale, orthoScale, 0.1f, 30f)
    }

    override fun onDrawFrame(unused: GL10?) {
        val now = System.nanoTime()
        if (lastFrameNanos != 0L) {
            val dtMs = (now - lastFrameNanos) / 1_000_000.0
            onFrameMeasured(dtMs)
        }
        lastFrameNanos = now

        val dark = currentTheme == ThemeMode.CHARCOAL
        val scene = World3DSceneLayout.buildScene(currentWorld, dark)
        val clear = scene.clearRgb
        GLES20.glClearColor(clear[0], clear[1], clear[2], 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        if (program == 0 || posHandle < 0 || mvpHandle < 0 || colorHandle < 0) {
            return
        }

        if (!reducedMotion) {
            angle = (angle + 0.015f) % 6.28318f
        }
        val sway = if (reducedMotion) 0f else kotlin.math.sin(angle.toDouble()).toFloat() * 0.06f

        Matrix.setLookAtM(
            viewMatrix, 0,
            6.0f + sway, 5.2f, 6.0f,
            0f, 0.35f, 0f,
            0f, 1f, 0f,
        )

        GLES20.glUseProgram(program)
        if (lightTintHandle >= 0) {
            val tint = scene.lightTintRgb
            GLES20.glUniform3f(lightTintHandle, tint[0], tint[1], tint[2])
        }

        scene.prisms.forEach { prism ->
            drawPrism(prism.x, prism.y, prism.z, prism.sx, prism.sy, prism.sz, prism.rgb)
        }
    }

    private fun drawPrism(x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float, rgb: FloatArray) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(mvMatrix, 0, viewMatrix, 0, modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, mvMatrix, 0)

        GLES20.glUniformMatrix4fv(mvpHandle, 1, false, mvpMatrix, 0)
        GLES20.glUniform3f(colorHandle, rgb[0], rgb[1], rgb[2])

        cubeBuffer.position(0)
        GLES20.glEnableVertexAttribArray(posHandle)
        GLES20.glVertexAttribPointer(posHandle, 3, GLES20.GL_FLOAT, false, 24, cubeBuffer)

        cubeBuffer.position(3)
        GLES20.glEnableVertexAttribArray(normalHandle)
        GLES20.glVertexAttribPointer(normalHandle, 3, GLES20.GL_FLOAT, false, 24, cubeBuffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 36)
        GLES20.glDisableVertexAttribArray(posHandle)
        GLES20.glDisableVertexAttribArray(normalHandle)
    }

    private fun buildProgram(vSrc: String, fSrc: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vSrc)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fSrc)
        if (vs == 0 || fs == 0) {
            if (vs != 0) GLES20.glDeleteShader(vs)
            if (fs != 0) GLES20.glDeleteShader(fs)
            return 0
        }
        val prog = GLES20.glCreateProgram()
        if (prog == 0) {
            GLES20.glDeleteShader(vs)
            GLES20.glDeleteShader(fs)
            return 0
        }
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        val linked = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linked, 0)
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        if (linked[0] == 0) {
            GLES20.glDeleteProgram(prog)
            return 0
        }
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        if (shader == 0) return 0
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            uniform mat4 uMvp;
            varying float vLight;
            void main() {
                vec3 lightDir = normalize(vec3(0.55, 0.85, 0.45));
                vLight = 0.58 + 0.42 * max(dot(normalize(aNormal), lightDir), 0.0);
                gl_Position = uMvp * vec4(aPosition, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uColor;
            uniform vec3 uLightTint;
            varying float vLight;
            void main() {
                gl_FragColor = vec4(uColor * uLightTint * vLight, 1.0);
            }
        """

        private val CUBE_VERTS = floatArrayOf(
            // Front
            -0.5f, -0.5f, 0.5f, 0f, 0f, 1f, 0.5f, -0.5f, 0.5f, 0f, 0f, 1f, 0.5f, 0.5f, 0.5f, 0f, 0f, 1f,
            -0.5f, -0.5f, 0.5f, 0f, 0f, 1f, 0.5f, 0.5f, 0.5f, 0f, 0f, 1f, -0.5f, 0.5f, 0.5f, 0f, 0f, 1f,
            // Back
            -0.5f, -0.5f, -0.5f, 0f, 0f, -1f, 0.5f, 0.5f, -0.5f, 0f, 0f, -1f, 0.5f, -0.5f, -0.5f, 0f, 0f, -1f,
            -0.5f, -0.5f, -0.5f, 0f, 0f, -1f, -0.5f, 0.5f, -0.5f, 0f, 0f, -1f, 0.5f, 0.5f, -0.5f, 0f, 0f, -1f,
            // Left
            -0.5f, -0.5f, -0.5f, -1f, 0f, 0f, -0.5f, -0.5f, 0.5f, -1f, 0f, 0f, -0.5f, 0.5f, 0.5f, -1f, 0f, 0f,
            -0.5f, -0.5f, -0.5f, -1f, 0f, 0f, -0.5f, 0.5f, 0.5f, -1f, 0f, 0f, -0.5f, 0.5f, -0.5f, -1f, 0f, 0f,
            // Right
            0.5f, -0.5f, -0.5f, 1f, 0f, 0f, 0.5f, 0.5f, 0.5f, 1f, 0f, 0f, 0.5f, -0.5f, 0.5f, 1f, 0f, 0f,
            0.5f, -0.5f, -0.5f, 1f, 0f, 0f, 0.5f, 0.5f, -0.5f, 1f, 0f, 0f, 0.5f, 0.5f, 0.5f, 1f, 0f, 0f,
            // Top
            -0.5f, 0.5f, 0.5f, 0f, 1f, 0f, 0.5f, 0.5f, 0.5f, 0f, 1f, 0f, 0.5f, 0.5f, -0.5f, 0f, 1f, 0f,
            -0.5f, 0.5f, 0.5f, 0f, 1f, 0f, 0.5f, 0.5f, -0.5f, 0f, 1f, 0f, -0.5f, 0.5f, -0.5f, 0f, 1f, 0f,
            // Bottom
            -0.5f, -0.5f, 0.5f, 0f, -1f, 0f, 0.5f, -0.5f, -0.5f, 0f, -1f, 0f, 0.5f, -0.5f, 0.5f, 0f, -1f, 0f,
            -0.5f, -0.5f, 0.5f, 0f, -1f, 0f, -0.5f, -0.5f, -0.5f, 0f, -1f, 0f, 0.5f, -0.5f, -0.5f, 0f, -1f, 0f,
        )
    }
}
