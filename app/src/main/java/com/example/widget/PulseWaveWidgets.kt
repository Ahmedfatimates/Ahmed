package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.PulseWaveApp
import com.example.R
import com.example.audio.PlaybackStateStore
import com.example.model.RepeatModeOption
import com.example.service.PlaybackService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class WidgetLayoutType {
    COMPACT,
    ART,
    TRANSPARENT
}

class PulseWaveCompactWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdateHelper.updateWidgets(context, appWidgetManager, appWidgetIds, WidgetLayoutType.COMPACT)
    }
}

class PulseWaveArtWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdateHelper.updateWidgets(context, appWidgetManager, appWidgetIds, WidgetLayoutType.ART)
    }
}

class PulseWaveTransparentWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdateHelper.updateWidgets(context, appWidgetManager, appWidgetIds, WidgetLayoutType.TRANSPARENT)
    }
}

class WidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == ACTION_TOGGLE_FAVORITE) {
            val trackUri = PlaybackStateStore.state.value.currentTrack?.uri
            if (trackUri.isNullOrBlank()) return
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = (context.applicationContext as PulseWaveApp).musicRepository
                    val currentFavs = repo.favoriteUris.first()
                    repo.toggleFavorite(trackUri, currentFavs.contains(trackUri))
                    WidgetUpdateHelper.syncFromPlaybackState(context.applicationContext)
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }

        val svcIntent = Intent(context, PlaybackService::class.java).setAction(action)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(svcIntent)
        } else {
            context.startService(svcIntent)
        }
    }

    companion object {
        const val ACTION_TOGGLE_FAVORITE = "com.example.pulsewave.ACTION_TOGGLE_FAVORITE"
    }
}

object WidgetUpdateHelper {

    const val EXTRA_OPEN_ROUTE = "open_route"
    const val ROUTE_CUSTOMIZE = "customize"

    fun syncFromPlaybackState(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val compactIds = manager.getAppWidgetIds(ComponentName(context, PulseWaveCompactWidgetProvider::class.java))
        val artIds = manager.getAppWidgetIds(ComponentName(context, PulseWaveArtWidgetProvider::class.java))
        val transparentIds = manager.getAppWidgetIds(ComponentName(context, PulseWaveTransparentWidgetProvider::class.java))

        if (compactIds.isNotEmpty()) {
            updateWidgets(context, manager, compactIds, WidgetLayoutType.COMPACT)
        }
        if (artIds.isNotEmpty()) {
            updateWidgets(context, manager, artIds, WidgetLayoutType.ART)
        }
        if (transparentIds.isNotEmpty()) {
            updateWidgets(context, manager, transparentIds, WidgetLayoutType.TRANSPARENT)
        }
    }

