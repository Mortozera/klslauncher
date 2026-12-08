package com.irvingguerra.litedash

import android.app.ActivityManager
import android.content.Context
import android.opengl.GLES20.*
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.view.MotionEvent
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

internal fun supportsGarage(context: Context): Boolean =
    (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager)
        .deviceConfigurationInfo.reqGlEsVersion >= 0x20000

internal enum class GarageCamera(val title: Int, val height: Float, val distance: Float) {
    SHOWROOM(R.string.garage_camera_showroom, 3.35f, 7.6f),
    LOW(R.string.garage_camera_low, 1.65f, 7.6f),
    TOP(R.string.garage_camera_top, 7.7f, 5.2f),
}

internal class GarageSurface(
    context: Context,
    paint: Int,
    private val onFailure: () -> Unit,
) : GLSurfaceView(context) {
    private val scene = GarageRenderer(paint) { post { onFailure() } }
    private var lastX = 0f

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 0, 16, 0)
        setRenderer(scene)
        renderMode = RENDERMODE_WHEN_DIRTY
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return
        val scale = minOf(1f, 960f / w, 540f / h)
        holder.setFixedSize((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1))
    }

    private var lastAccent: Int? = null
    private var lastWall: Int? = null
    private var lastCamera: GarageCamera? = null

    fun setScene(accent: Int, wall: Int, camera: GarageCamera) {
        if (lastAccent == accent && lastWall == wall && lastCamera == camera) return
        lastAccent = accent
        lastWall = wall
        lastCamera = camera
        queueEvent {
            scene.accent = accent
            scene.wall = wall
            scene.setCamera(camera)
        }
        requestRender()
    }

    fun rotate(delta: Float) {
        queueEvent { scene.angle = (scene.angle + delta) % 360f }
        requestRender()
    }

    fun resetAngle() {
        queueEvent { scene.angle = GarageRenderer.INITIAL_ANGLE }
        requestRender()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> lastX = event.x
            MotionEvent.ACTION_MOVE -> {
                rotate((event.x - lastX) * 180f / width.coerceAtLeast(1))
                lastX = event.x
            }
            MotionEvent.ACTION_UP -> performClick()
        }
        return true
    }

    override fun performClick(): Boolean = super.performClick()
}

private class GarageRenderer(
    private val paint: Int,
    private val onFailure: () -> Unit,
) : GLSurfaceView.Renderer {
    private val projection = FloatArray(16)
    private val camera = FloatArray(16).also {
        val view = GarageCamera.SHOWROOM
        Matrix.setLookAtM(it, 0, 0f, view.height, view.distance, 0f, .8f, 0f, 0f, 1f, 0f)
    }
    private val transform = FloatArray(16)
    private val matrix = FloatArray(16)
    private val geometry by lazy(::garageGeometry)
    private var program = 0
    private var buffer = 0
    private var position = 0
    private var color = 0
    private var mvp = 0
    private var accentLocation = 0
    private var wallLocation = 0
    var accent = 0x49ceff
    var wall = 0x202a38
    var angle = INITIAL_ANGLE

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        program = linkGarageProgram()
        if (program == 0) {
            onFailure()
            return
        }

        glEnable(GL_DEPTH_TEST)
        glClearColor(.035f, .047f, .065f, 1f)
        position = glGetAttribLocation(program, "aPosition")
        color = glGetAttribLocation(program, "aColor")
        mvp = glGetUniformLocation(program, "uMvp")
        accentLocation = glGetUniformLocation(program, "uAccent")
        wallLocation = glGetUniformLocation(program, "uWall")

        val vertices = geometry.vertices
        val data = ByteBuffer.allocateDirect(vertices.size * Float.SIZE_BYTES)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()
        data.put(vertices).position(0)
        val buffers = IntArray(1)
        glGenBuffers(1, buffers, 0)
        buffer = buffers[0]
        glBindBuffer(GL_ARRAY_BUFFER, buffer)
        glBufferData(GL_ARRAY_BUFFER, vertices.size * Float.SIZE_BYTES, data, GL_STATIC_DRAW)
        if (buffer == 0 || glGetError() != GL_NO_ERROR) {
            program = 0
            onFailure()
            return
        }

        glUseProgram(program)
        glUniform3f(glGetUniformLocation(program, "uPaint"), channel(paint, 16), channel(paint, 8), channel(paint, 0))
        glEnableVertexAttribArray(position)
        glEnableVertexAttribArray(color)
        glVertexAttribPointer(position, 3, GL_FLOAT, false, STRIDE, 0)
        glVertexAttribPointer(color, 4, GL_FLOAT, false, STRIDE, 3 * Float.SIZE_BYTES)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1)
        val fieldOfView = if (aspect < 1.4f) 55f else 40f
        Matrix.perspectiveM(projection, 0, fieldOfView, aspect, .25f, 35f)
    }

    fun setCamera(view: GarageCamera) {
        Matrix.setLookAtM(camera, 0, 0f, view.height, view.distance, 0f, .8f, 0f, 0f, 1f, 0f)
    }

    override fun onDrawFrame(gl: GL10?) {
        if (program == 0) return
        glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
        glUniform3f(accentLocation, channel(accent, 16), channel(accent, 8), channel(accent, 0))
        glUniform3f(wallLocation, channel(wall, 16), channel(wall, 8), channel(wall, 0))
        Matrix.multiplyMM(matrix, 0, projection, 0, camera, 0)
        glUniformMatrix4fv(mvp, 1, false, matrix, 0)
        glDrawArrays(GL_TRIANGLES, 0, geometry.carStart)

        Matrix.setRotateM(transform, 0, angle, 0f, 1f, 0f)
        Matrix.multiplyMM(matrix, 0, camera, 0, transform, 0)
        Matrix.multiplyMM(transform, 0, projection, 0, matrix, 0)
        glUniformMatrix4fv(mvp, 1, false, transform, 0)
        glDrawArrays(GL_TRIANGLES, geometry.carStart, geometry.vertices.size / 7 - geometry.carStart)
    }

    companion object {
        const val INITIAL_ANGLE = 32f
        private const val STRIDE = 7 * Float.SIZE_BYTES
    }
}

