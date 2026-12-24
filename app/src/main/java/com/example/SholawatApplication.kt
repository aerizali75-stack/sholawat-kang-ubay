package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.audio.AssetAudioScanner
import com.example.audio.PlayerController
import com.example.data.db.SholawatDatabase
import com.example.data.prefs.AppPreferences
import com.example.data.repository.SholawatRepository

class SholawatApplication : Application() {
    lateinit var database: SholawatDatabase
        private set
    lateinit var appPreferences: AppPreferences
        private set
    lateinit var repository: SholawatRepository
        private set
    lateinit var assetAudioScanner: AssetAudioScanner
        private set
    lateinit var playerController: PlayerController
        private set

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        database = SholawatDatabase.getInstance(this)
        appPreferences = AppPreferences(this)
        repository = SholawatRepository(
            trackDao = database.trackDao(),
            playlistDao = database.playlistDao(),
            historyDao = database.historyDao(),
            appPreferences = appPreferences
        )
        assetAudioScanner = AssetAudioScanner(this)
        playerController = PlayerController(this)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_description)
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val NOTIFICATION_CHANNEL_ID = "sholawat_playback_channel"
    }
}
