package com.example.ui.components

import android.net.Uri
import android.view.LayoutInflater
import androidx.annotation.OptIn
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.LiveWallpaperPreset
import com.example.ui.theme.LocalPulseWaveStyle
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun LiveWallpaperBackdrop(
    preset: LiveWallpaperPreset,
    customWallpaperPath: String,
    motionSpeed: Float,
    scrimAlpha: Float,
    isPlaying: Boolean = false,
    playbackSpeed: Float = 1.0f,
    modifier: Modifier = Modifier
) {
    val style = LocalPulseWaveStyle.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val baseBg = MaterialTheme.colorScheme.background

    val safeSpeed = (motionSpeed * (if (isPlaying) (0.95f + 0.35f * playbackSpeed.coerceIn(0.5f, 2f)) else 1.0f))
        .coerceIn(0.25f, 3.0f)
    val cycleMs = (16_000f / safeSpeed).toInt().coerceAtLeast(2400)
    val pulseCycleMs = (2_200f / safeSpeed).toInt().coerceAtLeast(700)

    val musicActivity by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = tween(durationMillis = 650),
        label = "music_activity"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "wallpaper_motion")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = cycleMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wallpaper_phase"
    )
    val kenBurns by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = (cycleMs * 1.4f).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ken_burns"
    )
    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = pulseCycleMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "music_pulse_phase"
    )

    val musicPulse = musicActivity * (0.5f + 0.5f * sin(pulsePhase.toDouble()).toFloat())

    Box(modifier = modifier.fillMaxSize().background(baseBg)) {
        when (preset) {
            LiveWallpaperPreset.CUSTOM_VIDEO -> {
                val fileExists = customWallpaperPath.isNotBlank() && File(customWallpaperPath).exists()
                if (fileExists) {
                    CustomVideoWallpaperLayer(videoPath = customWallpaperPath)
                    if (musicActivity > 0.02f) {
                        MusicActiveAuraOverlay(musicActivity, musicPulse, primary, secondary)
                    }
                } else {
                    AuroraMeshCanvas(phase, musicActivity, musicPulse, primary, secondary, tertiary, baseBg)
                }
            }

            LiveWallpaperPreset.CUSTOM_IMAGE -> {
                val fileExists = customWallpaperPath.isNotBlank() && File(customWallpaperPath).exists()
                if (fileExists) {
                    val context = LocalContext.current
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(File(customWallpaperPath))
                            .crossfade(true)
                            .build(),
                        contentDescription = "Custom live wallpaper",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val zoom = 1.06f + kenBurns * 0.06f + musicPulse * 0.03f
                                scaleX = zoom
                                scaleY = zoom
                                translationX = (kenBurns - 0.5f) * 26f
                                translationY = sin(phase.toDouble()).toFloat() * 14f
                            }
                    )
                    if (musicActivity > 0.02f) {
                        MusicActiveAuraOverlay(musicActivity, musicPulse, primary, secondary)
                    }
                } else {
                    AuroraMeshCanvas(phase, musicActivity, musicPulse, primary, secondary, tertiary, baseBg)
                }
            }

            LiveWallpaperPreset.COSMIC_NEBULA -> {
                Image(
                    painter = painterResource(id = R.drawable.img_wallpaper_nebula),
                    contentDescription = "Cosmic nebula live wallpaper",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val zoom = 1.05f + kenBurns * 0.07f + musicPulse * 0.035f
                            scaleX = zoom
                            scaleY = zoom
                            rotationZ = (kenBurns - 0.5f) * 3.0f
                        }
                )
                ConstellationOverlay(phase, musicActivity, musicPulse, primary, secondary)
            }

            LiveWallpaperPreset.LIQUID_PRISM -> {
                Image(
                    painter = painterResource(id = R.drawable.img_wallpaper_prism),
                    contentDescription = "Liquid prism live wallpaper",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val zoom = 1.04f + kenBurns * 0.05f + musicPulse * 0.035f
                            scaleX = zoom
                            scaleY = zoom
                            translationY = (kenBurns - 0.5f) * 22f
                        }
                )
                if (musicActivity > 0.02f) {
                    MusicActiveAuraOverlay(musicActivity, musicPulse, primary, tertiary)
                }
            }

            LiveWallpaperPreset.NEON_HORIZON -> {
                NeonHorizonCanvas(phase, musicActivity, musicPulse, primary, secondary, tertiary, baseBg)
            }

            LiveWallpaperPreset.CONSTELLATION -> {
                AuroraMeshCanvas(phase, musicActivity, musicPulse, primary, secondary, tertiary, baseBg)
                ConstellationOverlay(phase, musicActivity, musicPulse, primary, secondary)
            }

            LiveWallpaperPreset.MINIMAL_OBSIDIAN -> {
                MinimalObsidianCanvas(phase, musicActivity, musicPulse, primary, secondary, baseBg)
            }

            LiveWallpaperPreset.SONIC_RIPPLE -> {
                SonicRippleCanvas(phase, pulsePhase, musicActivity, musicPulse, primary, secondary, tertiary, baseBg)
            }

            LiveWallpaperPreset.PLASMA_SILK -> {
                PlasmaSilkCanvas(phase, pulsePhase, musicActivity, musicPulse, primary, secondary, tertiary, baseBg)
            }

            LiveWallpaperPreset.SOLAR_FLARE -> {
                SolarFlareCanvas(phase, pulsePhase, musicActivity, musicPulse, primary, secondary, tertiary, baseBg)
            }

            LiveWallpaperPreset.CYBER_MATRIX -> {
                CyberMatrixCanvas(phase, pulsePhase, musicActivity, musicPulse, primary, secondary, baseBg)
            }

            LiveWallpaperPreset.OCEAN_TIDE -> {
                OceanTideCanvas(phase, pulsePhase, musicActivity, musicPulse, primary, secondary, tertiary, baseBg)
            }

            LiveWallpaperPreset.GALAXY_VORTEX -> {
                GalaxyVortexCanvas(phase, pulsePhase, musicActivity, musicPulse, primary, secondary, tertiary, baseBg)
            }

            LiveWallpaperPreset.AURORA_MESH -> {
                AuroraMeshCanvas(phase, musicActivity, musicPulse, primary, secondary, tertiary, baseBg)
            }
        }

        // Completely remove scrim when Full UI Transparency is enabled
        if (!style.transparentUiEnabled && scrimAlpha > 0.01f) {
            val effectiveScrim = if (style.isDark) {
                baseBg.copy(alpha = scrimAlpha.coerceIn(0.05f, 0.90f))
            } else {
                baseBg.copy(alpha = (scrimAlpha * 0.85f + 0.12f).coerceIn(0.15f, 0.92f))
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(effectiveScrim)
            )
        }
    }
}

