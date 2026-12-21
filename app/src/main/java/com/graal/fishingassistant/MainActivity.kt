package com.graal.fishingassistant

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.Manifest
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var startButton: Button
    private lateinit var stopButton: Button
    private lateinit var projectionManager: MediaProjectionManager
    private var receiverRegistered = false

    private val statusReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val message = intent?.getStringExtra(ScreenCaptureService.EXTRA_STATUS) ?: return
            status.text = message
            val active = intent.getBooleanExtra(ScreenCaptureService.EXTRA_ACTIVE, false)
            startButton.isEnabled = !active
            stopButton.isEnabled = active
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        projectionManager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 32, 28, 32)
            setBackgroundColor(0xFF121820.toInt())
        }

        val title = TextView(this).apply {
            text = "Graal Fishing Assistant"
            textSize = 24f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
        }

        val version = TextView(this).apply {
            text = "Versión 0.2.0"
            textSize = 14f
            setTextColor(0xFF9FB3C8.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 20)
        }

        status = TextView(this).apply {
            text = "Listo. Inicia la captura cuando Graal Era esté abierto.\n\nAndroid te pedirá autorización antes de compartir la pantalla."
            textSize = 16f
            setTextColor(0xFFE1E8EF.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 28)
        }

        startButton = Button(this).apply {
            text = "INICIAR CAPTURA"
            setOnClickListener {
                startButton.isEnabled = false
                if (Build.VERSION.SDK_INT >= 33 &&
                    checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_NOTIFICATIONS)
                } else {
                    requestScreenCapturePermission()
                }
            }
        }

        stopButton = Button(this).apply {
            text = "DETENER CAPTURA"
            isEnabled = false
            setOnClickListener { stopCaptureService() }
        }

        root.addView(title)
        root.addView(version)
        root.addView(status)
        root.addView(startButton)
        root.addView(stopButton)
        setContentView(root)

        val filter = IntentFilter(ScreenCaptureService.ACTION_STATUS)
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(statusReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(statusReceiver, filter)
        }
        receiverRegistered = true
    }

    private fun requestScreenCapturePermission() {
        status.text = "Esperando autorización de captura de pantalla de Android..."
        startActivityForResult(projectionManager.createScreenCaptureIntent(), REQUEST_CAPTURE)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_NOTIFICATIONS) {
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
                requestScreenCapturePermission()
            } else {
                status.text = "Se necesita permitir las notificaciones para mostrar el control de parada durante la captura."
                startButton.isEnabled = true
            }
        }
    }

    @Deprecated("Deprecated by Android, retained for compatibility with the minimum SDK")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_CAPTURE) return

        if (resultCode != RESULT_OK || data == null) {
            status.text = "Permiso no concedido. La captura permanece apagada."
            startButton.isEnabled = true
            return
        }

        val serviceIntent = Intent(this, ScreenCaptureService::class.java).apply {
            action = ScreenCaptureService.ACTION_START
            putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, resultCode)
            putExtra(ScreenCaptureService.EXTRA_RESULT_DATA, data)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }
        status.text = "Iniciando captura segura..."
    }

    private fun stopCaptureService() {
        startService(Intent(this, ScreenCaptureService::class.java).apply {
            action = ScreenCaptureService.ACTION_STOP
        })
    }

    override fun onDestroy() {
        if (receiverRegistered) unregisterReceiver(statusReceiver)
        super.onDestroy()
    }

    companion object {
        private const val REQUEST_CAPTURE = 4102
        private const val REQUEST_NOTIFICATIONS = 4101
    }
}
