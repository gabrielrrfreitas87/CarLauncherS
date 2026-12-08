package com.gabriel.carlauncher.ui

import android.content.Context
import android.graphics.PixelFormat
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.view.MotionEvent
import androidx.compose.material3.Text
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.gabriel.carlauncher.MainVM
import com.gabriel.carlauncher.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.tan

private const val VERT = """#version 300 es
uniform mat4 uMVP;
uniform mat4 uModel;
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNrm;
layout(location = 2) in vec4 aCol;
out vec3 vN;
out vec3 vW;
out vec3 vC;
out float vK;
void main() {
    vec4 w = uModel * vec4(aPos, 1.0);
    vW = w.xyz;
    vN = mat3(uModel) * aNrm;
    vC = aCol.rgb;
    vK = aCol.a * 255.0;
    gl_Position = uMVP * vec4(aPos, 1.0);
}
"""

private const val FRAG = """#version 300 es
precision highp float;
uniform vec3 uCam;
uniform float uHead;
uniform float uTail;
uniform vec3 uAccent;
in vec3 vN;
in vec3 vW;
in vec3 vC;
in float vK;
out vec4 o;
void main() {
    vec3 n = normalize(vN);
    if (!gl_FrontFacing) n = -n;
    vec3 v = normalize(uCam - vW);
    vec3 l1 = normalize(vec3(-0.5, 0.9, 0.6));
    vec3 l2 = normalize(vec3(0.7, 0.3, -0.5));
    float d = max(dot(n, l1), 0.0) * 0.9 + max(dot(n, l2), 0.0) * 0.35 + 0.25;
    vec3 col = vC * d;
    int k = int(vK + 0.5);
    vec3 r = reflect(-v, n);
    if (k == 3 || k == 4) {
        float h = clamp(r.y * 0.5 + 0.5, 0.0, 1.0);
        vec3 sky = mix(vec3(0.25, 0.30, 0.38), uAccent * 0.9, 0.25);
        vec3 env = mix(vec3(0.02, 0.02, 0.03), sky, smoothstep(0.45, 0.95, h));
        float fres = pow(1.0 - max(dot(n, v), 0.0), 3.0);
        float sp = pow(max(dot(r, l1), 0.0), 40.0);
        col = vC * d * 0.6 + env * (0.35 + fres * 0.9) + vec3(sp) * 0.9;
        if (k == 4) col = col * 0.8 + vec3(0.02, 0.05, 0.07);
    } else {
        float sp = pow(max(dot(r, l1), 0.0), 12.0);
        col += vec3(sp * 0.08);
    }
    if (k == 1) col = mix(col, vec3(1.0, 0.97, 0.88) * 1.3, uHead);
    if (k == 2) col = mix(col, vec3(1.0, 0.10, 0.10) * 1.4, uTail);
    o = vec4(col, 1.0);
}
"""

class Car3dRenderer(private val ctx: Context) : GLSurfaceView.Renderer {
    @Volatile var yaw = 35f
    @Volatile var spin = true
    @Volatile var headlights = false
    @Volatile var taillights = false
    @Volatile var accent = floatArrayOf(0.9f, 0.7f, 0.3f)
    @Volatile var clear = floatArrayOf(0.05f, 0.05f, 0.05f)

    private var prog = 0
    private var vbo = 0
    private var ibo = 0
    private var nIdx = 0
    private var aspect = 1.6f
    private var last = 0L

    private fun shader(type: Int, src: String): Int {
        val s = GLES30.glCreateShader(type)
        GLES30.glShaderSource(s, src)
        GLES30.glCompileShader(s)
        return s
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        prog = GLES30.glCreateProgram()
        GLES30.glAttachShader(prog, shader(GLES30.GL_VERTEX_SHADER, VERT))
        GLES30.glAttachShader(prog, shader(GLES30.GL_FRAGMENT_SHADER, FRAG))
        GLES30.glLinkProgram(prog)

        val bytes = ctx.assets.open("celta3d.bin").use { it.readBytes() }
        val head = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val nV = head.getInt(4)
        val nI = head.getInt(8)
        nIdx = nI
        val vb = ByteBuffer.allocateDirect(nV * 20).order(ByteOrder.nativeOrder())
        vb.put(bytes, 28, nV * 20)
        vb.position(0)
        val ib = ByteBuffer.allocateDirect(nI * 4).order(ByteOrder.nativeOrder())
        ib.put(bytes, 28 + nV * 20, nI * 4)
        ib.position(0)

        val ids = IntArray(2)
        GLES30.glGenBuffers(2, ids, 0)
        vbo = ids[0]
        ibo = ids[1]
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, nV * 20, vb, GLES30.GL_STATIC_DRAW)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ibo)
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, nI * 4, ib, GLES30.GL_STATIC_DRAW)
        last = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) {
        GLES30.glViewport(0, 0, w, h)
        aspect = w.toFloat() / max(h, 1)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = (now - last) / 1e9f
        last = now
        if (spin) yaw = (yaw + 14f * dt) % 360f

        val c = clear
        GLES30.glClearColor(c[0], c[1], c[2], 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        if (prog == 0 || nIdx == 0) return
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glDisable(GLES30.GL_CULL_FACE)

        val fov = 35f
        val dist = max(4.6f, 2.9f / (0.315f * aspect))
        val pitch = Math.toRadians(11.0)
        val eyeY = 0.8f + dist * sin(pitch).toFloat()
        val eyeZ = dist * cos(pitch).toFloat()
        val proj = FloatArray(16)
        val view = FloatArray(16)
        val model = FloatArray(16)
        val vp = FloatArray(16)
        val mvp = FloatArray(16)
        Matrix.perspectiveM(proj, 0, fov, aspect, 0.5f, 60f)
        Matrix.setLookAtM(view, 0, 0f, eyeY, eyeZ, 0f, 0.8f, 0f, 0f, 1f, 0f)
        Matrix.setIdentityM(model, 0)
        Matrix.rotateM(model, 0, yaw, 0f, 1f, 0f)
        Matrix.multiplyMM(vp, 0, proj, 0, view, 0)
        Matrix.multiplyMM(mvp, 0, vp, 0, model, 0)

        GLES30.glUseProgram(prog)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(prog, "uMVP"), 1, false, mvp, 0)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(prog, "uModel"), 1, false, model, 0)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(prog, "uCam"), 0f, eyeY, eyeZ)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog, "uHead"), if (headlights) 1f else 0f)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(prog, "uTail"), if (taillights) 1f else 0f)
        val a = accent
        GLES30.glUniform3f(GLES30.glGetUniformLocation(prog, "uAccent"), a[0], a[1], a[2])

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ibo)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 20, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_BYTE, true, 20, 12)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 4, GLES30.GL_UNSIGNED_BYTE, true, 20, 16)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, nIdx, GLES30.GL_UNSIGNED_INT, 0)
    }
}