@Composable
private fun MusicActiveAuraOverlay(
    musicActivity: Float,
    musicPulse: Float,
    primary: Color,
    secondary: Color
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val radius = (w * (0.68f + musicPulse * 0.24f)).coerceAtLeast(10f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primary.copy(alpha = (0.14f + 0.16f * musicPulse) * musicActivity),
                    secondary.copy(alpha = (0.07f + 0.08f * musicPulse) * musicActivity),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.45f),
                radius = radius
            ),
            radius = radius,
            center = Offset(w * 0.5f, h * 0.45f)
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun CustomVideoWallpaperLayer(videoPath: String) {
    val context = LocalContext.current
    val videoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ALL
            volume = 0f
            playWhenReady = true
        }
    }

    LaunchedEffect(videoPath) {
        val file = File(videoPath)
        if (file.exists()) {
            videoPlayer.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
            videoPlayer.prepare()
            videoPlayer.play()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            videoPlayer.release()
        }
    }

    AndroidView(
        factory = { ctx ->
            val view = LayoutInflater.from(ctx).inflate(R.layout.view_wallpaper_player, null) as PlayerView
            view.player = videoPlayer
            view
        },
        update = { view ->
            if (view.player != videoPlayer) {
                view.player = videoPlayer
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun AuroraMeshCanvas(
    phase: Float,
    musicActivity: Float,
    musicPulse: Float,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    baseBg: Color
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(baseBg)
        val w = size.width
        val h = size.height
        val boost = 1f + 0.28f * musicPulse + 0.12f * musicActivity

        val orb1Center = Offset(
            x = w * (0.28f + 0.18f * cos(phase.toDouble()).toFloat()),
            y = h * (0.26f + 0.14f * sin((phase * 0.8f).toDouble()).toFloat())
        )
        val orb1Radius = (w * 0.72f * (1f + 0.16f * musicPulse)).coerceAtLeast(10f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primary.copy(alpha = (0.42f * boost).coerceAtMost(0.72f)),
                    primary.copy(alpha = 0.12f),
                    Color.Transparent
                ),
                center = orb1Center,
                radius = orb1Radius
            ),
            radius = orb1Radius,
            center = orb1Center
        )

        val orb2Center = Offset(
            x = w * (0.72f + 0.20f * sin((phase * 1.1f).toDouble()).toFloat()),
            y = h * (0.64f + 0.16f * cos((phase * 0.7f).toDouble()).toFloat())
        )
        val orb2Radius = (w * 0.76f * (1f + 0.14f * musicPulse)).coerceAtLeast(10f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    secondary.copy(alpha = (0.38f * boost).coerceAtMost(0.68f)),
                    secondary.copy(alpha = 0.10f),
                    Color.Transparent
                ),
                center = orb2Center,
                radius = orb2Radius
            ),
            radius = orb2Radius,
            center = orb2Center
        )

        val orb3Center = Offset(
            x = w * (0.50f + 0.22f * cos((phase * 1.4f + 1.2f).toDouble()).toFloat()),
            y = h * (0.86f - 0.10f * sin((phase * 1.2f).toDouble()).toFloat())
        )
        val orb3Radius = (w * 0.58f * (1f + 0.20f * musicPulse)).coerceAtLeast(10f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    tertiary.copy(alpha = (0.28f * boost).coerceAtMost(0.58f)),
                    Color.Transparent
                ),
                center = orb3Center,
                radius = orb3Radius
            ),
            radius = orb3Radius,
            center = orb3Center
        )
    }
}

