package com.example.data.sync

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R

object UpdateNotificationHelper {

    private const val CHANNEL_ID = "netviva_github_updates"
    private const val CHANNEL_NAME_BN = "NetViva Pro গিটহাব আপডেট"
    private const val CHANNEL_DESC_BN = "নতুন অ্যাপ ভার্সন ও প্রশ্নভাণ্ডার আপডেট নটিফিকেশন"
    private const val NOTIF_ID_APP_UPDATE = 4101
    private const val NOTIF_ID_CONTENT_SYNC = 4102

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME_BN,
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = CHANNEL_DESC_BN
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun showAppUpdateNotification(
        context: Context,
        release: AppReleaseInfo
    ) {
        showAppUpdateNotificationInternal(
            context = context,
            versionLabel = release.versionTag,
            releaseNotes = release.releaseNotesBnOrEn,
            releasePageUrl = release.releasePageUrl
        )
    }

    fun showAppUpdateNotification(
        context: Context,
        release: ValidatedReleaseUpdate
    ) {
        showAppUpdateNotificationInternal(
            context = context,
            versionLabel = "v${release.versionName}",
            releaseNotes = release.releaseNotes,
            releasePageUrl = release.releasePageUrl
        )
    }

    private fun showAppUpdateNotificationInternal(
        context: Context,
        versionLabel: String,
        releaseNotes: String,
        releasePageUrl: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        } ?: Intent(Intent.ACTION_VIEW, Uri.parse(releasePageUrl)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIF_ID_APP_UPDATE,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "NetViva Pro নতুন আপডেট ($versionLabel)"
        val body = if (releaseNotes.isNotBlank()) {
            "নতুন ভার্সন প্রকাশ হয়েছে: ${releaseNotes.take(120)}"
        } else {
            "GitHub থেকে নতুন APK ডাউনলোড ও ইনস্টল করতে ট্যাপ করুন।"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_APP_UPDATE, notification)
        }
    }

    fun showContentSyncNotification(
        context: Context,
        remoteVersion: Int,
        questionCount: Int,
        formulaCount: Int
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = launchIntent?.let {
            PendingIntent.getActivity(
                context,
                NOTIF_ID_CONTENT_SYNC,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val body = "GitHub প্রশ্নভাণ্ডার v$remoteVersion সিঙ্ক হয়েছে ($questionCount টি প্রশ্ন, $formulaCount টি ফর্মুলা)।"
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("নতুন প্রশ্ন ও ফর্মুলা আপডেট হয়েছে")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)

        if (pendingIntent != null) {
            builder.setContentIntent(pendingIntent)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_CONTENT_SYNC, builder.build())
        }
    }
}