private fun linkGarageProgram(): Int {
    val vertex = compileGarageShader(GL_VERTEX_SHADER, """
        attribute vec3 aPosition;
        attribute vec4 aColor;
        uniform mat4 uMvp;
        uniform vec3 uPaint;
        uniform vec3 uAccent;
        uniform vec3 uWall;
        varying mediump vec3 vColor;
        void main() {
            vec3 tint = vec3(1.0);
            if (aColor.a == 1.0) tint = max(uPaint, vec3(0.035));
            else if (aColor.a == 2.0) tint = uAccent;
            else if (aColor.a == 3.0) tint = uWall;
            vColor = tint * aColor.rgb;
            gl_Position = uMvp * vec4(aPosition, 1.0);
        }
    """.trimIndent())
    val fragment = compileGarageShader(GL_FRAGMENT_SHADER, """
        precision mediump float;
        varying mediump vec3 vColor;
        void main() { gl_FragColor = vec4(vColor, 1.0); }
    """.trimIndent())
    val program = if (vertex != 0 && fragment != 0) glCreateProgram() else 0
    val linked = IntArray(1)
    if (program != 0) {
        glAttachShader(program, vertex)
        glAttachShader(program, fragment)
        glLinkProgram(program)
        glGetProgramiv(program, GL_LINK_STATUS, linked, 0)
        if (linked[0] == 0) glDeleteProgram(program)
    }
    if (vertex != 0) glDeleteShader(vertex)
    if (fragment != 0) glDeleteShader(fragment)
    return if (linked[0] != 0) program else 0
}

private fun compileGarageShader(type: Int, source: String): Int {
    val shader = glCreateShader(type)
    if (shader == 0) return 0
    glShaderSource(shader, source)
    glCompileShader(shader)
    val compiled = IntArray(1)
    glGetShaderiv(shader, GL_COMPILE_STATUS, compiled, 0)
    if (compiled[0] != 0) return shader
    glDeleteShader(shader)
    return 0
}

private fun channel(color: Int, shift: Int) = (color shr shift and 255) / 255f

private data class GarageGeometry(val vertices: FloatArray, val carStart: Int)

private enum class GarageMaterial { SOLID, PAINT, LIGHT, WALL }