@Composable
private fun NeonHorizonCanvas(
    phase: Float,
    musicActivity: Float,
    musicPulse: Float,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    baseBg: Color
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val horizonY = h * 0.56f

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(baseBg, secondary.copy(alpha = 0.25f + 0.14f * musicPulse), baseBg)
            )
        )

        val sunRadius = (w * (0.23f + 0.045f * musicPulse)).coerceAtLeast(10f)
        val sunCenter = Offset(w * 0.5f, horizonY - sunRadius * 0.35f)
        if (musicActivity > 0.02f) {
            val haloRadius = sunRadius * (1.45f + 0.35f * musicPulse)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tertiary.copy(alpha = 0.34f * musicActivity),
                        primary.copy(alpha = 0.14f * musicActivity),
                        Color.Transparent
                    ),
                    center = sunCenter,
                    radius = haloRadius
                ),
                radius = haloRadius,
                center = sunCenter
            )
        }
        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(tertiary.copy(alpha = 0.62f + 0.18f * musicPulse), primary.copy(alpha = 0.38f), Color.Transparent)
            ),
            radius = sunRadius,
            center = sunCenter
        )

        val lineBoost = 0.28f + 0.24f * musicPulse + 0.08f * musicActivity
        val gridCols = 10
        for (i in -gridCols..gridCols) {
            val topX = w * 0.5f + i * (w * 0.045f)
            val bottomX = w * 0.5f + i * (w * 0.24f)
            drawLine(
                color = primary.copy(alpha = lineBoost.coerceAtMost(0.75f)),
                start = Offset(topX, horizonY),
                end = Offset(bottomX, h),
                strokeWidth = 1.5f + musicPulse * 1.2f
            )
        }

        val scrollOffset = (phase / (2f * PI.toFloat()))
        val rows = 9
        for (r in 0 until rows) {
            val t = ((r.toFloat() / rows) + scrollOffset) % 1f
            val y = horizonY + (t * t) * (h - horizonY)
            drawLine(
                color = secondary.copy(alpha = (0.32f + 0.24f * musicPulse) * t),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 2f + musicPulse * 1.4f
            )
        }
    }
}

