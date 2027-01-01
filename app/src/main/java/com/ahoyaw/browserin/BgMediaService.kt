package com.ahoyaw.browserin

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.IBinder
import android.os.PowerManager

/** Jembatan status dan kontrol pemutaran media antara halaman dan layanan latar. */
object MediaBridge {
    @Volatile var title = ""
    @Volatile var host = ""
    @Volatile var artist = ""
    @Volatile var art: android.graphics.Bitmap? = null
    @Volatile var playing = true
    @Volatile var onToggle: ((Boolean) -> Unit)? = null
    @Volatile var onStop: (() -> Unit)? = null
    @Volatile var onTaskRemoved: (() -> Unit)? = null
}

/** Layanan latar untuk menjaga pemutaran media dan menampilkan notifikasi pemutar. */
class BgMediaService : Service() {
    companion object {
        const val ACT_PLAY = "com.ahoyaw.browserin.PLAY"
        const val ACT_PAUSE = "com.ahoyaw.browserin.PAUSE"
        const val ACT_STOP = "com.ahoyaw.browserin.STOP"
        private const val CH = "bgmedia"
        private const val NOTIF_ID = 2

        @Volatile
        var instance: BgMediaService? = null
    }

    private var session: MediaSession? = null
    private var wl: PowerManager.WakeLock? = null
    private var fg = false
    private var lastKey = ""

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH, "Pemutar media", NotificationManager.IMPORTANCE_LOW))
        val s = MediaSession(this, "Browserin")
        s.setCallback(object : MediaSession.Callback() {
            override fun onPlay() { MediaBridge.onToggle?.invoke(true) }
            override fun onPause() { MediaBridge.onToggle?.invoke(false) }
            override fun onStop() { MediaBridge.onStop?.invoke() }
        })
        s.isActive = true
        session = s
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACT_PLAY -> MediaBridge.onToggle?.invoke(true)
            ACT_PAUSE -> MediaBridge.onToggle?.invoke(false)
            ACT_STOP -> {
                MediaBridge.onStop?.invoke()
                clearSession()
                stopSelf()
                return START_NOT_STICKY
            }
        }
        refresh(true)
        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        MediaBridge.onTaskRemoved?.invoke()
        clearSession()
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        instance = null
        clearSession()
        super.onDestroy()
    }

    private fun clearSession() {
        holdWake(false)
        session?.let { s ->
            try {
                s.setPlaybackState(PlaybackState.Builder().setState(PlaybackState.STATE_NONE, 0L, 0f).build())
                s.isActive = false
                s.release()
            } catch (_: Exception) {
            }
        }
        session = null
        if (fg) {
            fg = false
            try { stopForeground(STOP_FOREGROUND_REMOVE) } catch (_: Exception) {}
        }
        try { getSystemService(NotificationManager::class.java).cancel(NOTIF_ID) } catch (_: Exception) {}
    }

    private fun holdWake(on: Boolean) {
        try {
            if (on) {
                if (wl == null) {
                    val pm = getSystemService(PowerManager::class.java)
                    wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Browserin:media")
                        .also { it.setReferenceCounted(false) }
                }
                wl?.let { if (!it.isHeld) it.acquire(6L * 60 * 60 * 1000) }
            } else {
                wl?.let { if (it.isHeld) it.release() }
            }
        } catch (_: Exception) {
        }
    }

    private fun action(icon: Int, label: String, act: String): Notification.Action {
        val pi = PendingIntent.getService(
            this, act.hashCode(), Intent(this, BgMediaService::class.java).setAction(act),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return Notification.Action.Builder(Icon.createWithResource(this, icon), label, pi).build()
    }

    /** Perbarui metadata, status pemutaran, dan notifikasi pemutar. */
    fun refresh(force: Boolean = false) {
        val title = MediaBridge.title
        val host = MediaBridge.host
        val playing = MediaBridge.playing
        val artist = MediaBridge.artist.ifBlank { host }
        val art = MediaBridge.art
        val key = "$title|$host|$artist|$playing|${System.identityHashCode(art)}"
        if (!force && key == lastKey) return
        lastKey = key
        val s = session ?: return

        val md = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, title.ifBlank { host.ifBlank { "Browserin" } })
            .putString(MediaMetadata.METADATA_KEY_ARTIST, artist.ifBlank { "Browserin" })
        if (art != null) {
            md.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, art)
            md.putBitmap(MediaMetadata.METADATA_KEY_ART, art)
        }
        s.setMetadata(md.build())
        s.setPlaybackState(
            PlaybackState.Builder()
                .setActions(
                    PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or
                        PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_STOP
                )
                .setState(
                    if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                    PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1f
                )
                .build()
        )
        holdWake(playing)

        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        val toggle = if (playing) action(R.drawable.ic_n_pause, "Jeda", ACT_PAUSE)
        else action(R.drawable.ic_n_play, "Putar", ACT_PLAY)
        val n = Notification.Builder(this, CH)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(title.ifBlank { host.ifBlank { "Browserin" } })
            .setContentText(artist.ifBlank { "Browserin" })
            .setLargeIcon(art)
            .setContentIntent(open)
            .setOngoing(playing)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .addAction(toggle)
            .addAction(action(R.drawable.ic_n_stop, "Berhenti", ACT_STOP))
            .setStyle(
                Notification.MediaStyle()
                    .setMediaSession(s.sessionToken)
                    .setShowActionsInCompactView(0, 1)
            )
            .build()
        if (!fg) {
            fg = true
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            getSystemService(NotificationManager::class.java).notify(NOTIF_ID, n)
        }
    }
}
