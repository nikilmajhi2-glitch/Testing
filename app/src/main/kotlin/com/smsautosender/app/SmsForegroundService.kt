package com.smsautosender.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.telephony.SmsManager
import androidx.core.app.NotificationCompat
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.*
import kotlin.coroutines.CoroutineContext

class SmsForegroundService : Service(), CoroutineScope {
    private val JOB = SupervisorJob()
    override val coroutineContext: CoroutineContext
        get() = Dispatchers.IO + JOB

    private var job: Job? = null
    private val channelId = "sms_sender_channel"

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(1, buildNotification("SMS Sender running"))
        startPolling()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Service already started in onCreate via foreground
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        job?.cancel()
        JOB.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    private fun startPolling() {
        job = launch {
            val db = Firebase.firestore
            while (isActive) {
                try {
                    val tasks = db.collection("sms_tasks")
                        .whereEqualTo("sent", false)
                        .get()
                        .await()
                    for (doc in tasks.documents) {
                        val data = doc.data
                        if (data != null) {
                            val to = data["recipient"] as? String
                            val msg = data["message"] as? String
                            if (!to.isNullOrBlank() && !msg.isNullOrBlank()) {
                                sendSms(to, msg)
                                doc.reference.update("sent", true)
                            }
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                delay(10_000) // 10 seconds
            }
        }
    }

    private fun sendSms(number: String, message: String) {
        try {
            val smsManager = SmsManager.getDefault()
            smsManager.sendTextMessage(number, null, message, null, null)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun buildNotification(content: String): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("SMS Auto Sender")
            .setContentText(content)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(channelId, "SMS Sender", NotificationManager.IMPORTANCE_LOW)
            nm.createNotificationChannel(channel)
        }
    }
}