private fun garageGeometry(): GarageGeometry {
    val mesh = GarageMesh()
    mesh.box(0f, -.11f, 0f, 12f, .2f, 12f, 0x25303d)
    mesh.box(0f, 1.75f, -4.5f, 12f, 3.7f, .12f, 0xffffff, GarageMaterial.WALL)
    mesh.box(0f, .01f, 0f, 5.8f, .08f, 5.8f, 0x424e5e)
    for (side in listOf(-1f, 1f)) {
        mesh.box(side * 2.8f, .06f, 0f, .035f, .015f, 5.65f, 0xffffff, GarageMaterial.LIGHT)
        mesh.box(side * 4.3f, 1.7f, -4.2f, .15f, 3.4f, .25f, 0x344358)
        mesh.box(side * 3.2f, 2.9f, -4.39f, 2.8f, .07f, .06f, 0xffffff, GarageMaterial.LIGHT)
        mesh.box(side * 3.9f, .5f, -3.6f, .9f, 1f, .8f, 0x314459)
    }
    val carStart = mesh.vertexCount
    mesh.box(0f, .64f, 0f, 1.86f, .54f, 3.95f, 0xffffff, GarageMaterial.PAINT)
    mesh.box(0f, .39f, 0f, 1.77f, .19f, 3.98f, 0x252a31)
    mesh.frustum(.9f, 1.43f, .12f, 1.72f, 2.53f, 1.46f, 1.86f, 0x334e65)
    mesh.box(0f, 1.43f, .12f, 1.5f, .08f, 1.93f, 0xffffff, GarageMaterial.PAINT)
    mesh.box(0f, .65f, 1.99f, .89f, .2f, .05f, 0x161d25)
    for (side in listOf(-1f, 1f)) {
        mesh.box(side * .66f, .69f, 1.99f, .36f, .12f, .06f, 0xebf7ff)
        mesh.box(side * .69f, .69f, -1.99f, .32f, .11f, .06f, 0xef4244)
        mesh.box(side * .72f, 1.15f, .12f, .12f, .46f, .12f, 0x242c35)
        mesh.box(side * .98f, 1f, .99f, .22f, .13f, .26f, 0x242c35)
        for (axle in listOf(-1.24f, 1.24f)) {
            mesh.wheel(side * .91f, .36f, axle, .31f, .3f, 0x151a20)
            mesh.wheel(side * 1.065f, .36f, axle, .19f, .025f, 0x9ca9b6)
        }
    }
    return GarageGeometry(mesh.vertices.toFloatArray(), carStart)
}

private class GarageMesh {
    val vertices = mutableListOf<Float>()
    val vertexCount get() = vertices.size / 7

    fun box(x: Float, y: Float, z: Float, w: Float, h: Float, d: Float, color: Int, material: GarageMaterial = GarageMaterial.SOLID) {
        frustum(y - h / 2, y + h / 2, z, w, d, w, d, color, x, material)
    }

    fun frustum(
        bottom: Float, top: Float, z: Float, baseW: Float, baseD: Float,
        topW: Float, topD: Float, color: Int, x: Float = 0f, material: GarageMaterial = GarageMaterial.SOLID,
    ) {
        val a = corners(x, bottom, z, baseW, baseD)
        val b = corners(x, top, z, topW, topD)
        val shade = floatArrayOf(.58f, .76f, .91f, .69f)
        for (i in a.indices) {
            val next = (i + 1) % a.size
            quad(a[i], a[next], b[next], b[i], color, shade[i], material)
        }
        quad(b[0], b[1], b[2], b[3], color, 1f, material)
    }

    fun wheel(x: Float, y: Float, z: Float, radius: Float, width: Float, color: Int) {
        val left = floatArrayOf(x - width / 2, y, z)
        val right = floatArrayOf(x + width / 2, y, z)
        val segments = 20
        for (i in 0 until segments) {
            val a = i * 2 * Math.PI / segments
            val b = (i + 1) * 2 * Math.PI / segments
            val aLeft = floatArrayOf(left[0], y + radius * cos(a).toFloat(), z + radius * sin(a).toFloat())
            val bLeft = floatArrayOf(left[0], y + radius * cos(b).toFloat(), z + radius * sin(b).toFloat())
            val aRight = aLeft.copyOf().apply { this[0] = right[0] }
            val bRight = bLeft.copyOf().apply { this[0] = right[0] }
            quad(aLeft, aRight, bRight, bLeft, color, .75f + .2f * cos(a).toFloat())
            triangle(left, aLeft, bLeft, color, .85f, GarageMaterial.SOLID)
            triangle(right, aRight, bRight, color, .91f, GarageMaterial.SOLID)
        }
    }

    private fun corners(x: Float, y: Float, z: Float, w: Float, d: Float) = arrayOf(
        floatArrayOf(x - w / 2, y, z - d / 2), floatArrayOf(x + w / 2, y, z - d / 2),
        floatArrayOf(x + w / 2, y, z + d / 2), floatArrayOf(x - w / 2, y, z + d / 2),
    )

    private fun quad(a: FloatArray, b: FloatArray, c: FloatArray, d: FloatArray, color: Int, shade: Float, material: GarageMaterial = GarageMaterial.SOLID) {
        triangle(a, b, c, color, shade, material)
        triangle(a, c, d, color, shade, material)
    }

    private fun triangle(a: FloatArray, b: FloatArray, c: FloatArray, color: Int, shade: Float, material: GarageMaterial) {
        val red = channel(color, 16) * shade
        val green = channel(color, 8) * shade
        val blue = channel(color, 0) * shade
        val materialId = material.ordinal.toFloat()
        for (p in arrayOf(a, b, c)) {
            vertices.add(p[0])
            vertices.add(p[1])
            vertices.add(p[2])
            vertices.add(red)
            vertices.add(green)
            vertices.add(blue)
            vertices.add(materialId)
        }
    }
}
