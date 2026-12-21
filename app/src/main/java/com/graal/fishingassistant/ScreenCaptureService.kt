package com.graal.fishingassistant

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder

/** Captures frames only while the user-approved MediaProjection session is active. */
class ScreenCaptureService : Service() {
    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var workerThread: HandlerThread? = null
    private var workerHandler: Handler? = null
    private var projectionCallback: MediaProjection.Callback? = null
    private var stopping = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopCapture()
            ACTION_START -> beginCapture(intent)
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun beginCapture(intent: Intent) {
        if (projection != null) return
        createNotificationChannel()
        val notification = buildNotification("Solicitando sesión de captura...")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
        @Suppress("DEPRECATION")
        val resultData = intent.getParcelableExtra<Intent>(EXTRA_RESULT_DATA)
        if (resultCode == 0 || resultData == null) {
            publishStatus("No se recibió la autorización de Android.", false)
            stopCapture()
            return
        }

        try {
            val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = manager.getMediaProjection(resultCode, resultData)
            val metrics = resources.displayMetrics
            val width = metrics.widthPixels.coerceAtLeast(1)
            val height = metrics.heightPixels.coerceAtLeast(1)

            workerThread = HandlerThread("GraalScreenCapture").also { it.start() }
            workerHandler = Handler(workerThread!!.looper)
            imageReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
            imageReader?.setOnImageAvailableListener({ reader ->
                // Consume and immediately release each frame. No screenshots are saved.
                reader.acquireLatestImage()?.close()
            }, workerHandler)

            projectionCallback = object : MediaProjection.Callback() {
                override fun onStop() {
                    publishStatus("Android detuvo la captura.", false)
                    stopCapture()
                }
            }
            projection?.registerCallback(projectionCallback!!, workerHandler)
            virtualDisplay = projection?.createVirtualDisplay(
                "GraalFishingAssistant",
                width,
                height,
                metrics.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                imageReader?.surface,
                null,
                workerHandler
            )

            if (virtualDisplay == null) {
                publishStatus("No se pudo iniciar la captura.", false)
                stopCapture()
            } else {
                updateNotification("Captura activa. Toca DETENER para finalizar.")
                publishStatus("CAPTURA ACTIVA\n\nEl asistente está observando la pantalla. No guarda imágenes ni toca el juego.", true)
            }
        } catch (error: Exception) {
            publishStatus("Error al iniciar la captura: ${error.localizedMessage ?: "desconocido"}", false)
            stopCapture()
        }
    }

    private fun stopCapture() {
        if (stopping) return
        stopping = true

        try {
            virtualDisplay?.release()
            virtualDisplay = null
            imageReader?.setOnImageAvailableListener(null, null)
            imageReader?.close()
            imageReader = null
            projectionCallback?.let { callback -> projection?.unregisterCallback(callback) }
            projectionCallback = null
            projection?.stop()
            projection = null
            workerThread?.quitSafely()
            workerThread = null
            workerHandler = null
        } catch (_: Exception) {
            // Continue shutdown even if Android has already released a capture resource.
        } finally {
            publishStatus("Captura detenida.", false)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            stopping = false
        }
    }

    private fun publishStatus(message: String, active: Boolean) {
        sendBroadcast(Intent(ACTION_STATUS).setPackage(packageName).apply {
            putExtra(EXTRA_STATUS, message)
            putExtra(EXTRA_ACTIVE, active)
        })
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(CHANNEL_ID, "Captura de pantalla", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(message: String): Notification {
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, ScreenCaptureService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Graal Fishing Assistant")
            .setContentText(message)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "DETENER", stopIntent).build())
            .build()
    }

    private fun updateNotification(message: String) {
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification(message))
    }

    override fun onDestroy() {
        if (projection != null || virtualDisplay != null || imageReader != null) stopCapture()
        super.onDestroy()
    }

    companion object {
        const val ACTION_STATUS = "com.graal.fishingassistant.CAPTURE_STATUS"
        const val EXTRA_STATUS = "status"
        const val EXTRA_ACTIVE = "active"
        const val ACTION_START = "com.graal.fishingassistant.START_CAPTURE"
        const val ACTION_STOP = "com.graal.fishingassistant.STOP_CAPTURE"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"
        private const val CHANNEL_ID = "graal_capture"
        private const val NOTIFICATION_ID = 4103
    }
}