@Composable
private fun ConstellationOverlay(
    phase: Float,
    musicActivity: Float,
    musicPulse: Float,
    primary: Color,
    secondary: Color
) {
    val seeds = remember {
        List(28) { i ->
            val a = i * 2.39996f
            val r = sqrt((i + 0.5f) / 28f)
            Triple(
                0.5f + 0.44f * r * cos(a.toDouble()).toFloat(),
                0.5f + 0.44f * r * sin(a.toDouble()).toFloat(),
                (i % 5) * 0.6f + 0.7f
            )
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val amp = 1f + 0.55f * musicActivity
        val points = seeds.mapIndexed { idx, (nx, ny, speedMul) ->
            val dx = sin((phase * speedMul + idx).toDouble()).toFloat() * w * 0.035f * amp
            val dy = cos((phase * speedMul * 0.8f + idx * 1.3f).toDouble()).toFloat() * h * 0.03f * amp
            Offset(nx * w + dx, ny * h + dy)
        }

        val maxDist = w * (0.34f + 0.05f * musicPulse)
        for (i in points.indices) {
            for (j in i + 1 until points.size) {
                val p1 = points[i]
                val p2 = points[j]
                val dist = hypot(p1.x - p2.x, p1.y - p2.y)
                if (dist < maxDist) {
                    val alpha = (1f - dist / maxDist) * (0.30f + 0.22f * musicPulse + 0.10f * musicActivity)
                    drawLine(
                        color = primary.copy(alpha = alpha.coerceIn(0f, 0.75f)),
                        start = p1,
                        end = p2,
                        strokeWidth = 1.5f + musicPulse * 0.9f
                    )
                }
            }
        }

        points.forEachIndexed { idx, pt ->
            val r = 2.8f + (idx % 3) * 1.1f + musicPulse * 2.2f
            drawCircle(
                color = if (idx % 2 == 0) {
                    primary.copy(alpha = (0.72f + 0.24f * musicPulse).coerceAtMost(1f))
                } else {
                    secondary.copy(alpha = (0.72f + 0.24f * musicPulse).coerceAtMost(1f))
                },
                radius = r,
                center = pt
            )
        }
    }
}

@Composable
private fun MinimalObsidianCanvas(
    phase: Float,
    musicActivity: Float,
    musicPulse: Float,
    primary: Color,
    secondary: Color,
    baseBg: Color
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(baseBg)
        val w = size.width
        val h = size.height
        val breathe = 0.5f + 0.5f * sin(phase.toDouble()).toFloat()
        val radius = (w * (0.72f + breathe * 0.14f + musicPulse * 0.16f)).coerceAtLeast(10f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primary.copy(alpha = 0.16f + breathe * 0.08f + musicPulse * 0.18f * musicActivity),
                    secondary.copy(alpha = 0.08f + musicPulse * 0.09f * musicActivity),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.36f),
                radius = radius
            ),
            radius = radius,
            center = Offset(w * 0.5f, h * 0.36f)
        )
    }
}

@Composable
private fun SonicRippleCanvas(
    phase: Float,
    pulsePhase: Float,
    musicActivity: Float,
    musicPulse: Float,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    baseBg: Color
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(baseBg)
        val w = size.width
        val h = size.height
        val center = Offset(
            x = w * (0.5f + 0.06f * cos(phase.toDouble()).toFloat()),
            y = h * (0.44f + 0.05f * sin(phase.toDouble()).toFloat())
        )
        val maxR = maxOf(w, h) * 0.78f

        val coreRadius = (w * (0.34f + 0.14f * musicPulse)).coerceAtLeast(10f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primary.copy(alpha = 0.32f + 0.22f * musicPulse),
                    secondary.copy(alpha = 0.14f + 0.10f * musicActivity),
                    Color.Transparent
                ),
                center = center,
                radius = coreRadius
            ),
            radius = coreRadius,
            center = center
        )

        val ringProgressBase = if (musicActivity > 0.02f) {
            (pulsePhase / (2f * PI.toFloat()))
        } else {
            (phase / (2f * PI.toFloat()))
        }
        val ringCount = 6
        for (i in 0 until ringCount) {
            val t = (ringProgressBase + i.toFloat() / ringCount) % 1f
            val r = (t * maxR).coerceAtLeast(8f)
            val fade = (1f - t)
            val alpha = fade * (0.20f + 0.42f * musicActivity + 0.16f * musicPulse)
            val ringColor = when (i % 3) {
                0 -> primary
                1 -> secondary
                else -> tertiary
            }
            drawCircle(
                color = ringColor.copy(alpha = alpha.coerceIn(0f, 0.78f)),
                radius = r,
                center = center,
                style = Stroke(width = (2.5f + 4.5f * fade) * (1f + 0.5f * musicActivity))
            )
        }
    }
}

