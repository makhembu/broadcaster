package com.goodlife.broadcaster.service

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.support.v4.media.session.MediaSessionCompat
import androidx.core.app.NotificationCompat
import com.goodlife.broadcaster.GoodlifeBroadcasterApp
import com.goodlife.broadcaster.MainActivity
import com.goodlife.broadcaster.model.StationProfile
import com.goodlife.broadcaster.model.Track

class ServiceNotificationManager(private val context: Context) {

    fun buildNotification(
        track: Track?,
        profile: StationProfile,
        isOnAir: Boolean,
        mediaSession: MediaSessionCompat
    ): Notification {
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Stop Broadcast Action
        val stopIntent = Intent(context, BroadcastService::class.java).apply {
            action = BroadcastService.ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            context,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Skip Next Action
        val skipIntent = Intent(context, BroadcastService::class.java).apply {
            action = BroadcastService.ACTION_SKIP_NEXT
        }
        val skipPendingIntent = PendingIntent.getService(
            context,
            2,
            skipIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val trackTitle = track?.title ?: "Ready to Broadcast"
        val trackArtist = track?.artist ?: profile.name
        val onAirBadge = if (isOnAir) "🔴 ON AIR • ${profile.name}" else "⏸️ PAUSED • ${profile.name}"

        val builder = NotificationCompat.Builder(context, GoodlifeBroadcasterApp.CHANNEL_ID)
            .setContentTitle(trackTitle)
            .setContentText(trackArtist)
            .setSubText(onAirBadge)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(openAppPendingIntent)
            .setOngoing(isOnAir)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setStyle(
                androidx.media.app.NotificationCompat.MediaStyle()
                    .setMediaSession(mediaSession.sessionToken)
                    .setShowActionsInCompactView(0, 1)
            )
            .addAction(
                android.R.drawable.ic_media_next,
                "Skip Next",
                skipPendingIntent
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Disconnect",
                stopPendingIntent
            )

        return builder.build()
    }
}
