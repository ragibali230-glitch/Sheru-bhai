package com.example.engine

import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.GraphicsQuality
import com.example.data.SceneMode
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class GameGLSurfaceView(
    context: Context,
    private val engine: GameEngine,
) : GLSurfaceView(context) {
    private var lastTouchX = 0f

    init {
        setEGLContextClientVersion(2)
        setRenderer(object : Renderer {
            override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
                engine.onSurfaceCreated()
            }

            override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
                engine.onSurfaceChanged(width, height)
            }

            override fun onDrawFrame(gl: GL10?) {
                engine.onDrawFrame()
            }
        })
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val mode = engine.sceneMode
        if (mode == SceneMode.MENU_SHOWCASE || mode == SceneMode.GARAGE_SHOWROOM) {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> lastTouchX = event.x
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.x - lastTouchX
                    lastTouchX = event.x
                    engine.input.orbitDeltaDeg += dx * 0.45f
                }
            }
            return true
        }
        return super.onTouchEvent(event)
    }
}

@Composable
fun SheruGameCanvas(
    engine: GameEngine,
    quality: GraphicsQuality,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var glViewRef: GameGLSurfaceView? = null

    AndroidView(
        factory = { ctx ->
            GameGLSurfaceView(ctx, engine).also { glViewRef = it }
        },
        update = { view ->
            glViewRef = view
            // Quality scale handled cleanly on surface size
        },
        modifier = modifier,
    )

    DisposableEffect(lifecycleOwner, quality) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glViewRef?.onResume()
                Lifecycle.Event.ON_PAUSE -> glViewRef?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glViewRef?.onPause()
        }
    }
}
