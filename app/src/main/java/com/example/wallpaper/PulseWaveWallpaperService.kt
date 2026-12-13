package com.example.wallpaper

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import androidx.compose.ui.graphics.toArgb
import com.example.PulseWaveApp
import com.example.audio.PlaybackStateStore
import com.example.model.LiveWallpaperPreset
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PulseWaveWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = AmbientWallpaperEngine()

    inner class AmbientWallpaperEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private val scope = CoroutineScope(Dispatchers.IO + Job())
        private var visible = false
        private var phase = 0f
        private var pulsePhase = 0f

        private var activePreset = LiveWallpaperPreset.AURORA_MESH
        private var primaryColor = 0xFF00E5FF.toInt()
        private var secondaryColor = 0xFFA855F7.toInt()
        private var customBitmap: Bitmap? = null

        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
        }
        private val scrimPaint = Paint().apply {
            color = Color.argb(64, 7, 10, 18)
        }

        private val drawRunnable = object : Runnable {
            override fun run() {
                drawFrame()
                if (visible) {
                    handler.postDelayed(this, 33L)
                }
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder?) {
            super.onCreate(surfaceHolder)
            reloadPreferences()
        }

        private fun reloadPreferences() {
            scope.launch {
                val prefs = runCatching {
                    (applicationContext as PulseWaveApp).preferencesRepository.preferences.first()
                }.getOrNull() ?: return@launch

                val preset = prefs.themePreset
                activePreset = prefs.liveWallpaperPreset
                primaryColor = preset.primaryDark.toArgb()
                secondaryColor = preset.secondaryDark.toArgb()

                if (prefs.liveWallpaperPreset == LiveWallpaperPreset.CUSTOM_IMAGE &&
                    prefs.customWallpaperPath.isNotBlank()
                ) {
                    val file = File(prefs.customWallpaperPath)
                    if (file.exists()) {
                        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                        customBitmap = BitmapFactory.decodeFile(file.absolutePath, opts)
                    }
                } else {
                    customBitmap = null
                }
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (visible) {
                reloadPreferences()
                handler.post(drawRunnable)
            } else {
                handler.removeCallbacks(drawRunnable)
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder?) {
            visible = false
            handler.removeCallbacks(drawRunnable)
            super.onSurfaceDestroyed(holder)
        }

        private fun drawFrame() {
            val holder = surfaceHolder ?: return
            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas()
                if (canvas != null) {
                    render(canvas)
                }
            } catch (_: Throwable) {
            } finally {
                if (canvas != null) {
                    runCatching { holder.unlockCanvasAndPost(canvas) }
                }
            }
        }

        private fun render(canvas: Canvas) {
            val w = canvas.width.toFloat()
            val h = canvas.height.toFloat()
            if (w <= 0f || h <= 0f) return

            val isPlaying = PlaybackStateStore.state.value.isPlaying
            phase += if (isPlaying) 0.036f else 0.022f
            pulsePhase += if (isPlaying) 0.11f else 0.02f
            val musicPulse = if (isPlaying) 0.5f + 0.5f * sin(pulsePhase.toDouble()).toFloat() else 0f

            val bmp = customBitmap
            if (bmp != null && !bmp.isRecycled) {
                val drift = 1.03f + 0.02f * sin(phase.toDouble()).toFloat() + 0.02f * musicPulse
                val scale = maxOf(w / bmp.width, h / bmp.height) * drift
                val sw = bmp.width * scale
                val sh = bmp.height * scale
                val left = (w - sw) / 2f
                val top = (h - sh) / 2f
                canvas.drawBitmap(bmp, null, RectF(left, top, left + sw, top + sh), null)
                canvas.drawRect(0f, 0f, w, h, scrimPaint)
            } else {
                canvas.drawColor(0xFF070A12.toInt())
                val cx = w * (0.5f + 0.18f * cos(phase.toDouble()).toFloat())
                val cy = h * (0.42f + 0.12f * sin((phase * 0.7f).toDouble()).toFloat())
                val rad = w * (0.82f + 0.14f * musicPulse)
                val pAlpha = (110 + (75 * musicPulse).toInt()).coerceAtMost(215)
                val sAlpha = (55 + (50 * musicPulse).toInt()).coerceAtMost(150)
                bgPaint.shader = RadialGradient(
                    cx, cy, rad.coerceAtLeast(10f),
                    intArrayOf(
                        Color.argb(pAlpha, Color.red(primaryColor), Color.green(primaryColor), Color.blue(primaryColor)),
                        Color.argb(sAlpha, Color.red(secondaryColor), Color.green(secondaryColor), Color.blue(secondaryColor)),
                        Color.TRANSPARENT
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(cx, cy, rad, bgPaint)

                if (isPlaying || activePreset == LiveWallpaperPreset.SONIC_RIPPLE) {
                    val base = (pulsePhase / (2f * PI.toFloat())) % 1f
                    for (i in 0 until 4) {
                        val t = (base + i * 0.25f) % 1f
                        val ringR = (t * w * 0.75f).coerceAtLeast(12f)
                        val alpha = ((1f - t) * (if (isPlaying) 140 else 55)).toInt().coerceIn(0, 180)
                        ringPaint.color = Color.argb(alpha, Color.red(primaryColor), Color.green(primaryColor), Color.blue(primaryColor))
                        ringPaint.strokeWidth = 3f + 4f * (1f - t)
                        canvas.drawCircle(w * 0.5f, h * 0.46f, ringR, ringPaint)
                    }
                }
            }
        }
    }
}
