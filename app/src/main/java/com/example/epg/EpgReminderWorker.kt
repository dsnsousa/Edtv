package com.example.epg

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.R
import com.example.app.SaimoPlayApplication
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class EpgReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val channel = inputData.getString(KEY_CHANNEL) ?: "Canal"
        val title = inputData.getString(KEY_TITLE) ?: "Programa iniciando"
        val programId = inputData.getLong(KEY_PROGRAM_ID, 0L)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        val notification = NotificationCompat.Builder(
            applicationContext,
            SaimoPlayApplication.CHANNEL_EPG_REMINDERS
        )
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Vai começar em $channel")
            .setContentText(title)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(programId.toInt(), notification)
        }
        return Result.success()
    }

    companion object {
        const val KEY_CHANNEL = "epg_channel"
        const val KEY_TITLE = "epg_title"
        const val KEY_PROGRAM_ID = "epg_program_id"
    }
}