@Composable
private fun PlasmaSilkCanvas(
    phase: Float,
    pulsePhase: Float,
    musicActivity: Float,
    musicPulse: Float,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    baseBg: Color
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(baseBg, primary.copy(alpha = 0.10f), secondary.copy(alpha = 0.12f), baseBg)
            )
        )
        val w = size.width
        val h = size.height
        val ribbons = 5
        val amp = h * (0.06f + 0.055f * musicPulse + 0.025f * musicActivity)

        for (r in 0 until ribbons) {
            val baseY = h * (0.22f + r * 0.14f)
            val path = Path()
            val steps = 28
            for (s in 0..steps) {
                val nx = s.toFloat() / steps
                val x = nx * w
                val wave = sin((nx * 4.5 + phase * (1f + r * 0.25f) + pulsePhase * 0.4f * musicActivity + r).toDouble()).toFloat()
                val harmonic = cos((nx * 7.2 - phase * 1.3f + r * 0.7f).toDouble()).toFloat() * 0.45f
                val y = baseY + (wave + harmonic) * amp
                if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            val color = when (r % 3) {
                0 -> primary
                1 -> secondary
                else -> tertiary
            }
            val ribbonAlpha = (0.26f + 0.28f * musicActivity + 0.18f * musicPulse).coerceAtMost(0.75f)
            drawPath(
                path = path,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, color.copy(alpha = ribbonAlpha), tertiary.copy(alpha = ribbonAlpha * 0.8f), Color.Transparent)
                ),
                style = Stroke(width = (22f + r * 6f) * (1f + 0.25f * musicPulse), cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun SolarFlareCanvas(
    phase: Float,
    pulsePhase: Float,
    musicActivity: Float,
    musicPulse: Float,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    baseBg: Color
) {
    val embers = remember {
        List(32) { idx ->
            Triple(
                (idx * 0.6180339f) % 1f,
                0.22f + 0.60f * (((idx * 17) % 29) / 29f),
                0.6f + (idx % 4) * 0.45f
            )
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(baseBg)
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.40f
        val coronaRadius = (w * (0.58f + 0.20f * musicPulse + 0.08f * musicActivity)).coerceAtLeast(10f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    tertiary.copy(alpha = 0.45f + 0.25f * musicPulse),
                    secondary.copy(alpha = 0.26f + 0.14f * musicActivity),
                    primary.copy(alpha = 0.10f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = coronaRadius
            ),
            radius = coronaRadius,
            center = Offset(cx, cy)
        )

        embers.forEachIndexed { idx, (angleSeed, distSeed, speedMul) ->
            val angle = angleSeed * (2f * PI.toFloat()) + phase * speedMul + pulsePhase * 0.25f * musicActivity
            val orbit = w * distSeed * (1f + 0.08f * sin((pulsePhase + idx).toDouble()).toFloat() * musicActivity)
            val ex = cx + cos(angle.toDouble()).toFloat() * orbit
            val ey = cy + sin(angle.toDouble()).toFloat() * orbit * 0.85f
            val r = 2.6f + (idx % 4) * 1.1f + musicPulse * 2.5f
            val color = if (idx % 2 == 0) tertiary else primary
            drawCircle(
                color = color.copy(alpha = (0.45f + 0.45f * musicActivity).coerceAtMost(0.95f)),
                radius = r,
                center = Offset(ex, ey)
            )
        }
    }
}

@Composable
private fun CyberMatrixCanvas(
    phase: Float,
    pulsePhase: Float,
    musicActivity: Float,
    musicPulse: Float,
    primary: Color,
    secondary: Color,
    baseBg: Color
) {
    val streams = remember {
        List(18) { col ->
            Triple(
                (col + 0.5f) / 18f,
                ((col * 37) % 100) / 100f,
                0.7f + (col % 5) * 0.35f
            )
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(baseBg)
        val w = size.width
        val h = size.height
        val fallCycle = (phase / (2f * PI.toFloat())) + (pulsePhase / (2f * PI.toFloat())) * 0.35f * musicActivity

        streams.forEachIndexed { idx, (nx, offset, speedMul) ->
            val x = nx * w
            val headProgress = (offset + fallCycle * speedMul) % 1.25f
            val headY = headProgress * h
            val tailLen = h * (0.16f + 0.14f * musicActivity + 0.08f * musicPulse)
            val tailY = headY - tailLen
            val streamColor = if (idx % 3 == 0) secondary else primary
            val alpha = (0.28f + 0.38f * musicActivity + 0.18f * musicPulse).coerceAtMost(0.85f)

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, streamColor.copy(alpha = alpha * 0.5f), streamColor.copy(alpha = alpha)),
                    startY = tailY,
                    endY = headY
                ),
                topLeft = Offset(x - 2f, tailY),
                size = Size(4f + musicPulse * 2f, tailLen)
            )
            drawCircle(
                color = streamColor.copy(alpha = (alpha + 0.15f).coerceAtMost(1f)),
                radius = 3.5f + musicPulse * 2.5f,
                center = Offset(x, headY)
            )
        }
    }
}

@Composable
private fun OceanTideCanvas(
    phase: Float,
    pulsePhase: Float,
    musicActivity: Float,
    musicPulse: Float,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    baseBg: Color
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(baseBg, secondary.copy(alpha = 0.14f), baseBg)
            )
        )
        val w = size.width
        val h = size.height
        val waveLayers = 4
        val swell = 1f + 0.75f * musicActivity + 0.45f * musicPulse

        for (layer in 0 until waveLayers) {
            val baseHeight = h * (0.42f + layer * 0.13f)
            val path = Path().apply { moveTo(0f, h) }
            val steps = 26
            for (s in 0..steps) {
                val nx = s.toFloat() / steps
                val x = nx * w
                val crest = sin((nx * 3.8 + phase * (1f + layer * 0.2f) + pulsePhase * 0.3f * musicActivity + layer).toDouble()).toFloat()
                val y = baseHeight + crest * h * 0.038f * swell
                path.lineTo(x, y)
            }
            path.lineTo(w, h)
            path.close()

            val waveColor = when (layer % 3) {
                0 -> secondary
                1 -> primary
                else -> tertiary
            }
            val fillAlpha = (0.14f + layer * 0.04f + 0.14f * musicPulse * musicActivity).coerceAtMost(0.45f)
            drawPath(
                path = path,
                brush = Brush.verticalGradient(
                    colors = listOf(waveColor.copy(alpha = fillAlpha), baseBg.copy(alpha = 0.85f)),
                    startY = baseHeight - h * 0.08f,
                    endY = h
                )
            )
        }
    }
}

