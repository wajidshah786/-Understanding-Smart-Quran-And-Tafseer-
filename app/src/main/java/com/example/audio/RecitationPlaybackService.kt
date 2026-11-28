package com.example.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.util.SafeLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

/**
 * Feature #18: keeps Quran recitation playing with the screen off / app in the background
 * (Android stops background audio unless a foreground service shows a notification).
 * The notification has ⏮ ⏯ ⏭ ✕ controls and the current surah:ayah. The service only mirrors the
 * existing [QuranAudioPlayer]; it never plays audio itself.
 */
class RecitationPlaybackService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var watchJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val player = playerRef?.get()
        when (intent?.action) {
            ACTION_TOGGLE -> player?.togglePlayPause()
            ACTION_NEXT -> player?.playNextAyah()
            ACTION_PREV -> player?.playPreviousAyah()
            ACTION_STOP -> { player?.stop(); stopSelf(); return START_NOT_STICKY }
        }
        if (player == null) { stopSelf(); return START_NOT_STICKY }

        startInForeground(buildNotification(player.playbackState.value))
        if (watchJob == null) {
            watchJob = scope.launch {
                // The player updates its position ~10x per second; Android drops notification updates
                // above ~5/s, which once lost the final "paused" update. Only re-post when what the
                // notification SHOWS changes.
                player.playbackState
                    .map { st -> NotiKey(st.currentSurah, st.currentAyah, st.isPlaying, st.isPaused, st.isBuffering, st.reciterId, st.isPlayingTranslation) to st }
                    .distinctUntilChangedBy { it.first }
                    .collect { (_, st) ->
                        if (!st.isPlaying && !st.isPaused && !st.isBuffering) {
                            stopSelf() // stopped / finished
                        } else {
                            notify(buildNotification(st))
                        }
                    }
            }
        }
        return START_NOT_STICKY
    }

    private fun startInForeground(n: Notification) {
        try {
            ServiceCompat.startForeground(
                this, NOTIFICATION_ID, n,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0
            )
        } catch (e: Exception) {
            SafeLog.ignored("RecitationPlaybackService.startForeground", e)
            stopSelf()
        }
    }

    private fun notify(n: Notification) {
        try {
            getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID, n)
        } catch (e: SecurityException) {
            SafeLog.ignored("RecitationPlaybackService.notify", e)
        }
    }

    private fun action(act: String, code: Int): PendingIntent = PendingIntent.getService(
        this, code, Intent(this, RecitationPlaybackService::class.java).setAction(act),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun buildNotification(st: AudioPlaybackState): Notification {
        val open = PendingIntent.getActivity(
            this, 2002,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = if (st.currentSurah > 0) "${st.currentSurahNameAr} • ${st.currentSurah}:${st.currentAyah}" else "قرآن و تفسیر"
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_mosque)
            .setContentTitle(title)
            .setContentText(
                when {
                    st.isPlayingTranslation && com.example.ui.i18n.UiLang.isEnglish(this) -> "Urdu translation — Shamshad Ali Khan"
                    st.isPlayingTranslation -> "اردو ترجمہ — شمشاد علی خان"
                    com.example.ui.i18n.UiLang.isEnglish(this) -> st.reciterName.ifBlank { st.reciterNameUrdu }
                    else -> st.reciterNameUrdu.ifBlank { st.reciterName }
                }
            )
            .setContentIntent(open)
            .setDeleteIntent(action(ACTION_STOP, 5)) // swiping it away (when paused) stops recitation
            .setOngoing(st.isPlaying || st.isBuffering)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .addAction(0, "⏮", action(ACTION_PREV, 1))
            .addAction(
                0,
                if (com.example.ui.i18n.UiLang.isEnglish(this)) { if (st.isPlaying) "⏸ Pause" else "▶ Play" }
                else { if (st.isPlaying) "⏸ روکیں" else "▶ چلائیں" },
                action(ACTION_TOGGLE, 2)
            )
            .addAction(0, "⏭", action(ACTION_NEXT, 3))
            .addAction(0, "✕", action(ACTION_STOP, 4))
            .build()
    }

    private data class NotiKey(
        val surah: Int, val ayah: Int, val playing: Boolean, val paused: Boolean, val buffering: Boolean, val reciter: String,
        val translation: Boolean
    )

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        // v2: IMPORTANCE_DEFAULT (still silent). Some phones (e.g. TECNO HiOS) fold IMPORTANCE_LOW
        // notifications into a collapsed "silent" row where the ⏯ controls are not visible.
        private const val CHANNEL = "recitation_playback_v2"
        private const val OLD_CHANNEL = "recitation_playback"
        private const val NOTIFICATION_ID = 5100
        private const val ACTION_TOGGLE = "toggle"
        private const val ACTION_NEXT = "next"
        private const val ACTION_PREV = "prev"
        private const val ACTION_STOP = "stop"

        @Volatile private var playerRef: WeakReference<QuranAudioPlayer>? = null

        fun createChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            nm.deleteNotificationChannel(OLD_CHANNEL)
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "تلاوت • Recitation", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "جاری تلاوت کے کنٹرول"
                    setSound(null, null)       // never makes a sound of its own
                    enableVibration(false)
                    setShowBadge(false)
                }
            )
        }

        /** Called by the player when it starts playing. */
        fun onPlaybackStarted(context: Context, player: QuranAudioPlayer) {
            playerRef = WeakReference(player)
            try {
                ContextCompat.startForegroundService(
                    context, Intent(context, RecitationPlaybackService::class.java)
                )
            } catch (e: Exception) {
                // e.g. Android 12+ refuses to start a foreground service while the app is in the
                // background; playback continues, only the notification is missing.
                SafeLog.ignored("RecitationPlaybackService.start", e)
            }
        }
    }
}
