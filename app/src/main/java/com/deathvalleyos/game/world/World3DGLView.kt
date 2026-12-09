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
import com.deathvalleyos.game.sim.HistoryMark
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

    val a11ySummary = "مشهد ${world.chapter.titleAr} ثلاثي الأبعاد"

    val glView = remember {
        createIsometricGLSurfaceView(context, renderer)
    }

    DisposableEffect(glView) {
        glView.onResume()
        onDispose { glView.onPause() }
    }

    AndroidView(
        factory = { glView },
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
        posHandle = GLES20.glGetAttribLocation(program, "aPosition")
        normalHandle = GLES20.glGetAttribLocation(program, "aNormal")
        mvpHandle = GLES20.glGetUniformLocation(program, "uMvp")
        colorHandle = GLES20.glGetUniformLocation(program, "uColor")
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
        if (dark) {
            GLES20.glClearColor(0.086f, 0.082f, 0.078f, 1f)
        } else {
            GLES20.glClearColor(0.96f, 0.937f, 0.902f, 1f)
        }
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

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
        val w = currentWorld

        // Chapter-specific environment geometry and palette
        when (w.chapter) {
            Chapter.GARAGE -> {
                drawPrism(0f, -0.1f, 0f, 3.6f, 0.2f, 3.6f, if (dark) floatArrayOf(0.17f, 0.16f, 0.14f) else floatArrayOf(0.89f, 0.85f, 0.77f))
                drawPrism(-1.7f, 0.9f, 0f, 0.16f, 1.8f, 3.6f, if (dark) floatArrayOf(0.22f, 0.20f, 0.18f) else floatArrayOf(0.84f, 0.78f, 0.68f))
                drawPrism(0f, 0.9f, -1.7f, 3.6f, 1.8f, 0.16f, if (dark) floatArrayOf(0.20f, 0.18f, 0.17f) else floatArrayOf(0.80f, 0.74f, 0.64f))
            }
            Chapter.VALLEY -> {
                // Expanded office floor + slate glass partition + rival tower silhouette
                drawPrism(0f, -0.1f, 0f, 4.2f, 0.2f, 4.2f, if (dark) floatArrayOf(0.16f, 0.18f, 0.21f) else floatArrayOf(0.86f, 0.87f, 0.84f))
                drawPrism(-1.95f, 0.95f, 0f, 0.16f, 1.9f, 4.2f, if (dark) floatArrayOf(0.20f, 0.23f, 0.28f) else floatArrayOf(0.75f, 0.79f, 0.82f))
                drawPrism(0f, 0.95f, -1.95f, 4.2f, 1.9f, 0.16f, if (dark) floatArrayOf(0.18f, 0.21f, 0.26f) else floatArrayOf(0.71f, 0.75f, 0.79f))
                // Slate glass partition panel
                drawPrism(0.15f, 0.85f, -1.75f, 1.9f, 1.35f, 0.08f, if (dark) floatArrayOf(0.24f, 0.36f, 0.44f) else floatArrayOf(0.45f, 0.62f, 0.72f))
                // Rival tower silhouette outside
                drawPrism(-2.25f, 1.2f, -1.25f, 0.55f, 2.35f, 0.55f, if (dark) floatArrayOf(0.32f, 0.19f, 0.16f) else floatArrayOf(0.58f, 0.35f, 0.28f))
                // Cluster side desk
                drawPrism(0.85f, 0.24f, 0.75f, 0.72f, 0.42f, 0.50f, if (dark) floatArrayOf(0.28f, 0.29f, 0.31f) else floatArrayOf(0.68f, 0.66f, 0.60f))
            }
            Chapter.OPEN_DESERT -> {
                // Warm ochre sand horizon slab + low perimeter wall + solar panel & comms mast
                drawPrism(0f, -0.12f, 0f, 4.6f, 0.22f, 4.6f, if (dark) floatArrayOf(0.23f, 0.18f, 0.13f) else floatArrayOf(0.90f, 0.77f, 0.55f))
                drawPrism(-1.85f, 0.55f, 0f, 0.16f, 1.1f, 3.8f, if (dark) floatArrayOf(0.27f, 0.20f, 0.15f) else floatArrayOf(0.84f, 0.66f, 0.46f))
                drawPrism(0f, 0.55f, -1.85f, 3.8f, 1.1f, 0.16f, if (dark) floatArrayOf(0.24f, 0.18f, 0.13f) else floatArrayOf(0.79f, 0.61f, 0.42f))
                // Communications mast & solar array
                drawPrism(-1.45f, 0.9f, -1.45f, 0.14f, 1.85f, 0.14f, floatArrayOf(0.62f, 0.43f, 0.18f))
                drawPrism(-1.25f, 1.45f, -1.25f, 0.68f, 0.10f, 0.55f, floatArrayOf(0.14f, 0.44f, 0.44f))
                // Distant dusk monolith
                drawPrism(1.65f, 0.75f, -1.65f, 0.52f, 1.45f, 0.45f, if (dark) floatArrayOf(0.35f, 0.23f, 0.15f) else floatArrayOf(0.74f, 0.48f, 0.30f))
            }
            Chapter.LEGACY -> {
                // Sandstone plinth platform + colonnade pillars + emerald-teal archive monument
                drawPrism(0f, -0.10f, 0f, 4.5f, 0.24f, 4.5f, if (dark) floatArrayOf(0.19f, 0.19f, 0.17f) else floatArrayOf(0.93f, 0.89f, 0.82f))
                drawPrism(-1.85f, 0.95f, 0f, 0.16f, 1.85f, 4.1f, if (dark) floatArrayOf(0.24f, 0.23f, 0.20f) else floatArrayOf(0.88f, 0.83f, 0.74f))
                drawPrism(0f, 0.95f, -1.85f, 4.1f, 1.85f, 0.16f, if (dark) floatArrayOf(0.22f, 0.21f, 0.19f) else floatArrayOf(0.84f, 0.79f, 0.70f))
                // Colonnade pillars
                val pillarRgb = if (dark) floatArrayOf(0.34f, 0.32f, 0.28f) else floatArrayOf(0.95f, 0.92f, 0.86f)
                drawPrism(-1.55f, 1.0f, -1.55f, 0.26f, 2.0f, 0.26f, pillarRgb)
                drawPrism(1.55f, 1.0f, -1.55f, 0.26f, 2.0f, 0.26f, pillarRgb)
                drawPrism(-1.55f, 1.0f, 1.25f, 0.26f, 2.0f, 0.26f, pillarRgb)
                // Emerald-teal archive monument
                drawPrism(0f, 0.95f, -1.48f, 0.68f, 1.75f, 0.34f, floatArrayOf(0.11f, 0.45f, 0.42f))
            }
        }

        // Desk centerpiece
        drawPrism(0f, 0.3f, 0f, 1.25f, 0.5f, 0.75f, if (dark) floatArrayOf(0.32f, 0.29f, 0.26f) else floatArrayOf(0.75f, 0.67f, 0.56f))

        // Embodiment 1: Cash Vault Plinth (left)
        val cashH = when (w.cashTier) {
            MeterTier.HEALTHY -> 1.25f
            MeterTier.WARNING -> 0.72f
            MeterTier.DANGER -> 0.28f
        }
        drawPrism(-1.15f, cashH * 0.5f, 0.75f, 0.55f, cashH, 0.55f, tierRgb(w.cashTier))

        // Embodiment 2: Market/Server Tower (right)
        val debtShift = when (w.marketTier) {
            MeterTier.HEALTHY -> 0f
            MeterTier.WARNING -> 0.08f
            MeterTier.DANGER -> 0.18f
        }
        drawPrism(1.1f + debtShift, 0.65f, -0.45f, 0.55f, 1.3f, 0.55f, tierRgb(w.marketTier))

        // Embodiment 3: Founder block figure (posture drops on strain/danger)
        val slump = when (w.founderTier) {
            MeterTier.HEALTHY -> 0f
            MeterTier.WARNING -> 0.12f
            MeterTier.DANGER -> 0.26f
        }
        val founderRgb = tierRgb(w.founderTier)
        drawPrism(0f, 0.85f - slump, -0.55f, 0.36f, 0.55f, 0.30f, founderRgb)
        drawPrism(0f, 1.26f - slump, -0.55f, 0.26f, 0.26f, 0.26f, founderRgb)

        // Employee blocks
        repeat(w.employeeCount.coerceAtMost(4)) { idx ->
            drawPrism(-0.85f - idx * 0.22f, 0.45f, -0.55f + idx * 0.30f, 0.25f, 0.55f, 0.25f, floatArrayOf(0.12f, 0.42f, 0.40f))
        }

        // Persistent History Marks
        if (HistoryMark.RIVAL_BILLBOARD in w.historyMarks) {
            drawPrism(-1.58f, 1.2f, -0.7f, 0.1f, 0.65f, 0.8f, floatArrayOf(0.72f, 0.24f, 0.16f))
        }
        if (HistoryMark.FRAMED_MILESTONE in w.historyMarks) {
            drawPrism(0.7f, 1.25f, -1.58f, 0.55f, 0.45f, 0.08f, floatArrayOf(0.75f, 0.55f, 0.15f))
        }
        if (HistoryMark.EMPTY_CHAIR in w.historyMarks) {
            drawPrism(0.65f, 0.25f, 0.9f, 0.35f, 0.42f, 0.35f, floatArrayOf(0.45f, 0.42f, 0.39f))
        }
        if (HistoryMark.SERVER_PATCH in w.historyMarks) {
            drawPrism(0.68f, 0.32f, -0.2f, 0.30f, 0.62f, 0.30f, floatArrayOf(0.15f, 0.45f, 0.43f))
        }
        if (HistoryMark.COFFEE_CLUTTER in w.historyMarks) {
            drawPrism(-0.35f, 0.62f, 0.15f, 0.14f, 0.18f, 0.14f, floatArrayOf(0.68f, 0.25f, 0.18f))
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

    private fun tierRgb(tier: MeterTier): FloatArray = when (tier) {
        MeterTier.HEALTHY -> floatArrayOf(0.12f, 0.39f, 0.37f)
        MeterTier.WARNING -> floatArrayOf(0.76f, 0.50f, 0.11f)
        MeterTier.DANGER -> floatArrayOf(0.72f, 0.24f, 0.16f)
    }

    private fun buildProgram(vSrc: String, fSrc: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vSrc)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fSrc)
        return GLES20.glCreateProgram().also {
            GLES20.glAttachShader(it, vs)
            GLES20.glAttachShader(it, fs)
            GLES20.glLinkProgram(it)
        }
    }

    private fun compileShader(type: Int, src: String): Int =
        GLES20.glCreateShader(type).also {
            GLES20.glShaderSource(it, src)
            GLES20.glCompileShader(it)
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
            varying float vLight;
            void main() {
                gl_FragColor = vec4(uColor * vLight, 1.0);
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