@Composable
private fun GalaxyVortexCanvas(
    phase: Float,
    pulsePhase: Float,
    musicActivity: Float,
    musicPulse: Float,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    baseBg: Color
) {
    val stars = remember {
        List(72) { i ->
            val arm = i % 3
            val dist = (i.toFloat() / 72f)
            val baseAngle = arm * (2f * PI.toFloat() / 3f) + dist * 4.5f
            Triple(dist, baseAngle, (i % 4) + 1)
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(baseBg)
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.44f

        val coreRadius = (w * (0.44f + 0.16f * musicPulse)).coerceAtLeast(10f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primary.copy(alpha = 0.32f + 0.22f * musicPulse),
                    secondary.copy(alpha = 0.16f + 0.10f * musicActivity),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = coreRadius
            ),
            radius = coreRadius,
            center = Offset(cx, cy)
        )

        val spin = phase + pulsePhase * 0.2f * musicActivity
        val maxSpan = maxOf(w, h) * 0.56f
        stars.forEachIndexed { idx, (dist, baseAngle, sizeClass) ->
            val angle = baseAngle + spin * (1.2f - dist * 0.4f)
            val r = dist * maxSpan * (1f + 0.08f * musicPulse)
            val x = cx + cos(angle.toDouble()).toFloat() * r
            val y = cy + sin(angle.toDouble()).toFloat() * r * 0.88f
            val dotRadius = (1.8f + sizeClass * 0.9f) * (1f + 0.45f * musicPulse)
            val dotColor = when (idx % 3) {
                0 -> primary
                1 -> secondary
                else -> tertiary
            }
            drawCircle(
                color = dotColor.copy(alpha = (0.45f + (1f - dist) * 0.35f + 0.2f * musicActivity).coerceAtMost(0.95f)),
                radius = dotRadius,
                center = Offset(x, y)
            )
        }
    }
}

private fun hypot(dx: Float, dy: Float): Float = sqrt(dx * dx + dy * dy)