/** Celta 3D: arraste para girar; toque na dianteira/traseira para alternar a iluminação visual. */
@Composable
fun Car3dView(t: CarTheme, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val renderer = remember { Car3dRenderer(ctx.applicationContext) }
    var head by remember { mutableStateOf(false) }
    var tail by remember { mutableStateOf(false) }
    val ref = remember { arrayOfNulls<GLSurfaceView>(1) }

    renderer.headlights = head
    renderer.taillights = tail
    renderer.accent = floatArrayOf(t.accent.red, t.accent.green, t.accent.blue)
    val bg = lerp(t.bgTop, t.bgBottom, 0.5f)
    renderer.clear = floatArrayOf(bg.red, bg.green, bg.blue)

    DisposableEffect(Unit) {
        onDispose { ref[0]?.onPause() }
    }

    AndroidView(
        modifier = modifier,
        factory = { c ->
            GLSurfaceView(c).apply {
                setEGLContextClientVersion(3)
                setEGLConfigChooser(8, 8, 8, 8, 16, 0)
                holder.setFormat(PixelFormat.OPAQUE)
                setRenderer(renderer)
                var downX = 0f
                var downY = 0f
                var lastX = 0f
                var dragged = false
                setOnTouchListener { v, e ->
                    when (e.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            downX = e.x; downY = e.y; lastX = e.x; dragged = false
                            renderer.spin = false
                        }
                        MotionEvent.ACTION_MOVE -> {
                            if (kotlin.math.abs(e.x - downX) > 10f || kotlin.math.abs(e.y - downY) > 10f) dragged = true
                            if (dragged) {
                                renderer.yaw += (e.x - lastX) * 0.4f
                                lastX = e.x
                            }
                        }
                        MotionEvent.ACTION_UP -> {
                            if (!dragged) {
                                // Toque no lado esquerdo: faróis dianteiros. Lado direito: lanternas traseiras.
                                if (e.x < width * 0.48f) head = !head else tail = !tail
                                v.performClick()
                            }
                            v.postDelayed({ renderer.spin = true }, if (dragged) 2200L else 500L)
                        }
                        MotionEvent.ACTION_CANCEL -> v.postDelayed({ renderer.spin = true }, 500L)
                    }
                    true
                }
            }.also { ref[0] = it }
        }
    )
}

/** Painel do carro: visual limpo com identificação Banguela; modo de exibição fica nos ajustes. */
@Composable
fun CarPanel(vm: MainVM, t: CarTheme, modifier: Modifier = Modifier, showSpeed: Boolean = false, speed: Int? = null) {
    val ctx = LocalContext.current
    val photoBmp by produceState<ImageBitmap?>(null, vm.photo) {
        value = vm.photo?.let { withContext(Dispatchers.IO) { loadPhoto(ctx, it) } }
    }
    val defaultCar = ImageBitmap.imageResource(R.drawable.celta)
    Glass(t, modifier) {
        Box(Modifier.fillMaxSize().padding(6.dp)) {
            if (vm.car3d) Car3dView(t, Modifier.fillMaxSize())
            else CarStage(t, vm.carColor, photoBmp ?: defaultCar, Modifier.fillMaxSize())
            Column(Modifier.align(Alignment.TopStart).padding(start = 22.dp, top = 18.dp)) {
                Text("CELTA", color = t.text, fontSize = 27.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                Text("Banguela", color = t.accent, fontSize = 22.sp, fontWeight = FontWeight.Bold, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
            }
        }
    }
}