    fun updateWidgets(
        context: Context,
        manager: AppWidgetManager,
        appWidgetIds: IntArray,
        layoutType: WidgetLayoutType
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            val app = context.applicationContext as? PulseWaveApp
            val prefs = runCatching { app?.preferencesRepository?.preferences?.first() }.getOrNull()
            val favoriteUris = runCatching { app?.musicRepository?.favoriteUris?.first() }.getOrNull().orEmpty()

            val darkWidget = prefs?.widgetDarkMode ?: true
            val isTransparentBg = (layoutType == WidgetLayoutType.TRANSPARENT) || (prefs?.widgetTransparent ?: true)
            val playback = PlaybackStateStore.state.value
            val track = playback.currentTrack
            val isFav = track != null && favoriteUris.contains(track.uri)

            val layoutRes = when (layoutType) {
                WidgetLayoutType.COMPACT -> R.layout.widget_pulsewave_compact
                WidgetLayoutType.ART -> R.layout.widget_pulsewave_art
                WidgetLayoutType.TRANSPARENT -> R.layout.widget_pulsewave_transparent
            }
            val views = RemoteViews(context.packageName, layoutRes)

            if (isTransparentBg) {
                views.setInt(R.id.widget_root, "setBackgroundColor", Color.TRANSPARENT)
            } else {
                views.setInt(
                    R.id.widget_root,
                    "setBackgroundResource",
                    if (darkWidget) R.drawable.widget_bg_dark else R.drawable.widget_bg_light
                )
            }

            val primaryColor = if (darkWidget) Color.WHITE else 0xFF0F172A.toInt()
            val secondaryColor = if (darkWidget) 0xCCFFFFFF.toInt() else 0xCC1E293B.toInt()
            val mutedIconColor = if (darkWidget) 0xB3FFFFFF.toInt() else 0x99334155.toInt()
            val accentColor = when {
                layoutType == WidgetLayoutType.TRANSPARENT -> primaryColor
                isTransparentBg -> primaryColor
                darkWidget -> 0xFF00E5FF.toInt()
                else -> 0xFF007B8F.toInt()
            }

            views.setTextViewText(R.id.widget_title, track?.title ?: context.getString(R.string.no_track_playing))
            views.setTextColor(R.id.widget_title, primaryColor)

            if (layoutType != WidgetLayoutType.TRANSPARENT) {
                views.setTextViewText(R.id.widget_artist, track?.artist ?: context.getString(R.string.tap_to_browse))
                views.setTextColor(R.id.widget_artist, secondaryColor)

                val artBitmap = track?.artUri?.let { decodeDownsampledArt(context, it, 180) }
                if (artBitmap != null) {
                    views.setImageViewBitmap(R.id.widget_art, artBitmap)
                } else {
                    views.setImageViewResource(R.id.widget_art, R.drawable.img_default_album_art)
                }
            }

            if (layoutType == WidgetLayoutType.ART) {
                views.setTextColor(R.id.widget_badge, accentColor)
            }

            views.setImageViewResource(
                R.id.widget_play_pause,
                if (playback.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            )
            views.setInt(R.id.widget_play_pause, "setColorFilter", accentColor)
            views.setInt(R.id.widget_prev, "setColorFilter", primaryColor)
            views.setInt(R.id.widget_next, "setColorFilter", primaryColor)

            val openAppIntent = PendingIntent.getActivity(
                context,
                100,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_info_container, openAppIntent)
            if (layoutType != WidgetLayoutType.TRANSPARENT) {
                views.setOnClickPendingIntent(R.id.widget_art, openAppIntent)
            }

            views.setOnClickPendingIntent(
                R.id.widget_play_pause,
                servicePendingIntent(context, 101, PlaybackService.ACTION_TOGGLE_PLAY_PAUSE)
            )
            views.setOnClickPendingIntent(
                R.id.widget_next,
                servicePendingIntent(context, 102, PlaybackService.ACTION_NEXT)
            )
            views.setOnClickPendingIntent(
                R.id.widget_prev,
                servicePendingIntent(context, 103, PlaybackService.ACTION_PREVIOUS)
            )

            if (layoutType == WidgetLayoutType.TRANSPARENT || layoutType == WidgetLayoutType.ART) {
                views.setImageViewResource(
                    R.id.widget_favorite,
                    if (isFav) R.drawable.ic_widget_heart_filled else R.drawable.ic_widget_heart_outline
                )
                views.setInt(R.id.widget_favorite, "setColorFilter", if (isFav) primaryColor else secondaryColor)
                views.setOnClickPendingIntent(
                    R.id.widget_favorite,
                    broadcastPendingIntent(context, 105, WidgetActionReceiver.ACTION_TOGGLE_FAVORITE)
                )

                val repeatIconRes = if (playback.repeatMode == RepeatModeOption.ONE) {
                    R.drawable.ic_widget_repeat_one
                } else {
                    R.drawable.ic_widget_repeat
                }
                views.setImageViewResource(R.id.widget_repeat, repeatIconRes)
                views.setInt(
                    R.id.widget_repeat,
                    "setColorFilter",
                    if (playback.repeatMode != RepeatModeOption.OFF) accentColor else mutedIconColor
                )
                views.setOnClickPendingIntent(
                    R.id.widget_repeat,
                    servicePendingIntent(context, 104, PlaybackService.ACTION_CYCLE_REPEAT)
                )
            }

            if (layoutType == WidgetLayoutType.TRANSPARENT) {
                val openCustomizeIntent = PendingIntent.getActivity(
                    context,
                    106,
                    Intent(context, MainActivity::class.java).apply {
                        putExtra(EXTRA_OPEN_ROUTE, ROUTE_CUSTOMIZE)
                        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setInt(R.id.widget_settings, "setColorFilter", secondaryColor)
                views.setOnClickPendingIntent(R.id.widget_settings, openCustomizeIntent)
            }

            appWidgetIds.forEach { widgetId ->
                manager.updateAppWidget(widgetId, views)
            }
        }
    }

    private fun broadcastPendingIntent(context: Context, requestCode: Int, action: String): PendingIntent {
        val intent = Intent(context, WidgetActionReceiver::class.java).setAction(action)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun servicePendingIntent(context: Context, requestCode: Int, action: String): PendingIntent {
        val intent = Intent(context, PlaybackService::class.java).setAction(action)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        } else {
            PendingIntent.getService(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }

    private fun decodeDownsampledArt(context: Context, artUriString: String, maxDim: Int): Bitmap? {
        return runCatching {
            val uri = Uri.parse(artUriString)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
        }.getOrNull()
    }
}
